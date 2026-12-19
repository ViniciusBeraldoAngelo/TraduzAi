# TraduzAi

Aplicação para praticar inglês traduzindo **notícias reais** nos dois sentidos (EN→PT e PT→EN), com **correção feita por IA**: nota, erros explicados, versão sugerida e vocabulário novo.

> Projeto pessoal e de portfólio. Uso individual, sem login.

## Funcionalidades do MVP

| Status | Funcionalidade |
|---|---|
| ✅ | Temas de interesse que filtram o feed |
| ✅ | Cadastro de fontes (feeds RSS/Atom e texto colado) |
| ✅ | Busca automática de notícias pelos feeds (RSS e Atom), com texto completo quando a fonte entrega |
| ✅ | Feed por tema, leitura do artigo em parágrafos e colagem de artigos ou do texto completo |
| ✅ | Prática EN→PT e PT→EN, parágrafo a parágrafo (com "corrigir todos") ou do artigo inteiro numa tradução só |
| ✅ | Correção por IA (Gemini): nota 0–10, erros marcados no texto, versão sugerida, vocabulário |
| ✅ | Rascunho salvo sozinho (com cópia no aparelho sem internet) e novas tentativas com histórico |
| ✅ | Modo ajuda: tradução no contexto ao passar o mouse ou tocar (Alt+H) |
| ✅ | Tema claro/escuro, interface em PT/EN, fonte ajustável e atalhos de teclado |
| ✅ | Histórico de tentativas com nota, erros, versão sugerida e evolução entre tentativas |
| ✅ | Vocabulário salvo, com busca, inclusão manual e remoção com desfazer |
| ✅ | Painel de evolução: nota média e parágrafos por dia, erros mais frequentes |
| ✅ | Meta diária configurável e sequência de dias (1 parágrafo corrigido conta o dia) |

## Arquitetura

```
frontend (React + Vite + TS)  ──/api──►  backend (Spring Boot 4, Java 21)  ──►  PostgreSQL 16
                                              │
                                              ├── NewsProvider: feeds RSS/Atom, texto colado
                                              └── TranslationEvaluator: Gemini (ou simulado, sem chave)
```

- **Fontes plugáveis:** cada tipo de fonte implementa a mesma interface `NewsProvider`. Um site novo com RSS é só uma linha na tabela `news_source`, sem código novo.
- **IA atrás de interface:** o provedor de IA pode ser trocado sem mexer no restante.
- **Cache de tudo que vem da IA:** traduções e glossários ficam no banco e só são gerados uma vez por parágrafo.
- **Banco versionado com Flyway:** `backend/src/main/resources/db/migration`.

## Busca de notícias

- A cada 5 minutos, o app busca as fontes ativas cujo intervalo (padrão de 3 horas) já passou. Também dá para buscar na hora pelo feed ou pela tela de configurações.
- Cada busca lê até 20 itens por fonte e ignora artigos que já existem (pelo link).
- Se o item traz o corpo do artigo, ele é dividido em parágrafos (legendas, imagens e rodapés ficam de fora). Se traz só o resumo, o artigo entra como "Só resumo" e o texto completo pode ser colado depois.
- Uma falha em uma fonte é registrada e não afeta as outras.
- Todo dia às 3h30, artigos buscados há mais de 30 dias são apagados. Os colados manualmente ficam, e o histórico de prática guarda uma cópia do texto.
- Para desligar as tarefas automáticas: `INGESTION_ENABLED=false`.

## IA (Gemini)

- A chave fica em `GEMINI_API_KEY` no `.env`. Sem chave, o app usa uma correção **simulada** (avisada no log), útil para desenvolver.
- Modelo padrão: `gemini-3.5-flash-lite`. Nos testes, respondeu em cerca de 2 segundos com correção de boa qualidade; os modelos maiores ficaram sobrecarregados (HTTP 503) ou passaram de 1 minuto.
- Saída estruturada (JSON Schema) e validação da resposta: nota entre 0 e 10 em passos de 0,5, tipos de erro de uma lista fechada, limites de quantidade.
- Novas tentativas automáticas, com espera crescente, quando a API está sobrecarregada (429/5xx).
- Proteção contra injeção de instruções: notícias e traduções vão entre marcações e o modelo é instruído a tratá-las como dados.
- A tradução para o português (modo PT→EN) e os glossários são gerados uma vez por parágrafo e guardados no banco.

