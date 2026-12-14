# LogHub

Servidor de logs open source e self-hosted. Suas aplicações enviam logs estruturados por HTTP
(`POST /api/logs`) e você filtra e inspeciona tudo numa interface web.

> A imagem Docker única chega na **Fase 2** e o guia de self-hosting na **Fase 6**. Até lá, rode
> em modo de desenvolvimento como abaixo. O plano está em [`docs/ROADMAP.md`](docs/ROADMAP.md).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `server/` | API Spring Boot 3.5 (Java 17): ingestão e consulta de logs |
| `ui/` | Interface React 19 + Vite + Tailwind |
| `contract/` | `log-event.schema.json`: o contrato do evento de log (JSON Schema 2020-12) |
| `docs/` | Roadmap e documentação |

Os SDKs ficam em repositórios separados por linguagem (ex.: [`loghub-sdk`](https://github.com/LogHub-Open/loghub-sdk) para Java).

## Rodar em desenvolvimento

Requisitos: Java 17+, Maven 3.8+, Node.js 20.19+ ou 22.12+.

```bash
cd server
mvn spring-boot:run          # http://localhost:8080, H2 em memória, chave loghub-dev-key-2024
```

```bash
cd ui
cp .env.example .env         # aponte VITE_LOGHUB_API_KEY para loghub-dev-key-2024
npm install
npm run dev                  # http://localhost:5173
```

Enviar um log de teste:

```bash
curl -X POST http://localhost:8080/api/logs \
  -H 'Content-Type: application/json' -H 'X-API-KEY: loghub-dev-key-2024' \
  -d '{"application":"demo","environment":"dev","level":"INFO","message":"olá","timestamp":"2026-01-01T00:00:00Z"}'
```

## Licença

[MIT](LICENSE)
