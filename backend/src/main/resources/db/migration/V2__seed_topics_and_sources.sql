-- Temas do app e fontes iniciais do MVP

insert into topic (slug, name) values
    ('tecnologia',    'Tecnologia'),
    ('negocios',      'Negócios'),
    ('ciencia',       'Ciência'),
    ('mundo',         'Mundo'),
    ('esportes',      'Esportes'),
    ('futebol',       'Futebol'),
    ('games',         'Games'),
    ('esports',       'E-sports'),
    ('cultura',       'Cultura'),
    ('meio-ambiente', 'Meio ambiente');

-- The Guardian: uma fonte por seção (texto completo via API)
insert into news_source (name, type, external_section, topic_id)
select 'The Guardian - ' || t.name, 'GUARDIAN', s.section, t.id
from (values
    ('technology',  'tecnologia'),
    ('business',    'negocios'),
    ('science',     'ciencia'),
    ('world',       'mundo'),
    ('sport',       'esportes'),
    ('football',    'futebol'),
    ('games',       'games'),
    ('culture',     'cultura'),
    ('environment', 'meio-ambiente')
) as s(section, slug)
join topic t on t.slug = s.slug;

-- HLTV: RSS só com título e resumo (texto completo é colado pelo usuário)
insert into news_source (name, type, endpoint, topic_id)
select 'HLTV', 'RSS', 'https://www.hltv.org/rss/news', id from topic where slug = 'esports';

-- Artigos colados manualmente
insert into news_source (name, type) values ('Texto colado', 'MANUAL');
