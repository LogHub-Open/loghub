# Mandar logs para o LogHub

Qualquer aplicação manda logs com um `POST /api/logs` em JSON, autenticado pela chave da aplicação
no cabeçalho `X-API-KEY`. Para Java e Node há SDKs prontos. Para outras linguagens, basta um cliente
HTTP.

## A chave da aplicação

Cada aplicação tem sua chave, e a chave identifica a aplicação. A da aplicação `default` aparece uma
única vez no log do primeiro boot (`docker logs loghub`). Para criar outras, use a tela
**Aplicações** da interface: a chave nova também é mostrada uma única vez. Uma chave revogada passa a
receber `401`.

## O evento

| Campo | Obrigatório | |
|---|---|---|
| `environment` | sim | Ex.: `production`, `staging` |
| `level` | sim | `TRACE`, `DEBUG`, `INFO`, `WARN` ou `ERROR` |
| `message` | sim | Até 10.000 caracteres |
| `timestamp` | sim | ISO 8601 com fuso, ex.: `2026-12-16T10:30:00Z` |
| `traceId` | não | Para juntar os logs de uma mesma requisição |
| `metadata` | não | Objeto com até 50 chaves |
| `application` | não | A chave já identifica a aplicação. Se vier, precisa ser o nome dela |
| `sdk` | não | `{"language": "...", "version": "..."}` de quem enviou |

O esquema completo é `components.schemas.LogEvent` em
[`contract/openapi.json`](../contract/openapi.json). Com o LogHub no ar, a documentação interativa
fica em `/docs` (Swagger UI).

## `curl`

```bash
curl -X POST http://localhost:8080/api/logs \
  -H 'Content-Type: application/json' -H "X-API-KEY: $LOGHUB_API_KEY" \
  -d '{"environment":"production","level":"INFO","message":"pedido criado",
       "timestamp":"2026-12-16T10:30:00Z","metadata":{"pedido":42}}'
```

Um evento só responde `201` com o evento gravado. Se o evento for inválido, responde `400` com o
motivo.

## Em lote (qualquer linguagem)

Mande um array com até **1.000 eventos**, e no máximo **1 MB** por request:

```bash
curl -X POST http://localhost:8080/api/logs \
  -H 'Content-Type: application/json' -H "X-API-KEY: $LOGHUB_API_KEY" \
  -d '[{"environment":"production","level":"INFO","message":"um","timestamp":"2026-12-16T10:30:00Z"},
       {"environment":"production","level":"FATAL","message":"dois","timestamp":"2026-12-16T10:30:01Z"}]'
```

```json
{"accepted":1,"rejected":[{"index":1,"reason":"Invalid event: ..."}]}
```

Um lote responde `200`, mesmo que algum evento seja recusado: os válidos são gravados e os inválidos
voltam em `rejected`, com o índice e o motivo. Não reenvie os recusados, porque eles vão falhar de
novo.

Para escrever um cliente em outra linguagem, siga o que os SDKs fazem:

- acumule os eventos numa fila em memória e envie em lote a cada N eventos ou a cada segundo, numa
  thread ou tarefa separada;
- nunca bloqueie a aplicação nem lance erro para ela: se o LogHub estiver fora do ar, descarte ou
  tente de novo mais tarde;
- reenvie só em `5xx` ou em falha de rede. `400`, `401` e `413` não melhoram com outra tentativa.

| Código | Quando |
|---|---|
| `201` | Evento único gravado |
| `200` | Lote processado (veja `accepted` e `rejected`) |
| `400` | JSON malformado, evento único inválido ou lote vazio ou com mais de 1.000 eventos |
| `401` | `X-API-KEY` ausente, inválida ou revogada |
| `413` | Corpo acima de 1 MB |

## Java (Logback)

[`loghub-sdk-java`](https://github.com/LogHub-Open/loghub-sdk-java) é um appender do Logback: os
`log.info(...)` que você já escreve passam a chegar no LogHub.

```xml
<dependency>
    <groupId>io.github.loghub-open</groupId>
    <artifactId>loghub-logger</artifactId>
    <version>0.1.0</version>
</dependency>
```

O SDK usa o Logback da sua aplicação. Spring Boot já traz o Logback; fora dele, adicione também
`ch.qos.logback:logback-classic`.

No `logback.xml`:

```xml
<appender name="LOGHUB" class="io.loghub.logger.appender.HttpLogAppender">
    <endpoint>http://localhost:8080/api/logs</endpoint>
    <environment>production</environment>
    <apiKey>${LOGHUB_API_KEY:-}</apiKey>
</appender>

<root level="INFO">
    <appender-ref ref="LOGHUB"/>
</root>
```

As outras opções (fila, timeout, nível mínimo, mascaramento de dados sensíveis) estão no README do
SDK.

## Node.js (pino)

[`@loghub-open/pino`](https://www.npmjs.com/package/@loghub-open/pino) é um transport do
[pino](https://getpino.io).

```bash
npm install pino @loghub-open/pino
```

```js
import pino from 'pino'

const logger = pino({
  transport: {
    target: '@loghub-open/pino',
    options: { url: 'http://localhost:8080', apiKey: process.env.LOGHUB_API_KEY },
  },
})

logger.info({ pedido: 42 }, 'pedido criado')
```

As outras opções estão no [README do SDK](https://github.com/LogHub-Open/loghub-sdk-node).
