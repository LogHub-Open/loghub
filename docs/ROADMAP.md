# Roadmap — LogHub 2.0 (simples e plug and play)

Plano para sair de 3 serviços separados, pensados para o Raspberry Pi de testes, e chegar a um
produto open source self-hosted que se instala com um `docker run` e se integra com uma linha de
configuração em qualquer linguagem.

Este arquivo vive em `LogHub-Open/loghub`, em `docs/ROADMAP.md`.

## Arquitetura alvo

```
Apps (Java, Node, curl, OTel…)
   │  POST /api/logs  (lote JSON, X-API-KEY por aplicação)
   ▼
┌──────────────────────────── ghcr.io/loghub-open/loghub ───┐
│ Spring Boot: API + UI React (estáticos) + login + limpeza │
│ SQLite em /data (padrão)  ──ou──  Postgres (DATABASE_URL) │
└───────────────────────────────────────────────────────────┘
```

| Repo | Conteúdo | Publica em |
|---|---|---|
| `loghub` | `server/` + `ui/` + `contract/` (JSON Schema) + `docs/` + `docker-compose.yml` | `ghcr.io/loghub-open/loghub` |
| `loghub-sdk-java` | o `loghub-sdk` atual, renomeado | Maven Central |
| `loghub-sdk-node` | `@loghub-open/pino` (Winston depois) | npm |
| `.github` | perfil da org, CONTRIBUTING, templates | — |

**Decisões já tomadas:** documentação em pt-BR; Java + React (sem reescrita); SDKs num
repositório por linguagem; o contrato é validado por um JSON Schema, não copiado à mão; o
material do Pi é apagado.

**Fora do escopo (de propósito):** busca full-text avançada, alertas, multi-tenant, ClickHouse.

---

## Fase 0 — Limpeza do teste no Pi ✅ (14/12/2026)

- [x] Apagar `fluxo-deploy-loghub.md` e `loghub-deploy/` (inclusive o `.env`) — movidos para a lixeira
- [x] Apagar o `docker-compose.yml` da raiz (substituído na Fase 2)
- [x] Reescrever a seção Deploy do `CLAUDE.md` da raiz
- [x] Descartar a mudança local de heap no `loghub-api/Dockerfile`
- [x] Trocar os checkouts locais para `master`/`main` atualizados
- [x] Fechar `loghub-api#21` (já corrigida no commit `9cbc65d`)
- [x] Remover as permissões de SSH para o Pi de `.claude/settings.local.json`

**Pronto quando:** `grep -ri "192.168\|raspberry" .` não acha nada fora do `.git` e deste roadmap.
Resta o IP fixo `172.19.0.1` em `loghub-ui/nginx.conf`, que sai na Fase 2 junto com o nginx.

## Fase 1 — Monorepo `loghub` ✅ (14/12/2026)