## Como rodar

### Tudo com Docker

```bash
cp .env.example .env      # preencha as chaves quando forem necessárias
docker compose up --build
```

- Front-end: http://localhost:3000
- API e Swagger: http://localhost:8080/swagger-ui.html

### Desenvolvimento

```bash
# 1. Banco
docker compose up -d db

# 2. Back-end (Java 21; o Maven Wrapper baixa o Maven sozinho)
cd backend
./mvnw spring-boot:run        # no Windows: .\mvnw.cmd spring-boot:run

# 3. Front-end (Node 22)
cd frontend
npm install
npm run dev               # http://localhost:5173 (o /api é repassado para :8080)
```

### Testes

```bash
cd backend && ./mvnw verify
cd frontend && npm run build && npm run lint
```

## API

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/topics` | Lista os temas |
| PUT | `/api/topics/selection` | Define os temas selecionados |
| GET | `/api/sources` | Lista as fontes |
| POST | `/api/sources` | Cadastra uma fonte (feed RSS ou Atom) |
| PATCH | `/api/sources/{id}` | Atualiza uma fonte (ex.: ativar ou desativar) |
| POST | `/api/sources/{id}/fetch` | Busca agora as notícias de uma fonte |
| POST | `/api/sources/fetch` | Busca agora todas as fontes ativas |
| GET | `/api/articles?topicId=&page=&size=` | Feed (sem `topicId`, usa os temas selecionados) |
| GET | `/api/articles/{id}` | Artigo com os parágrafos |
| POST | `/api/articles/manual` | Cria um artigo a partir de um texto colado |
| PUT | `/api/articles/{id}/content` | Cola o texto completo de um artigo que só tinha resumo |
| GET | `/api/articles/{id}/practice?direction=EN_PT\|PT_EN` | Parágrafos, rascunhos e tentativas (por parágrafo e do artigo inteiro) e meta do dia |
| GET | `/api/articles/{id}/glossary?lang=EN\|PT` | Glossário do modo ajuda (gerado uma vez e guardado) |
| PUT | `/api/practice/drafts` | Salva o rascunho de um parágrafo |
| POST | `/api/practice/attempts` | Envia a tradução de um parágrafo para correção |
| PUT | `/api/practice/article-drafts` | Salva o rascunho do artigo inteiro |
| POST | `/api/practice/article-attempts` | Envia a tradução do artigo inteiro para correção (uma nota só) |
| GET | `/api/practice/attempts?direction=&page=&size=` | Histórico de tentativas, com número da tentativa e nota anterior |
| GET | `/api/stats/summary?days=&direction=` | Meta de hoje, sequência, série diária e erros mais frequentes |
| GET/PUT | `/api/settings` | Configurações (meta diária de 1 a 30 parágrafos) |
| GET/POST/DELETE | `/api/vocabulary` | Vocabulário salvo (sem duplicar) |

Os erros seguem o formato ProblemDetail (RFC 9457).

## Fontes de notícias

| Fonte | Formato | Conteúdo | Licença |
|---|---|---|---|
| [Global Voices](https://globalvoices.org/feeds/) (8 temas) | RSS | Texto completo | CC BY: permite traduzir, com atribuição |
| [The Conversation](https://theconversation.com/us/feeds) (5 seções) | Atom | Texto completo | CC BY-ND: prática pessoal; as traduções não são publicadas |
| HLTV | RSS | Título e resumo; o texto completo é colado pelo usuário | Uso pessoal |
| Texto colado | Manual | O que o usuário colar | Uso pessoal |

Cada artigo guarda o autor e o link do original, para dar a atribuição que as licenças pedem.

**Por que não o The Guardian:** os termos da Guardian Open Platform proíbem traduzir o conteúdo e usá-lo com IA, e exigem apagá-lo em até 24 horas. Isso conflita com o propósito do app.

## Roadmap

1. ✅ Estrutura, banco, temas e fontes
2. ✅ Busca de notícias e feed
3. ✅ Prática com IA, modo ajuda, rascunhos e tentativas
4. ✅ Histórico, vocabulário, estatísticas e meta diária
5. Deploy
