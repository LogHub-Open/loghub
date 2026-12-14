# CLAUDE.md

Monorepo do LogHub (servidor de logs self-hosted, org `LogHub-Open`). Docs em pt-BR; commits em
Conventional Commits, em inglês. Plano e fases: `docs/ROADMAP.md` — uma sessão trabalha num item
só; ao concluir, marque o checkbox e anexe o link do PR.

## Pastas

- `server/` — Spring Boot 3.5, Java 17, pacote `io.loghub.loghub_api`. Rode os comandos dentro dela.
- `ui/` — React 19 + TypeScript + Vite + Tailwind 4 + Axios. Rode os comandos dentro dela.
- `contract/log-event.schema.json` — contrato do evento de log. `LogEventSchemaTest` (server) quebra
  se o schema e `dto/LogEvent.java` divergirem. Mudou o contrato? Atualize schema, DTO e
  `ui/src/types/LogEvent.ts` juntos.
- `.github/workflows/ci.yml` — um CI, jobs filtrados por caminho (`server/**` + `contract/**`, `ui/**`).

## Comandos

```bash
# server/  (./mvnw está quebrado: use o mvn do sistema)
mvn spring-boot:run                                   # perfil dev, H2, :8080
mvn spring-boot:run -Dspring-boot.run.profiles=prod   # PostgreSQL
mvn test                                              # ou -Dtest=LogControllerTest
# ui/
npm install && npm run dev                            # :5173
npm run lint && npm run build
```

## server

Camadas: `controller/` (LogController `POST/GET /api/logs`, HealthController `/health`),
`service/`, `repository/` (Spring Data JPA), `entity/` (tabela `log_events`), `dto/`, `mapper/`,
`filter/ApiKeyFilter`, `config/` (CorsConfig, DevConfig, GlobalExceptionHandler).

- Auth: `X-API-KEY` em tudo exceto `/`, `/health`, `/h2-console/**`. Chave em `loghub.api.key`
  (`${LOGHUB_API_KEY:loghub-dev-key-2024}`).
- Perfis: `dev` (padrão, H2 modo PostgreSQL, CORS `*`), `test` (H2, chave `test-api-key`),
  `prod` (PostgreSQL via `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `LOGHUB_API_KEY`).
- `ddl-auto=update`, sem ferramenta de migração.
- **CORS:** nunca abra `CorsConfig` para `*` fora do perfil dev. Mudança só de dev vai em `DevConfig`.

## ui

- `.env` (a partir de `.env.example`): `VITE_LOGHUB_API_URL` (ex.: `http://localhost:8080/api`) e
  `VITE_LOGHUB_API_KEY`.
- Todo HTTP passa por `src/api/loghubApi.ts`; não chame Axios direto nos componentes.
- Usa só `GET /logs` (filtros `application`, `environment`, `level`, `from`, `to`) e `GET /logs/:id`.
- `vite` é alias de `rolldown-vite` via `overrides` no `package.json`: não "conserte".
- Cores de nível: TRACE/DEBUG cinza, INFO azul, WARN amarelo, ERROR vermelho.
