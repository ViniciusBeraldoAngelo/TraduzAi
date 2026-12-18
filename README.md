# TraduzAi

Aplicação para praticar inglês traduzindo **notícias reais** nos dois sentidos (EN→PT e PT→EN), com **correção feita por IA**: nota, erros explicados, versão sugerida e vocabulário novo.

> Projeto pessoal e de portfólio. Uso individual, sem login.

## Funcionalidades do MVP

| Status | Funcionalidade |
|---|---|
| ✅ | Temas de interesse que filtram o feed |
| ✅ | Cadastro de fontes (feeds RSS/Atom e texto colado) |
| ⏳ | Busca automática de notícias pelos feeds |
| ⏳ | Prática EN→PT e PT→EN, por parágrafo ou artigo inteiro |
| ⏳ | Correção por IA (Gemini): nota 0–10, erros, versão sugerida, vocabulário |
| ⏳ | Modo ajuda: tradução da palavra ao passar o mouse |
| ⏳ | Histórico, vocabulário salvo e ranking de erros frequentes |

## Arquitetura

```
frontend (React + Vite + TS)  ──/api──►  backend (Spring Boot 4, Java 21)  ──►  PostgreSQL 16
                                              │
                                              ├── NewsProvider: feeds RSS/Atom, texto colado
                                              └── TranslationEvaluator: Gemini
```

- **Fontes plugáveis:** cada tipo de fonte implementa a mesma interface `NewsProvider`. Um site novo com RSS é só uma linha na tabela `news_source`, sem código novo.
- **IA atrás de interface:** o provedor de IA pode ser trocado sem mexer no restante.
- **Cache de tudo que vem da IA:** traduções e glossários ficam no banco e só são gerados uma vez por parágrafo.
- **Banco versionado com Flyway:** `backend/src/main/resources/db/migration`.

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

# 2. Back-end (Java 21 + Maven)
cd backend
mvn spring-boot:run

# 3. Front-end (Node 22)
cd frontend
npm install
npm run dev               # http://localhost:5173 (o /api é repassado para :8080)
```

### Testes

```bash
cd backend && mvn verify
cd frontend && npm run build && npm run lint
```

## API (fase 1)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/topics` | Lista os temas |
| PUT | `/api/topics/selection` | Define os temas selecionados |
| GET | `/api/sources` | Lista as fontes |
| POST | `/api/sources` | Cadastra uma fonte (feed RSS ou Atom) |
| PATCH | `/api/sources/{id}` | Atualiza uma fonte (ex.: ativar ou desativar) |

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
2. Busca de notícias e feed
3. Prática com IA, modo ajuda e histórico
4. Vocabulário e estatísticas
5. Deploy
