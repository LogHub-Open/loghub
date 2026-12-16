# CLAUDE.md

Monorepo do LogHub (servidor de logs self-hosted, org `LogHub-Open`). Docs em pt-BR; commits em
Conventional Commits, em inglês. Plano e fases: `docs/ROADMAP.md` — uma sessão trabalha num item
só; ao concluir, marque o checkbox e anexe o link do PR.

**Nunca adicione atribuição:** nada de `Co-Authored-By:` nos commits nem de "Generated with Claude
Code" na descrição ou nos comentários dos PRs.

## Pastas

- `server/` — Spring Boot 3.5, Java 17, pacote `io.loghub.loghub_api`. Rode os comandos dentro dela.
- `ui/` — React 19 + TypeScript + Vite + Tailwind 4 + Axios. Rode os comandos dentro dela.
- `contract/openapi.json` — OpenAPI 3.1 gerado do código (springdoc; Swagger UI em `/docs`, spec em
  `/v3/api-docs`). `OpenApiContractTest` falha se o arquivo divergir do código: regere com
  `mvn test -Dtest=OpenApiContractTest -Dopenapi.write=true` e commite. O contrato do evento é
  `components.schemas.LogEvent`; `LogEventSchemaTest` confere que ele e o Bean Validation de
  `dto/LogEvent.java` dão o mesmo veredito. Mudou o contrato? Atualize DTO, `openapi.json` e
  `ui/src/types/LogEvent.ts` juntos.
- `Dockerfile` (raiz) — imagem única: build do `ui/`, `dist` em `static/` do Spring, jar. Heap por
  `JAVA_OPTS` (padrão `-XX:MaxRAMPercentage=75`).
- `docker-compose.yml` (+ `docker-compose.postgres.yml`) — exemplos de uso da imagem.
- `scripts/load-test.sh` — teste de carga da ingestão (`curl`/`xargs`); resultado com SQLite em `docs/ROADMAP.md` (Fase 4).
- `.github/workflows/docker.yml` — build da imagem em PR; em push na `main`, publica
  `ghcr.io/loghub-open/loghub` (`latest` + SHA, amd64/arm64); em tag `v*`, publica a versão
  (`v0.1.0` → `0.1.0` e `0.1`). Release: versão no `server/pom.xml` e no `CHANGELOG.md`, merge,
  tag `vX.Y.Z` na `main` e GitHub Release com a seção do CHANGELOG.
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

Camadas: `controller/` (LogController `POST/GET /api/logs`, AuthController `/api/auth/*`,
ApplicationController `/api/applications` (listar, criar, `/{id}/revoke`), HealthController `/health`),
`service/`, `repository/` (Spring Data JPA), `entity/` (tabela `log_events`), `dto/`, `mapper/`,
`filter/AuthFilter`, `config/{GlobalExceptionHandler,Bootstrap}`. `UiController` serve a SPA
(fallback para `index.html`).

- Auth (`AuthFilter`): `POST /api/logs` só com `X-API-KEY` da aplicação (tabela `applications`,
  SHA-256 da chave); `POST /api/auth/login` aberto; resto de `/api/**` só com sessão do admin
  (`AuthController`, tabela `users`, BCrypt). Sem Spring Security: só `spring-security-crypto`.
- `Bootstrap`: no primeiro boot cria o admin e a aplicação `default`, com credenciais aleatórias
  mostradas uma vez no log. Valores fixos só em `dev`/`test` (`loghub.default-app-key`, admin/admin).
- Banco sem perfil (jar/imagem): SQLite em `/data/loghub.db`, ou PostgreSQL quando `DATABASE_URL`
  (URL JDBC) estiver definida, com `DATABASE_USERNAME`/`DATABASE_PASSWORD`. Perfis: `dev` (H2,
  ativado só pelo `mvn spring-boot:run`), `test` (H2, chave `test-api-key`, admin/admin, `ddl-auto=validate`).
- Schema só por Flyway: `db/migration/{postgresql,sqlite}/`. Mudou o schema? Nova `V<n>` nas duas
  pastas (o H2 roda a do PostgreSQL).
- Retenção: `LogEventService.purgeExpired` (`@Scheduled`) apaga eventos mais velhos que
  `LOGHUB_RETENTION_DAYS` (padrão 14, `0` desliga); `LOGHUB_RETENTION_CRON` (padrão `0 0 3 * * *`).
- Sem CORS: UI e API têm a mesma origem (em dev, pelo proxy do Vite).

## ui

- Chama `/api` relativo, autenticada pelo cookie de sessão; sem sessão, `App` mostra `LoginPage`.
  Sem router: `App` alterna `LogsPage` e `ApplicationsPage` pelo cabeçalho.
- Todo HTTP passa por `src/api/loghubApi.ts`; não chame Axios direto nos componentes.
- Usa `/auth/{me,login,logout}`, `/applications` e `GET /logs` (filtros `application`, `environment`, `level`, `from`, `to`) e `GET /logs/:id`.
- `vite` é alias de `rolldown-vite` via `overrides` no `package.json`: não "conserte".
- Cores de nível: TRACE/DEBUG cinza, INFO azul, WARN amarelo, ERROR vermelho.
