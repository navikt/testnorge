import os
import re
import subprocess
import yaml
from dataclasses import dataclass, field
from datetime import datetime, timezone
from openpyxl import Workbook
from openpyxl.styles import Font
from openpyxl.utils import get_column_letter
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
MODULE_DIRS = ('apps', 'proxies', 'mocks', 'synt')
WORKFLOWS_DIR = REPO_ROOT / '.github' / 'workflows'
MODULE_ROOT = REPO_ROOT / 'docs' / 'modules' / 'ROOT'
TABLE_PATH = MODULE_ROOT / 'partials' / 'eksterne-koblinger-tabell.adoc'
XLSX_PATH = MODULE_ROOT / 'attachments' / 'eksterne-koblinger.xlsx'

YAML_ERRORS: list[str] = []
OWN_NAMESPACES = {'dolly', 'nais-system'}
DEFAULT_CLUSTER = 'dev-gcp'
DEFAULT_NAMESPACE = 'dolly'
ENVIRONMENT_PATTERN = re.compile(r'-(q\d+|t\d+|u\d+)$')
TEMPLATE_VARIABLE_PATTERN = re.compile(r'\{\{\s*([\w.-]+)\s*\}\}')
SVC_HOST_PATTERN = re.compile(r'^([^.]+)\.([^.]+)(?:\.svc\.(?:nais|cluster)\.local)?$')
NAIS_HOST_PATTERN = re.compile(r'(\.svc\.(nais|cluster)\.local|\.nais\.io|\.nav\.no|\.adeo\.no)$')
SOURCE_URL_PATTERN = re.compile(
    r'https?://([a-zA-Z0-9{}%$_.-]+\.(?:svc\.nais\.local|svc\.cluster\.local|nais\.io|nav\.no|adeo\.no))\b')
SOURCE_SUFFIXES = {'.java', '.kt', '.yml', '.yaml', '.properties'}
SKIPPED_SOURCE_DIRS = {'static', 'templates', 'js'}
SKIPPED_SOURCE_FILES = {'apioversikt.yml', 'graphql.config.yml'}
OWN_NAME_PREFIXES = ('testnav-', 'dolly-')
NOT_NAIS_APPLICATIONS = {
    'aksel.nav.no',
    'batch.adeo.no',
    'confluence.adeo.no',
    'kafka-schema-registry.tpa.svc.nais.local',
    'pdl-docs.ansatt.nav.no',
    'pdl-es-q.adeo.no',
    'telemetry.ekstern.dev.nav.no',
    'www.nav.no',
}
PLACEHOLDER_PATTERN = re.compile(r'\{[^}]+}|%s')
DEFAULT_ENVIRONMENT = 'q2'
DEFAULT_ENVIRONMENT_PATTERN = re.compile(r'-(\{[^}]+}|%s)')
HEADERS = ['Applikasjon', 'Cluster', 'Namespace', 'Navn', 'Miljø', 'Kalles fra', 'URL']
COLUMN_WIDTHS = [55, 10, 22, 35, 10, 45, 70]


@dataclass
class Connection:
    cluster: str
    namespace: str
    name: str
    environments: set[str] = field(default_factory=set)
    callers: set[str] = field(default_factory=set)
    urls: set[str] = field(default_factory=set)

    @property
    def application(self) -> str:
        return f'{self.cluster}.{self.namespace}.{self.name}'

    def row(self) -> list[str]:
        return [
            self.application,
            self.cluster,
            self.namespace,
            self.name,
            ', '.join(sorted(self.environments)),
            ', '.join(sorted(self.callers)),
            ', '.join(sorted(self.urls)),
        ]


