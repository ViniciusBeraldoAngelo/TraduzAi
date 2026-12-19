-- Configurações do app (um usuário só): chave e valor
create table app_setting (
    setting_key varchar(60)  primary key,
    value       varchar(200) not null
);

insert into app_setting (setting_key, value) values ('daily_goal', '5');

-- Estatísticas por dia
create index ix_attempt_created_direction on practice_attempt (created_at, direction);
