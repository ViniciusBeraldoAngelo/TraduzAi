-- Troca o Guardian por fontes com licença aberta.
-- Os termos da Guardian Open Platform proíbem traduzir o conteúdo e usá-lo com IA,
-- e exigem apagá-lo em até 24 horas, o que conflita com o propósito do TraduzAi.

-- 1. Remove as fontes e o tipo GUARDIAN
delete from news_source where type = 'GUARDIAN';

alter table news_source drop constraint ck_source_guardian_section;
alter table news_source drop constraint news_source_type_check;
alter table news_source add constraint news_source_type_check check (type in ('RSS', 'MANUAL'));
alter table news_source drop column external_section;

-- 2. Autor do artigo: as licenças Creative Commons exigem atribuição
alter table article add column author varchar(300);

-- 3. Novo tema
insert into topic (slug, name) values ('saude', 'Saúde');

-- 4. Global Voices: RSS com texto completo, licença CC BY (permite traduzir com atribuição)
insert into news_source (name, type, endpoint, topic_id)
select 'Global Voices - ' || t.name, 'RSS', 'https://globalvoices.org/-/topics/' || s.feed || '/feed/', t.id
from (values
    ('technology',              'tecnologia'),
    ('economics-business',      'negocios'),
    ('science',                 'ciencia'),
    ('international-relations', 'mundo'),
    ('sport',                   'esportes'),
    ('arts-culture',            'cultura'),
    ('environment',             'meio-ambiente'),
    ('health',                  'saude')
) as s(feed, slug)
join topic t on t.slug = s.slug;

-- 5. The Conversation: Atom com texto completo, licença CC BY-ND
--    (prática pessoal permitida; as traduções não devem ser publicadas)
insert into news_source (name, type, endpoint, topic_id)
select 'The Conversation - ' || t.name, 'RSS', 'https://theconversation.com/us/' || s.feed || '/articles.atom', t.id
from (values
    ('technology',  'ciencia'),
    ('business',    'negocios'),
    ('environment', 'meio-ambiente'),
    ('health',      'saude'),
    ('arts',        'cultura')
) as s(feed, slug)
join topic t on t.slug = s.slug;