def load_yaml_documents(path: Path) -> list[dict]:
    try:
        text = path.read_text(encoding='utf-8')
    except FileNotFoundError:
        return []
    text = TEMPLATE_VARIABLE_PATTERN.sub(r'__\1__', text)
    try:
        return [document for document in yaml.safe_load_all(text) if isinstance(document, dict)]
    except yaml.YAMLError as error:
        YAML_ERRORS.append(f'{path.relative_to(REPO_ROOT)}: kunne ikke lese YAML ({error.__class__.__name__})')
        return []


def workflow_clusters() -> dict[tuple[str, str], str]:
    clusters = {}
    for workflow in sorted(WORKFLOWS_DIR.glob('*.yml')):
        for document in load_yaml_documents(workflow):
            for job in (document.get('jobs') or {}).values():
                inputs = (job or {}).get('with') or {}
                working_directory = inputs.get('working-directory')
                if not working_directory:
                    continue
                cluster = inputs.get('cluster', DEFAULT_CLUSTER)
                manifest = inputs.get('nais-manifest', 'config.yml')
                clusters[(working_directory, manifest)] = cluster
                clusters.setdefault((working_directory, 'config.test.yml'), cluster)
    return clusters


def find_environment(*candidates: str | None) -> str | None:
    for candidate in candidates:
        if not candidate:
            continue
        match = ENVIRONMENT_PATTERN.search(candidate)
        if match:
            return match.group(1)
    return None


def template_url(url: str, environment: str) -> str:
    if environment == DEFAULT_ENVIRONMENT:
        return DEFAULT_ENVIRONMENT_PATTERN.sub('', url)
    return PLACEHOLDER_PATTERN.sub(environment, url)


def url_host(url: str | None) -> str | None:
    if not url:
        return None
    match = re.match(r'^(?:https?://)?([^/:?#]+)', url.strip())
    return match.group(1).lower() if match else None


def host_label(host: str | None) -> str | None:
    return host.split('.', 1)[0] if host else None


def application_names(documents: list[dict]) -> list[tuple[str, str, dict]]:
    applications = []
    for document in documents:
        if document.get('kind') != 'Application':
            continue
        metadata = document.get('metadata') or {}
        applications.append((
            metadata.get('name'),
            metadata.get('namespace', DEFAULT_NAMESPACE),
            document.get('spec') or {},
        ))
    return applications


def spring_consumers(module: Path) -> dict[str, dict]:
    consumers = {}
    for document in load_yaml_documents(module / 'src' / 'main' / 'resources' / 'application.yml'):
        if (document.get('spring') or {}).get('config', {}).get('activate'):
            continue
        for key, value in (document.get('consumers') or {}).items():
            if isinstance(value, dict):
                consumers[key] = value
    return consumers


