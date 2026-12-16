# LogHub

Servidor de logs open source e self-hosted. Suas aplicações enviam logs estruturados por HTTP
(`POST /api/logs`) e você filtra e inspeciona tudo numa interface web.

> O guia de self-hosting chega na **Fase 6**. O plano está em [`docs/ROADMAP.md`](docs/ROADMAP.md).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `server/` | API Spring Boot 3.5 (Java 17): ingestão e consulta de logs |
| `ui/` | Interface React 19 + Vite + Tailwind |
| `contract/` | `openapi.json`: a API gerada do código; o evento de log é `components.schemas.LogEvent` |
| `docs/` | Roadmap e documentação |

Os SDKs ficam em repositórios separados por linguagem (ex.: [`loghub-sdk`](https://github.com/LogHub-Open/loghub-sdk) para Java).

## Rodar com Docker

```bash
docker run -p 8080:8080 -v loghub-data:/data ghcr.io/loghub-open/loghub    # http://localhost:8080
```

Ou com Compose: `docker compose up -d` (SQLite), ou
`docker compose -f docker-compose.yml -f docker-compose.postgres.yml up -d` (PostgreSQL). A imagem
`latest` é publicada a cada push na `main`; para gerar localmente, `docker build -t loghub .`.

No primeiro boot, o log do container mostra **uma única vez** o login do admin e a chave de
ingestão da aplicação `default` (`docker logs <container>`). Guarde as duas: o banco só tem o hash.
Não há credencial padrão.

Os dados ficam em SQLite no volume `/data`. Variáveis:

| Variável | Padrão |
|---|---|
| `LOGHUB_ADMIN_USERNAME` | `admin` |
| `LOGHUB_ADMIN_PASSWORD` | vazio: senha gerada no primeiro boot; definida, vale a cada boot |
| `DATABASE_URL` | vazio (SQLite); para PostgreSQL, ex.: `jdbc:postgresql://host:5432/loghub` |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | vazios |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=75` |

## Rodar em desenvolvimento

Requisitos: Java 17+, Maven 3.8+, Node.js 20.19+ ou 22.12+.

```bash
cd server
mvn spring-boot:run          # http://localhost:8080, H2 em memória; login admin/admin
```

```bash
cd ui
npm install
npm run dev                  # http://localhost:5173, /api vai por proxy para :8080
```

Enviar um log de teste, com a chave da aplicação `default` que aparece no log ao subir o
servidor (em dev, ela é fixa em `application-dev.properties`):

```bash
curl -X POST http://localhost:8080/api/logs \
  -H 'Content-Type: application/json' -H 'X-API-KEY: <chave>' \
  -d '{"environment":"dev","level":"INFO","message":"olá","timestamp":"2026-01-01T00:00:00Z"}'
```

## Licença

[MIT](LICENSE)
