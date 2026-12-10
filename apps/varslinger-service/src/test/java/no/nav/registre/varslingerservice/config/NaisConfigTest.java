package no.nav.registre.varslingerservice.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class NaisConfigTest {

    private static final String ADMIN_GROUP_PLACEHOLDER = "${DOLLY_ADMIN_GROUP:";

    @ParameterizedTest
    @ValueSource(strings = {"config.yml", "config.test.yml"})
    void shouldIncludeDefaultAdminGroupAndAllowAllUsers(String manifestPath) throws IOException {
        var application = loadYaml("application.yml", new ClassPathResource("application.yml"));
        var manifest = loadYaml(manifestPath, new FileSystemResource(manifestPath));
        var adminGroup = defaultAdminGroup(application);
        var groupIds = Arrays.stream(manifest.getPropertyNames())
                .filter(key -> key.startsWith("spec.azure.application.claims.groups[")
                        && key.endsWith("].id"))
                .<Object>map(manifest::getProperty)
                .toList();

        assertThat(manifest.getProperty("spec.azure.application.allowAllUsers")).isEqualTo(true);
        assertThat(groupIds).contains(adminGroup);
    }

    private static EnumerablePropertySource<?> loadYaml(String name, Resource resource) throws IOException {
        return (EnumerablePropertySource<?>) new YamlPropertySourceLoader().load(name, resource).getFirst();
    }

    private static String defaultAdminGroup(EnumerablePropertySource<?> application) {
        var configuredAdminGroup = (String) application.getProperty("infostripe.admin-group");
        assertThat(configuredAdminGroup).startsWith(ADMIN_GROUP_PLACEHOLDER).endsWith("}");
        return configuredAdminGroup.substring(ADMIN_GROUP_PLACEHOLDER.length(), configuredAdminGroup.length() - 1);
    }
}
