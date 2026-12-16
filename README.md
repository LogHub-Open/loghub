# LogHub

Servidor de logs open source e self-hosted. Suas aplicações enviam logs estruturados por HTTP
(`POST /api/logs`) e você filtra e inspeciona tudo numa interface web.

## Começar em 2 minutos

Requisito: Docker.

```bash
docker run -d --name loghub -p 8080:8080 -v loghub-data:/data ghcr.io/loghub-open/loghub:latest
docker logs loghub
```

No primeiro boot, o log mostra **uma única vez** a senha do admin e a chave da aplicação
`default`. Guarde as duas: o banco só tem o hash, e não há credencial padrão.

```
  LogHub admin criado. Login: admin  Senha: <senha gerada>
  Aplicação "default" criada. Chave de ingestão (X-API-KEY): <chave>
```

Mande o primeiro log:

```bash
curl -X POST http://localhost:8080/api/logs \
  -H 'Content-Type: application/json' -H 'X-API-KEY: <chave>' \
  -d '{"environment":"dev","level":"INFO","message":"olá, LogHub","timestamp":"2026-01-01T00:00:00Z"}'
```

Abra http://localhost:8080, entre com `admin` e a senha, e o log estará na lista.

## Próximos passos

- [Hospedar](docs/self-hosting.md): Compose, PostgreSQL, HTTPS com Caddy, backup e atualização.
- [Integrar](docs/integracao.md): o contrato do evento, lotes e os SDKs de
  [Java](https://github.com/LogHub-Open/loghub-sdk-java) e
  [Node](https://github.com/LogHub-Open/loghub-sdk-node). Para outras linguagens, basta um `POST` HTTP.
- [CHANGELOG](CHANGELOG.md) e [ROADMAP](docs/ROADMAP.md).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `server/` | API Spring Boot 3.5 (Java 17): ingestão e consulta de logs |
| `ui/` | Interface React 19 + Vite + Tailwind |
| `contract/` | `openapi.json`: a API gerada do código; o evento de log é `components.schemas.LogEvent` |
| `docs/` | Guias e roadmap |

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