class Collector:

    def __init__(self):
        self.connections: dict[str, Connection] = {}
        self.warnings: list[str] = []
        self.templates: list[dict] = []
        self.pending_hosts: list[dict] = []
        self.own_names: set[str] = set()
        self.own_hosts: set[str] = set()
        self.consumer_hosts: dict[Path, set[str]] = {}

    def add(self, cluster: str, namespace: str, name: str, caller: str, environment: str | None, url: str | None):
        if namespace in OWN_NAMESPACES:
            return
        connection = Connection(cluster, namespace, name)
        connection = self.connections.setdefault(connection.application, connection)
        connection.callers.add(caller)
        if environment:
            connection.environments.add(environment)
        if url:
            connection.urls.add(url)

    def register_own_application(self, name: str, namespace: str, spec: dict):
        if namespace not in OWN_NAMESPACES:
            return
        self.own_names.add(name)
        for ingress in spec.get('ingresses') or []:
            host = url_host(ingress)
            if host:
                self.own_hosts.add(host)

    def add_outbound_rules(self, spec: dict, caller: str, caller_namespace: str, caller_cluster: str, source: str):
        outbound = (spec.get('accessPolicy') or {}).get('outbound') or {}
        for rule in outbound.get('rules') or []:
            name = rule.get('application')
            if not name or name == '*':
                continue
            self.add(
                cluster=rule.get('cluster', caller_cluster),
                namespace=rule.get('namespace', caller_namespace),
                name=name,
                caller=caller,
                environment=find_environment(name),
                url=None,
            )
        for rule in outbound.get('external') or []:
            host = rule.get('host')
            if host and NAIS_HOST_PATTERN.search(host):
                self.pending_hosts.append({
                    'host': host, 'url': None, 'caller': caller, 'cluster': caller_cluster,
                    'source': f'{source}: accessPolicy.outbound.external {host}',
                })

    def add_consumers(self, consumers: dict[str, dict], caller: str, caller_cluster: str, module: Path):
        for key, consumer in consumers.items():
            url = consumer.get('url')
            name = consumer.get('name')
            namespace = consumer.get('namespace')
            source = f'{module.relative_to(REPO_ROOT)}: consumers.{key}'
            host = url_host(url)
            if host:
                self.consumer_hosts.setdefault(module, set()).add(host)
            if not name or not namespace:
                svc = SVC_HOST_PATTERN.match(host or '')
                if svc and svc.group(2) not in OWN_NAMESPACES:
                    name = name or svc.group(1)
                    namespace = svc.group(2)
                elif not name or (host and NAIS_HOST_PATTERN.search(host) and not svc):
                    if host and NAIS_HOST_PATTERN.search(host):
                        self.pending_hosts.append({
                            'host': host, 'url': url, 'caller': caller, 'cluster': caller_cluster,
                            'source': source, 'environment': find_environment(key), 'name': name,
                            'target_cluster': consumer.get('cluster'),
                        })
                    continue
                else:
                    continue
            cluster = consumer.get('cluster', DEFAULT_CLUSTER)
            if PLACEHOLDER_PATTERN.search(name):
                self.templates.append({
                    'cluster': cluster, 'namespace': namespace, 'name': name,
                    'caller': caller, 'url': url, 'source': source,
                })
                continue
            self.add(
                cluster=cluster,
                namespace=namespace,
                name=name,
                caller=caller,
                environment=find_environment(key, name, host_label(host)),
                url=url,
            )

    def add_source_urls(self, module: Path, caller: str, caller_cluster: str):
        consumer_hosts = self.consumer_hosts.get(module, set())
        for path in source_files(module):
            text = path.read_text(encoding='utf-8', errors='ignore')
            for match in SOURCE_URL_PATTERN.finditer(text):
                host = match.group(1).lower()
                if host in consumer_hosts:
                    continue
                if NAIS_HOST_PATTERN.search(host) and not PLACEHOLDER_PATTERN.search(host):
                    self.pending_hosts.append({
                        'host': host, 'url': match.group(0), 'caller': caller, 'cluster': caller_cluster,
                        'source': f'{path.relative_to(REPO_ROOT)}: {host}',
                    })

    def expand_templates(self):
        for template in self.templates:
            if template['namespace'] in OWN_NAMESPACES:
                continue
            name_pattern = re.compile(
                '^' + '(.+)'.join(re.escape(part) for part in PLACEHOLDER_PATTERN.split(template['name'])) + '$'
            )
            default_name = DEFAULT_ENVIRONMENT_PATTERN.sub('', template['name'])
            has_default_name = default_name != template['name']
            matches = [
                (connection, name_pattern.match(connection.name).group(1))
                for connection in list(self.connections.values())
                if connection.cluster == template['cluster']
                   and connection.namespace == template['namespace']
                   and name_pattern.match(connection.name)
            ]
            if not matches and not has_default_name:
                self.warnings.append(f"{template['source']} har mal-navnet {template['name']} uten kjente miljøer")
                continue
            for connection, environment in matches:
                if environment == DEFAULT_ENVIRONMENT and has_default_name:
                    continue
                connection.callers.add(template['caller'])
                if template['url']:
                    connection.urls.add(template_url(template['url'], environment))
            if has_default_name:
                self.add(
                    cluster=template['cluster'],
                    namespace=template['namespace'],
                    name=default_name,
                    caller=template['caller'],
                    environment=DEFAULT_ENVIRONMENT,
                    url=template['url'] and template_url(template['url'], DEFAULT_ENVIRONMENT),
                )

    def is_own_host(self, host: str) -> bool:
        if host in self.own_hosts:
            return True
        svc = SVC_HOST_PATTERN.match(host)
        if svc:
            return svc.group(2) in OWN_NAMESPACES
        label = host_label(host)
        return (label in self.own_names
                or label.startswith(OWN_NAME_PREFIXES)
                or any(label == f'{name}-dev' for name in self.own_names))

    def find_connection(self, host: str, name: str | None = None, cluster: str | None = None) -> Connection | None:
        candidates = [connection for connection in self.connections.values()
                      if not cluster or connection.cluster == cluster]
        by_host = [connection for connection in candidates
                   if host in {url_host(url) for url in connection.urls}]
        if len(by_host) == 1:
            return by_host[0]
        if name:
            by_name = [connection for connection in candidates if connection.name == name]
            if len(by_name) == 1:
                return by_name[0]
        label = host_label(host)
        by_label = [connection for connection in candidates
                    if label == connection.name
                    or label in {host_label(url_host(url)) for url in connection.urls}]
        if len(by_label) == 1:
            return by_label[0]
        by_default_environment = [connection for connection in candidates
                                  if connection.name == f'{label}-q2']
        if len(by_default_environment) == 1:
            return by_default_environment[0]
        return None

    def resolve_pending_hosts(self):
        for pending in self.pending_hosts:
            host = pending['host']
            if host in NOT_NAIS_APPLICATIONS or self.is_own_host(host):
                continue
            if PLACEHOLDER_PATTERN.search(host):
                self.warnings.append(f"{pending['source']}: kan ikke utlede applikasjon fra mal-URL {host}")
                continue
            connection = self.find_connection(host, pending.get('name'), pending.get('target_cluster'))
            if connection:
                connection.callers.add(pending['caller'])
                if pending.get('environment'):
                    connection.environments.add(pending['environment'])
                if pending.get('url'):
                    connection.urls.add(pending['url'])
                continue
            svc = SVC_HOST_PATTERN.match(host)
            if svc:
                cluster = 'dev-fss' if host.endswith('.svc.nais.local') else pending['cluster']
                self.add(cluster, svc.group(2), svc.group(1), pending['caller'],
                         pending.get('environment') or find_environment(svc.group(1)), pending.get('url'))
                continue
            self.warnings.append(f"{pending['source']}: fant ingen Nais-applikasjon for {host}")