- [x] Criar `LogHub-Open/loghub` (https://github.com/LogHub-Open/loghub/pull/1)
- [x] Trazer `loghub-api` para `server/` e `loghub-ui` para `ui/` com `git subtree`, preservando o histórico (https://github.com/LogHub-Open/loghub/pull/1)
- [x] CI com filtro por caminho (`server/**`, `ui/**`), juntando os dois `ci.yml` atuais (https://github.com/LogHub-Open/loghub/pull/1)
- [x] `contract/log-event.schema.json`, gerado a partir de `dto/LogEvent.java` e testado no CI do server (https://github.com/LogHub-Open/loghub/pull/1)
- [x] Transferir as issues abertas (`loghub-api#19` → https://github.com/LogHub-Open/loghub/issues/2, `loghub-ui#16` → https://github.com/LogHub-Open/loghub/issues/3); fechar `loghub-ui#3`, que fica obsoleta (https://github.com/LogHub-Open/loghub/pull/1)
- [x] Arquivar `loghub-api` e `loghub-ui`, com o README apontando para o `loghub` (https://github.com/LogHub-Open/loghub/pull/1)
- [x] README de entrada do `loghub`: o que é, como rodar, como integrar (os detalhes vêm na Fase 6) (https://github.com/LogHub-Open/loghub/pull/1)

**Pronto quando:** o CI do `loghub` passa e os repositórios antigos estão arquivados.

**Decisões da execução (14/12/2026):** o CI usa `dorny/paths-filter` para rodar só o job afetado
(`server` também roda quando `contract/**` muda); o teste `LogEventSchemaTest` exige o mesmo
veredito do schema e da Bean Validation; os campos opcionais do schema aceitam `null`, como o DTO;
`./mvnw` continua quebrado, o CI usa o `mvn` do sistema.

## Fase 2 — Uma imagem, zero dependências ✅ (14/12/2026)

- [x] Dockerfile multi-stage: build do `ui/`, depois `ui/dist` em `static/` do Spring, depois o jar (https://github.com/LogHub-Open/loghub/pull/5)
- [x] UI chama `/api` relativo; remover nginx, `env-config.js`, certificados e `CorsConfig` (https://github.com/LogHub-Open/loghub/pull/5)
- [x] SQLite por padrão em `/data/loghub.db`; Postgres quando `DATABASE_URL` estiver definida (https://github.com/LogHub-Open/loghub/pull/6)
- [x] Flyway no lugar de `ddl-auto=update` (a Fase 3 muda o schema e precisa de migração versionada) (https://github.com/LogHub-Open/loghub/pull/6)
- [x] Heap configurável por `JAVA_OPTS`, com padrão sensato (https://github.com/LogHub-Open/loghub/pull/5)
- [x] Publicar `ghcr.io/loghub-open/loghub` (`latest` + SHA; tag de versão na Fase 6) (https://github.com/LogHub-Open/loghub/pull/7)
- [x] `docker-compose.yml` de exemplo: o LogHub sozinho e uma variante com Postgres (https://github.com/LogHub-Open/loghub/pull/7)

**Pronto quando:** `docker run -p 8080:8080 -v loghub-data:/data ghcr.io/loghub-open/loghub`
sobe a UI em `http://localhost:8080` e aceita logs, sem nenhuma outra configuração.

**Decisões da execução (14/12/2026):** o `env-config.js` não saiu de todo: o Spring o serve em
`/env-config.js` (`UiController`) com a chave global, como o nginx fazia; a remoção fica para a
Fase 3. `ApiKeyFilter` protege só `/api/**`. O fallback da SPA cobre rotas de um segmento, porque a UI
ainda não tem router.
Banco: sem perfil, o jar usa SQLite (`journal_mode=WAL`, `busy_timeout=5000`) ou o PostgreSQL de
`DATABASE_URL` (URL JDBC); sai o perfil `prod`. Migrações por vendor em `db/migration/{vendor}`,
porque o identity não é portável; o H2 dos testes roda a do PostgreSQL com `ddl-auto=validate`.
Sem baseline do Flyway para bancos criados pelo antigo `ddl-auto=update`: não há instalação a migrar.
Publicação: `.github/workflows/docker.yml` só faz build em PR e publica `latest` + SHA em push na
`main`, amd64/arm64 sem QEMU (o estágio final não tem `RUN`). A variante Postgres é um segundo
arquivo (`docker-compose.postgres.yml`) sobreposto ao primeiro, não `profiles`: com `profiles` as
duas variantes disputariam a porta 8080. O pacote no GHCR nasce privado: torná-lo público uma vez,
nas configurações do pacote na org.

## Fase 3 — Autenticação de verdade

- [x] Admin criado por `LOGHUB_ADMIN_EMAIL`/`LOGHUB_ADMIN_PASSWORD` ou pela tela de primeiro acesso (https://github.com/LogHub-Open/loghub/pull/9)
- [x] Login da UI por sessão (cookie `HttpOnly`); a API key deixa de ir para o navegador (https://github.com/LogHub-Open/loghub/pull/9)
- [x] Tabela de aplicações, com uma chave de ingestão por aplicação (guardada como hash, exibida uma vez só) (https://github.com/LogHub-Open/loghub/pull/10)
- [x] Tela para criar, listar e revogar aplicações e chaves (https://github.com/LogHub-Open/loghub/pull/10)
- [x] A chave identifica a aplicação: o campo `application` do evento passa a ser opcional e não pode divergir (https://github.com/LogHub-Open/loghub/pull/9)
- [x] Remover a chave global `LOGHUB_API_KEY` (https://github.com/LogHub-Open/loghub/pull/9)
- [x] Remover `/env-config.js` (`UiController`), que até aqui entrega a chave global ao navegador (dívida da Fase 2) (https://github.com/LogHub-Open/loghub/pull/9)
- [x] Nenhuma credencial padrão em produção: remover `loghub-dev-key-2024` da imagem, do `docker-compose.yml` e do README (o valor fixo só pode existir nos perfis `dev`/`test`) (https://github.com/LogHub-Open/loghub/pull/9)
- [x] Primeiro boot sem credencial configurada: gerar uma chave aleatória (`SecureRandom`, ≥ 32 bytes) para uma aplicação inicial `default`, e uma senha aleatória para o admin se `LOGHUB_ADMIN_PASSWORD` não estiver definida; registrar as duas **uma única vez** no log do container (`docker logs`), guardando só o hash no banco (https://github.com/LogHub-Open/loghub/pull/9)

**Pronto quando:** revogar a chave de uma aplicação bloqueia só ela, nenhuma chave aparece no
código da página, e um `docker run` sem variáveis não aceita nenhuma chave conhecida publicamente.

> Decisão (14/12/2026): a chave gerada no primeiro boot é a da aplicação `default`, não uma
> chave global, para não contrariar o item "Remover a chave global". Assim `docker run` + `curl`
> continua funcionando de imediato, com a chave lida no `docker logs`.

**Decisões da execução (14/12/2026):** não há tela de primeiro acesso: numa instância exposta, quem
chegasse primeiro viraria admin. O admin vem de `LOGHUB_ADMIN_PASSWORD` (aplicada a cada boot) ou de
uma senha gerada no primeiro boot e mostrada uma vez no log. Login com filtro próprio (`AuthFilter`)
e `HttpSession`, sem Spring Security: só `spring-security-crypto` (BCrypt). `SameSite=Lax` cobre CSRF.
Chave com `application` divergente: 400. Rate limit do login: 10 falhas em 15 min por IP, em memória.

## Fase 4 — Ingestão em lote e limpeza

- [x] `POST /api/logs` aceita um evento ou um array (limite de eventos e de bytes por request): até 1.000 eventos e 1 MB — [#11](https://github.com/LogHub-Open/loghub/pull/11)
- [x] Resposta do lote: aceitos e rejeitados, com o motivo (200 com `accepted` e `rejected[{index, reason}]`) — [#11](https://github.com/LogHub-Open/loghub/pull/11)
- [x] `LOGHUB_RETENTION_DAYS` (padrão 14) e um job diário de limpeza (`LOGHUB_RETENTION_CRON` antecipa em teste) — [#12](https://github.com/LogHub-Open/loghub/pull/12)
- [x] Teste de carga simples (por exemplo, 1.000 eventos/s por 1 min) para registrar o limite com SQLite: `scripts/load-test.sh` — [#14](https://github.com/LogHub-Open/loghub/pull/14)

> Resultado (15/12/2026, imagem local com SQLite, lotes de 100 eventos, notebook de 16 núcleos e 32 GB):
>
> | Alvo | Duração | Aceitos | Erros | Latência p50 / p95 / máx |
> |---|---|---|---|---|
> | 1.000 eventos/s | 60 s | 60.000 (998/s) | 0 | — |
> | 1.000 eventos/s | 30 s | 30.000 (998/s) | 0 | 0,11 / 0,54 / 0,74 s |
> | 5.000 eventos/s | 30 s | 149.800 (4.983/s) | 2 × 500 | 0,35 / 0,94 / 5,06 s |
> | 10.000 eventos/s | 30 s | 300.000 (9.980/s) | 0 | 0,28 / 0,58 / 0,95 s |
> | 20.000 eventos/s | 30 s | 599.900 (17.043/s) | 1 × 500 | 4,31 / 5,78 / 9,85 s |
>
> Limite com SQLite: cerca de 10.000 eventos/s sustentados; acima disso a latência passa de
> segundos. Os 500 são `SQLITE_BUSY` depois do `busy_timeout` de 5 s (um escritor por vez): o SDK
> deve tentar de novo em 5xx. Volume maior: PostgreSQL.
- [x] OpenAPI gerado do código: `springdoc-openapi` no server, Swagger UI em `/docs` e spec em `/v3/api-docs` — [#13](https://github.com/LogHub-Open/loghub/pull/13)
- [x] `contract/openapi.json` commitado; o CI regera e falha se o arquivo estiver diferente (`OpenApiContractTest`) — [#13](https://github.com/LogHub-Open/loghub/pull/13)
- [x] O `log-event.schema.json` vira `components.schemas.LogEvent` do OpenAPI (remover o arquivo avulso e apontar o teste do contrato para o OpenAPI) — [#13](https://github.com/LogHub-Open/loghub/pull/13)

**Pronto quando:** um lote de 500 eventos entra num request só, eventos mais velhos que a
retenção somem no dia seguinte, e `/docs` mostra a API inteira (com lote e chave por aplicação).

> Decisão (14/12/2026): OpenAPI gerado do código, não escrito à mão antes. Entra só na Fase 4
> porque as Fases 3 e 4 mudam a API. Os SDKs **não** são gerados do OpenAPI: eles são adaptadores
> de logger (fila, lote, fail-safe) e só validam os eventos contra `components.schemas.LogEvent`.

## Fase 5 — SDKs plug and play

**Java (`loghub-sdk-java`):**
- [x] Renomear `loghub-sdk` para `loghub-sdk-java` (o GitHub redireciona o nome antigo) — [#15](https://github.com/LogHub-Open/loghub-sdk-java/pull/15)
- [x] Envio em lote (por tamanho ou por tempo) e chave por aplicação — [#16](https://github.com/LogHub-Open/loghub-sdk-java/pull/16), [#17](https://github.com/LogHub-Open/loghub-sdk-java/pull/17)
- [x] Publicar no Maven Central (namespace `io.github.loghub-open`, assinatura GPG, `central-publishing-maven-plugin`) em vez do GitHub Packages — [#19](https://github.com/LogHub-Open/loghub-sdk-java/pull/19), [#20](https://github.com/LogHub-Open/loghub-sdk-java/pull/20)
- [x] CI valida os eventos gerados contra `components.schemas.LogEvent` do `contract/openapi.json` — [#18](https://github.com/LogHub-Open/loghub-sdk-java/pull/18), [#20](https://github.com/LogHub-Open/loghub-sdk-java/pull/20)
- [x] Fechar ou resolver `loghub-sdk#4` — fechado sem mudança ([#4](https://github.com/LogHub-Open/loghub-sdk-java/issues/4))

**Node (`loghub-sdk-node`):**
- [x] Criar o repositório e o pacote `@loghub-open/pino` (transport, worker thread, lote, fila limitada que descarta, nunca lança erro) — [#1](https://github.com/LogHub-Open/loghub-sdk-node/pull/1)
- [x] Mapear níveis (fatal → ERROR) e `msg`/`time`/campos para `message`/`timestamp`/`metadata` — [#1](https://github.com/LogHub-Open/loghub-sdk-node/pull/1)
- [x] CI valida contra o schema; publicar no npm — [#1](https://github.com/LogHub-Open/loghub-sdk-node/pull/1), [#2](https://github.com/LogHub-Open/loghub-sdk-node/pull/2), [#3](https://github.com/LogHub-Open/loghub-sdk-node/pull/3)
- [x] Integrar no Comandou (`src/shared/lib/logger.ts`) como primeiro usuário real — [Raiz-Labs/comandou-api#129](https://github.com/Raiz-Labs/comandou-api/pull/129)

**Pronto quando:** integrar exige só instalar o pacote e adicionar uma linha de config com a URL e a chave.

> Decisões (15/12/2026):
> - Java: o groupId vira `io.github.loghub-open` (pom pai `loghub-sdk-java`), mas os pacotes Java
>   continuam `io.loghub.*`, para não quebrar `logback.xml` e imports.
> - Java: `application` passa a ser opcional (padrão vazio). A chave identifica a aplicação, e o
>   antigo padrão `unknown` faria o servidor rejeitar todo evento.
> - `loghub-sdk#4` fechado sem mudança: o match parcial é desejado e o custo é irrelevante perto
>   do JSON e do HTTP.
> - Os dois SDKs repetem o envio em 5xx e em erro de rede (500 ms e 2 s), como pede a nota da Fase 4.
>   O Node não repete no shutdown, para caber nos 10 s que o pino espera o transport.
> - Publicação nos dois SDKs por push de tag `v*`, com a versão tirada da tag. O namespace
>   `io.github.loghub-open` (Central) e a org `loghub-open` (npm) estão criados. O Maven Central
>   precisa da chave GPG e dos secrets (`CENTRAL_USERNAME`, `CENTRAL_TOKEN`, `GPG_PRIVATE_KEY`,
>   `GPG_PASSPHRASE`).
> - npm por trusted publishing (OIDC), sem `NPM_TOKEN`: o npm expira em 28/02/2027 os tokens que
>   pulam o 2FA e publicam direto. O trusted publisher só é configurado num pacote que já existe,
>   então a 0.1.0 saiu à mão, com 2FA —
>   [loghub-sdk-node#4](https://github.com/LogHub-Open/loghub-sdk-node/pull/4). O trusted
>   publisher só permite `npm stage publish`, como o npm recomenda: a tag prepara a versão e um
>   mantenedor aprova com 2FA no npmjs.com —
>   [loghub-sdk-node#5](https://github.com/LogHub-Open/loghub-sdk-node/pull/5).
> - Publicado em 15/12/2026: `io.github.loghub-open:loghub-logger:0.1.0` no Maven Central e
>   `@loghub-open/pino` 0.1.1 no npm.
> - O logger do Comandou fica em `comandou-api`. O PR usa o `@loghub-open/pino` 0.1.1. O teste de ponta a ponta (imagem `latest` local e o pacote
>   via `npm pack`) mostrou na UI os logs do boot e de um 404, com metadata.
> - Achado no contrato: o servidor gerava `pattern: "(?s).*\S.*"`, sintaxe de regex Java que não é
>   ECMA-262. Corrigido para `[\s\S]*\S[\s\S]*`, que vale nos dois dialetos —
>   [#16](https://github.com/LogHub-Open/loghub/pull/16).

## Fase 6 — Release 0.1.0 e documentação

- [x] `docs/self-hosting.md`: `docker run`, compose, Postgres, proxy reverso com HTTPS (exemplo Caddy), backup do `/data`, atualização (https://github.com/LogHub-Open/loghub/pull/21)
- [x] `docs/integracao.md`: contrato, `curl`, Java, Node e "outra linguagem" (POST em lote) (https://github.com/LogHub-Open/loghub/pull/21)
- [x] READMEs dos SDKs apontando para o `loghub` (https://github.com/LogHub-Open/loghub-sdk-java/pull/21, https://github.com/LogHub-Open/loghub-sdk-node/pull/6)
- [x] `.github/profile/README.md`: nova tabela de repos, diagrama "qualquer app via HTTP" e link "Hospede você mesmo" (https://github.com/LogHub-Open/.github/pull/1)
- [x] `CHANGELOG.md`, tags semver e GitHub Release com a imagem e os pacotes 0.1.0 (https://github.com/LogHub-Open/loghub/pull/22, https://github.com/LogHub-Open/loghub/releases/tag/v0.1.0)

**Decisão (16/12/2026):** o login do admin passa a ser `username` (corpo de `POST /api/auth/login`,
respostas de `/api/auth/login` e `/api/auth/me`, coluna `users.username` via migração V3, variável
`LOGHUB_ADMIN_USERNAME`). O campo se chamava `email`, mas o valor é `admin` e nada usa e-mail; renomear
antes da 0.1.0 não quebra ninguém, depois seria mudança incompatível. Sem fallback para `LOGHUB_ADMIN_EMAIL`.

**Decisão (16/12/2026):** a release 0.1.0 do `loghub` não republica os SDKs. As notas citam o que já
está publicado: `io.github.loghub-open:loghub-logger` 0.1.0 (Maven Central) e `@loghub-open/pino`
0.1.1 (npm). A imagem ganha tags semver por tag `v*` (`0.1.0`, `0.1`); `latest` continua
acompanhando a `main`. O `CHANGELOG.md` fica no `loghub`, e cada SDK versiona pelas próprias tags.
Achados ao testar os guias seguindo os passos: a restauração do backup usa um volume novo (nada é
apagado), e o guia avisa que o SDK Java precisa do `logback-classic` fora do Spring Boot.

**Pronto quando:** alguém que nunca viu o projeto sobe o LogHub e manda o primeiro log seguindo só o README.

## Fase 7 — OpenTelemetry (depois da 0.1.0)

- [ ] `POST /v1/logs` (OTLP/HTTP JSON) convertendo para o modelo interno
- [ ] OTLP protobuf
- [ ] Doc: usar `pino-opentelemetry-transport` e o appender Logback do OTel apontando para o LogHub

**Pronto quando:** uma aplicação com OpenTelemetry padrão envia logs sem nenhum pacote do LogHub.

---

## Ações que só você pode fazer

- Criar a organização `loghub-open` no npm (Fase 5)
- Verificar o namespace `io.github.loghub-open` no Maven Central e gerar a chave GPG (Fase 5)
- Aprovar a criação do `loghub` e o arquivamento de `loghub-api` e `loghub-ui` (Fase 1)

## Dependências

```
0 → 1 → 2 → 3 → 4 → 6 → 7
                 └→ 5 ┘
```

As fases 3 e 4 mudam o contrato (chave por aplicação, lote), então a Fase 5 começa depois da 4.
A integração do Comandou é o teste de aceite da Fase 5.
