# CLAUDE.md

Monorepo do LogHub (servidor de logs self-hosted, org `LogHub-Open`). Docs em pt-BR; commits em
Conventional Commits, em inglês. Plano e fases: `docs/ROADMAP.md` — uma sessão trabalha num item
só; ao concluir, marque o checkbox e anexe o link do PR.

**Nunca adicione atribuição:** nada de `Co-Authored-By:` nos commits nem de "Generated with Claude
Code" na descrição ou nos comentários dos PRs.

## Pastas

- `server/` — Spring Boot 3.5, Java 17, pacote `io.loghub.loghub_api`. Rode os comandos dentro dela.
- `ui/` — React 19 + TypeScript + Vite + Tailwind 4 + Axios. Rode os comandos dentro dela.
- `contract/log-event.schema.json` — contrato do evento de log. `LogEventSchemaTest` (server) quebra
  se o schema e `dto/LogEvent.java` divergirem. Mudou o contrato? Atualize schema, DTO e
  `ui/src/types/LogEvent.ts` juntos.
- `Dockerfile` (raiz) — imagem única: build do `ui/`, `dist` em `static/` do Spring, jar. Heap por
  `JAVA_OPTS` (padrão `-XX:MaxRAMPercentage=75`).
- `docker-compose.yml` (+ `docker-compose.postgres.yml`) — exemplos de uso da imagem.
- `.github/workflows/docker.yml` — build da imagem em PR; em push na `main`, publica
  `ghcr.io/loghub-open/loghub` (`latest` + SHA, amd64/arm64).
- `.github/workflows/ci.yml` — um CI, jobs filtrados por caminho (`server/**` + `contract/**`, `ui/**`).

## Comandos

```bash
# server/  (./mvnw está quebrado: use o mvn do sistema)
mvn spring-boot:run                                   # perfil dev (via pom), H2, :8080
mvn test                                              # ou -Dtest=LogControllerTest
# ui/
npm install && npm run dev                            # :5173, proxy de /api para :8080
npm run lint && npm run build
```

## server

Camadas: `controller/` (LogController `POST/GET /api/logs`, HealthController `/health`),
`service/`, `repository/` (Spring Data JPA), `entity/` (tabela `log_events`), `dto/`, `mapper/`,
`filter/ApiKeyFilter`, `config/GlobalExceptionHandler`. `UiController` serve a SPA (fallback para
`index.html`) e `/env-config.js`.

- Auth: `X-API-KEY` só em `/api/**`. Chave em `loghub.api.key`
  (`${LOGHUB_API_KEY:loghub-dev-key-2024}`).
- Banco sem perfil (jar/imagem): SQLite em `/data/loghub.db`, ou PostgreSQL quando `DATABASE_URL`
  (URL JDBC) estiver definida, com `DATABASE_USERNAME`/`DATABASE_PASSWORD`. Perfis: `dev` (H2,
  ativado só pelo `mvn spring-boot:run`), `test` (H2, chave `test-api-key`, `ddl-auto=validate`).
- Schema só por Flyway: `db/migration/{postgresql,sqlite}/`. Mudou o schema? Nova `V<n>` nas duas
  pastas (o H2 roda a do PostgreSQL).
- Sem CORS: UI e API têm a mesma origem (em dev, pelo proxy do Vite).

## ui

- Chama `/api` relativo. A API key vem de `window.__ENV__`, carregado de `/env-config.js` (provisório
  até a Fase 3).
- Todo HTTP passa por `src/api/loghubApi.ts`; não chame Axios direto nos componentes.
- Usa só `GET /logs` (filtros `application`, `environment`, `level`, `from`, `to`) e `GET /logs/:id`.
- `vite` é alias de `rolldown-vite` via `overrides` no `package.json`: não "conserte".
- Cores de nível: TRACE/DEBUG cinza, INFO azul, WARN amarelo, ERROR vermelho.