def source_files(module: Path):
    main = module / 'src' / 'main'
    for directory in ('java', 'kotlin', 'resources'):
        base = main / directory
        if not base.is_dir():
            continue
        for path in sorted(base.rglob('*')):
            if not path.is_file() or path.suffix not in SOURCE_SUFFIXES:
                continue
            if path.name.startswith('application-local') or path.name in SKIPPED_SOURCE_FILES:
                continue
            if any(part in SKIPPED_SOURCE_DIRS for part in path.relative_to(base).parts):
                continue
            yield path


def collect() -> Collector:
    clusters = workflow_clusters()
    collector = Collector()
    modules = []
    for module_dir in MODULE_DIRS:
        base = REPO_ROOT / module_dir
        if base.is_dir():
            modules.extend(sorted(path for path in base.iterdir() if path.is_dir()))
    for module in modules:
        relative = module.relative_to(REPO_ROOT).as_posix()
        main_caller = None
        main_cluster = clusters.get((relative, 'config.yml'), DEFAULT_CLUSTER)
        for manifest in sorted(module.glob('config*.yml')):
            caller_cluster = clusters.get((relative, manifest.name)) or main_cluster
            for name, namespace, spec in application_names(load_yaml_documents(manifest)):
                if not name:
                    continue
                if manifest.name == 'config.yml' or main_caller is None:
                    main_caller = name
                    main_cluster = caller_cluster
                collector.register_own_application(name, namespace, spec)
                collector.add_outbound_rules(spec, name, namespace, caller_cluster,
                                             manifest.relative_to(REPO_ROOT).as_posix())
        caller = main_caller or module.name
        consumers = spring_consumers(module)
        if consumers:
            collector.add_consumers(consumers, caller, main_cluster, module)
        collector.add_source_urls(module, caller, main_cluster)
    collector.expand_templates()
    collector.resolve_pending_hosts()
    collector.warnings.extend(YAML_ERRORS)
    return collector


