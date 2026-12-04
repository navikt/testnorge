alter table tenor_person_mal rename to soek_mal;

alter table soek_mal
    add column soek_type varchar(10) not null default 'TENOR';

drop index tenor_person_mal_type_user_idx;
drop index tenor_person_mal_bruker_navn_idx;

create index soek_mal_type_user_idx on soek_mal (soek_type, brukertype, bruker_id);
create unique index soek_mal_bruker_type_navn_idx
    on soek_mal (bruker_id, soek_type, ${malNameIndexExpression});
