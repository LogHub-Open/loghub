<div align="center">

# ⚙️ LogHub API

**Backend RESTful para ingestão, armazenamento e consulta de logs**

[![Java](https://img.shields.io/badge/Java-17+-blue.svg?style=flat-square)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen.svg?style=flat-square)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8+-orange.svg?style=flat-square)](https://maven.apache.org/)
[![License](https://img.shields.io/badge/License-MIT-green.svg?style=flat-square)](LICENSE)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat-square)](https://github.com/LogHub-Open/.github/blob/main/CONTRIBUTING.md)

[Sobre](#-sobre) •
[Instalação](#-instalação) •
[Endpoints](#-endpoints) •
[Contribuindo](#-contribuindo) •
[Licença](#-licença)

</div>

---

## 📋 Sumário

- [Sobre](#-sobre)
- [Funcionalidades](#-funcionalidades)
- [Instalação](#-instalação)
- [Autenticação](#-autenticação)
- [Endpoints](#-endpoints)
- [Banco de Dados](#️-banco-de-dados)
- [Estrutura do Projeto](#-estrutura-do-projeto)
- [Configuração](#-configuração)
- [Testes](#-testes)
- [Build](#️-build)
- [Ecossistema LogHub](#-ecossistema-loghub)
- [Contribuindo](#-contribuindo)
- [Licença](#-licença)

## ✨ Sobre

O **LogHub API** é o backend central de logs do ecossistema LogHub: recebe, persiste e disponibiliza para consulta logs dos níveis `ERROR`, `WARN`, `INFO`, `DEBUG` e `TRACE` enviados por aplicações internas via HTTP, tipicamente através do [loghub-sdk](https://github.com/LogHub-Open/loghub-sdk).

## 🌟 Funcionalidades

- ✅ Ingestão de logs via HTTP (JSON)
- ✅ Persistência em banco relacional (H2 em dev/test; SQLite ou PostgreSQL em produção, schema por Flyway)
- ✅ Consulta de logs com filtros e paginação
- ✅ Chave de ingestão por aplicação (`X-API-KEY`) e login do admin por sessão

## 📦 Instalação

### Pré-requisitos

- Java 17+
- Maven 3.8+

### Desenvolvimento (profile `dev`, banco H2)

```bash
git clone https://github.com/LogHub-Open/loghub-api.git
cd loghub-api
./mvnw spring-boot:run
```

A API estará disponível em `http://localhost:8080`.

### Produção (sem profile)

```bash
export LOGHUB_ADMIN_PASSWORD=sua-senha   # opcional: sem ela, o primeiro boot gera uma e a mostra no log
# SQLite em /data/loghub.db por padrão; para PostgreSQL:
export DATABASE_URL=jdbc:postgresql://localhost:5432/loghub DATABASE_USERNAME=loghub DATABASE_PASSWORD=sua-senha
java -jar target/loghub-api-0.0.1-SNAPSHOT.jar
```

## 🔐 Autenticação

| Rota | Credencial |
|------|-----------|
| `POST /api/logs` | `X-API-KEY`: chave da aplicação |
| `POST /api/auth/login` | nenhuma (corpo `{"username", "password"}`; 10 falhas em 15 min por IP dão `429`) |
| `GET/POST /api/applications`, `POST /api/applications/{id}/revoke` | sessão do admin (o `POST` devolve a chave uma única vez; nome repetido dá `409`) |
| demais `/api/**` | sessão do admin (cookie `JSESSIONID`, `HttpOnly`, `SameSite=Lax`) |
| `/health`, UI | nenhuma |

No primeiro boot sem credenciais, o servidor cria o admin (senha aleatória, se
`LOGHUB_ADMIN_PASSWORD` não estiver definida) e a aplicação `default` com uma chave aleatória.
As duas aparecem **uma única vez** no log; o banco guarda só o hash (BCrypt para a senha,
SHA-256 para a chave). Valores fixos só nos perfis `dev` e `test` (`admin`/`admin` e a chave em
`application-{dev,test}.properties`).

| Código | Descrição |
|--------|-----------|
| `401` | Chave ausente, inválida ou revogada; ou sem sessão |

## 📡 Endpoints

### Health Check

```http
GET /health
```

**Resposta:**
```json
{
  "status": "UP",
  "application": "loghub-api"
}
```

---

### Ingestão de Logs

```http
POST /api/logs
Content-Type: application/json
X-API-KEY: sua-api-key
```

**Request Body**
```json
{
  "application": "minha-aplicacao",
  "environment": "production",
  "level": "ERROR",
  "message": "Erro ao processar requisição",
  "timestamp": "2024-01-15T10:30:00Z",
  "traceId": "abc-123-def",
  "metadata": {
    "userId": "user-456",
    "action": "login"
  },
  "sdk": {
    "language": "java",
    "version": "1.0.0"
  }
}
```

**Campos obrigatórios:** `environment`, `level` (`TRACE`/`DEBUG`/`INFO`/`WARN`/`ERROR`), `message`, `timestamp` (ISO-8601 UTC)
**Campos opcionais:** `application` (a chave já identifica a aplicação; se vier, precisa ser igual), `traceId`, `metadata`, `sdk`

**Respostas**

| Código | Descrição |
|--------|-----------|
| `201` | Log criado com sucesso |
| `400` | Payload inválido, ou `application` diferente da aplicação da chave |
| `401` | Chave ausente, inválida ou revogada |

---

### Consulta de Logs

```http
GET /api/logs
Cookie: JSESSIONID=...   # sessão do login
```

**Query Parameters** (todos opcionais)

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `application` | string | Filtrar por aplicação |
| `environment` | string | Filtrar por ambiente |
| `level` | string | Filtrar por nível |
| `from` | ISO-8601 | Data/hora inicial |
| `to` | ISO-8601 | Data/hora final |
| `page` | int | Número da página (padrão: 0) |
| `size` | int | Tamanho da página (padrão: 20) |

**Exemplo**
```http
GET /api/logs?application=minha-app&level=ERROR&page=0&size=10
```

**Resposta**
```json
{
  "content": [
    {
      "id": 1,
      "application": "minha-aplicacao",
      "environment": "production",
      "level": "ERROR",
      "message": "Erro ao processar requisição",
      "timestamp": "2024-01-15T10:30:00Z",
      "traceId": "abc-123-def",
      "metadata": { "userId": "user-456" },
      "sdk": { "language": "java", "version": "1.0.0" }
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

## 🗄️ Banco de Dados

| Profile | Banco | Descrição |
|---------|-------|-----------|
| `dev` | H2 (memória) | Console disponível em `/h2-console` |
| `test` | H2 (memória) | Para testes automatizados |
| sem profile | SQLite (`/data/loghub.db`) ou PostgreSQL (`DATABASE_URL`) | Produção; migrações em `db/migration/{vendor}` |

**Modelo de dados:**
```sql
CREATE TABLE log_events (
    id BIGSERIAL PRIMARY KEY,
    application VARCHAR(255) NOT NULL,
    environment VARCHAR(255) NOT NULL,
    level VARCHAR(50) NOT NULL,
    message TEXT NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    trace_id VARCHAR(255),
    metadata TEXT,
    sdk_language VARCHAR(100),
    sdk_version VARCHAR(50)
);

CREATE INDEX idx_application ON log_events(application);
CREATE INDEX idx_environment ON log_events(environment);
CREATE INDEX idx_level ON log_events(level);
CREATE INDEX idx_timestamp ON log_events(timestamp);
```

## 📁 Estrutura do Projeto

```
src/main/java/io/loghub/loghub_api/
├── controller/
│   ├── LogController.java          # Endpoints de logs
│   └── HealthController.java       # Health check
├── service/
│   └── LogEventService.java        # Lógica de negócio
├── repository/
│   └── LogEventRepository.java     # Acesso a dados
├── entity/
│   └── LogEventEntity.java         # Entidade JPA
├── dto/
│   ├── LogEvent.java                # DTO de entrada
│   ├── LogEventResponse.java        # DTO de saída
│   ├── LogLevel.java                # Enum de níveis
│   ├── SdkInfo.java                 # Info do SDK
│   └── PageResponse.java            # Resposta paginada
├── mapper/
│   └── LogEventMapper.java          # Conversão DTO ↔ Entity
├── filter/
│   └── AuthFilter.java              # Chave de ingestão e sessão
├── config/
│   └── GlobalExceptionHandler.java  # Tratamento de erros
└── LoghubApiApplication.java        # Classe principal
```

## 🔧 Configuração

**`application.properties`**
```properties
loghub.admin.username=${LOGHUB_ADMIN_USERNAME:admin}
loghub.admin.password=${LOGHUB_ADMIN_PASSWORD:}
spring.datasource.url=${DATABASE_URL:jdbc:sqlite:/data/loghub.db?journal_mode=WAL&busy_timeout=5000}
```

**Variáveis de ambiente (produção)**

| Variável | Descrição | Obrigatória |
|----------|-----------|-------------|
| `LOGHUB_ADMIN_USERNAME` | Login do admin (padrão `admin`) | |
| `LOGHUB_ADMIN_PASSWORD` | Senha do admin, aplicada a cada boot (sem ela, gerada no primeiro boot) | |
| `DATABASE_URL` | URL JDBC do PostgreSQL (sem ela, SQLite) | |
| `DATABASE_USERNAME` | Usuário do banco | |
| `DATABASE_PASSWORD` | Senha do banco | |

## 🧪 Testes

```bash
./mvnw test                    # Executar todos os testes
./mvnw test jacoco:report      # Executar com cobertura
```

## 🏗️ Build

```bash
./mvnw clean package -DskipTests
java -jar target/loghub-api-0.0.1-SNAPSHOT.jar
```

## 🐳 Docker

A imagem (UI + API) é gerada pelo `Dockerfile` na raiz do monorepo.

## 🌐 Ecossistema LogHub

O LogHub API faz parte de um ecossistema completo para gerenciamento de logs:

| Projeto | Descrição | Link |
|---------|-----------|------|
| **LogHub API** | Backend RESTful para coleta, armazenamento e consulta de logs | Este repositório |
| **LogHub SDK** | SDK para integração das aplicações com o LogHub | [loghub-sdk](https://github.com/LogHub-Open/loghub-sdk) |
| **LogHub UI** | Interface web para visualização e diagnóstico de logs | [loghub-ui](https://github.com/LogHub-Open/loghub-ui) |

```mermaid
flowchart LR
    subgraph Apps["🖥️ Suas Aplicações"]
        A1[App 1 + SDK]
        A2[App 2 + SDK]
        A3[App N + SDK]
    end

    subgraph Backend["⚙️ LogHub API"]
        API[REST API]
        DB[(Database)]
        API --> DB
    end

    subgraph Frontend["🌐 LogHub UI"]
        UI[Interface Web]
    end

    A1 -->|logs| API
    A2 -->|logs| API
    A3 -->|logs| API
    UI -->|consulta| API
```

**Como funciona:** suas aplicações usam o **SDK** para enviar logs estruturados via HTTP para a **API**, que os armazena e indexa; você visualiza e analisa os dados através da **UI**.

## 🤝 Contribuindo

Este projeto segue as diretrizes gerais da organização:

- 📖 [Guia de Contribuição](https://github.com/LogHub-Open/.github/blob/main/CONTRIBUTING.md) — como abrir fork, branch e Pull Request, e como reportar bugs ou sugerir melhorias
- 🤝 [Código de Conduta](https://github.com/LogHub-Open/.github/blob/main/CODE_OF_CONDUCT.md)
- 🔒 [Política de Segurança](https://github.com/LogHub-Open/.github/blob/main/SECURITY.md) — para reportar vulnerabilidades

Padrão rápido de commit ([Conventional Commits](https://www.conventionalcommits.org/pt-br/)):

```bash
git commit -m "feat(logs): add filter by traceId on GET /api/logs"
git commit -m "fix(auth): return 401 when API key header is empty"
```

Além dos tipos padrão (`feat`, `fix`, `docs`, `chore`), este projeto também usa `style`, `refactor`, `test`, `perf`, `ci` e `revert` para descrever mudanças com mais precisão.

> 💡 Mensagens de commit em **inglês** são preferidas para manter consistência com o ecossistema de ferramentas.

## 📝 Licença

Este projeto está licenciado sob a [MIT License](LICENSE).

---

<div align="center">

⭐ Se este projeto te ajudou, considere dar uma estrela!

</div>