def commit_sha() -> str:
    sha = os.environ.get('GITHUB_SHA')
    if sha:
        return sha
    try:
        return subprocess.run(
            ['git', 'rev-parse', 'HEAD'], cwd=REPO_ROOT, capture_output=True, text=True, check=True
        ).stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return 'ukjent'


def escape_cell(value: str) -> str:
    return value.replace('|', '\\|').replace('{', '\\{') or '-'


def write_table(rows: list[list[str]], generated: str, sha: str):
    lines = [
        f'Generert {generated} fra commit `{sha[:7]}`. {len(rows)} applikasjoner.',
        '',
        '[cols="3,1,1,2,1,3,4", options="header"]',
        '|===',
        ' '.join(f'|{header}' for header in HEADERS),
    ]
    for row in rows:
        lines.append(' '.join(f'|{escape_cell(cell)}' for cell in row))
    lines.append('|===')
    TABLE_PATH.parent.mkdir(parents=True, exist_ok=True)
    TABLE_PATH.write_text('\n'.join(lines) + '\n', encoding='utf-8')


def write_workbook(rows: list[list[str]], generated: str, sha: str):
    workbook = Workbook()
    sheet = workbook.active
    sheet.title = 'Utgående'
    sheet.append(HEADERS)
    for row in rows:
        sheet.append(row)
    for cell in sheet[1]:
        cell.font = Font(bold=True)
    sheet.freeze_panes = 'A2'
    sheet.auto_filter.ref = sheet.dimensions
    for index, width in enumerate(COLUMN_WIDTHS, start=1):
        sheet.column_dimensions[get_column_letter(index)].width = width

    about = workbook.create_sheet('Om')
    about.append(['Generert', generated])
    about.append(['Commit', sha])
    about.append(['Kilde', 'consumers i application.yml og accessPolicy.outbound.rules i config*.yml'])
    about.append(['Filter', 'Bare applikasjoner utenfor namespacene ' + ', '.join(sorted(OWN_NAMESPACES))])
    about.column_dimensions['A'].width = 12
    about.column_dimensions['B'].width = 80

    XLSX_PATH.parent.mkdir(parents=True, exist_ok=True)
    workbook.save(XLSX_PATH)


def report_warnings(warnings: list[str]):
    if not warnings:
        return
    for warning in warnings:
        print(f'ADVARSEL: {warning}')
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a', encoding='utf-8') as file:
            file.write('### Ufullstendige consumers i rapporten over eksterne koblinger\n\n')
            file.writelines(f'- {warning}\n' for warning in warnings)


def main():
    collector = collect()
    rows = [connection.row() for _, connection in sorted(collector.connections.items())]
    generated = datetime.now(timezone.utc).strftime('%Y-%m-%d %H:%M UTC')
    sha = commit_sha()
    write_table(rows, generated, sha)
    write_workbook(rows, generated, sha)
    report_warnings(collector.warnings)
    print(
        f'Skrev {len(rows)} eksterne koblinger til {TABLE_PATH.relative_to(REPO_ROOT)} og {XLSX_PATH.relative_to(REPO_ROOT)}')


if __name__ == '__main__':
    main()
