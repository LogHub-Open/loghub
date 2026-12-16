# Changelog

As versões seguem [SemVer](https://semver.org/lang/pt-BR/). Enquanto estiver em `0.x`, uma versão
menor (`0.2.0`) pode trazer mudança incompatível, sempre descrita aqui.

## [0.1.0] - não lançada

Primeira versão pública.

- Imagem única `ghcr.io/loghub-open/loghub` (amd64 e arm64): API, interface web e banco.
- SQLite no volume `/data` por padrão; PostgreSQL com `DATABASE_URL`. Migrações automáticas no boot.
- Primeiro boot gera a senha do admin e a chave da aplicação `default`, mostradas uma única vez no log.
- Uma chave de ingestão (`X-API-KEY`) por aplicação, criada e revogada na tela **Aplicações**.
- Login do admin por sessão, com limite de 10 falhas em 15 minutos por IP.
- `POST /api/logs` aceita um evento ou um lote de até 1.000 eventos (1 MB).
- Busca por aplicação, ambiente, nível e período na interface.
- Retenção configurável (`LOGHUB_RETENTION_DAYS`, padrão 14 dias).
- Documentação da API em `/docs` e contrato em `contract/openapi.json`.
- SDKs: [`loghub-sdk-java`](https://github.com/LogHub-Open/loghub-sdk-java) 0.1.0 (Maven Central,
  `io.github.loghub-open:loghub-logger`) e [`@loghub-open/pino`](https://www.npmjs.com/package/@loghub-open/pino) 0.1.1 (npm).

[0.1.0]: https://github.com/LogHub-Open/loghub/releases/tag/v0.1.0
