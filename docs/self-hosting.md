# Hospedar o LogHub

O LogHub é uma imagem só, `ghcr.io/loghub-open/loghub`: API, interface web e banco. Por padrão o
banco é SQLite, num arquivo no volume `/data`. PostgreSQL é opcional.

Requisito: Docker (com o plugin `compose` para as seções de Compose).

## Subir com `docker run`

```bash
docker run -d --name loghub -p 8080:8080 -v loghub-data:/data --restart unless-stopped \
  ghcr.io/loghub-open/loghub:latest
docker logs loghub
```

No primeiro boot, o log mostra **uma única vez**:

```
  LogHub admin criado. Login: admin  Senha: <senha gerada>
  Aplicação "default" criada. Chave de ingestão (X-API-KEY): <chave>
```

Guarde as duas: o banco só tem o hash, e elas não aparecem de novo. Abra http://localhost:8080 e
entre com `admin` e a senha. Para mandar o primeiro log, veja o [guia de integração](integracao.md).

Prefere escolher a senha? Defina `LOGHUB_ADMIN_PASSWORD`. Ela vale a cada boot, então também serve
para trocar a senha depois.

## Subir com Compose

Baixe o [`docker-compose.yml`](../docker-compose.yml) para uma pasta e rode:

```bash
docker compose up -d
docker compose logs loghub
```

### Com PostgreSQL

Baixe também o [`docker-compose.postgres.yml`](../docker-compose.postgres.yml) e troque a senha do
banco num arquivo `.env`, na mesma pasta:

```bash
echo "POSTGRES_PASSWORD=$(openssl rand -hex 16)" > .env
docker compose -f docker-compose.yml -f docker-compose.postgres.yml up -d
```

Para apontar para um PostgreSQL que você já tem, basta a variável `DATABASE_URL`:

```bash
docker run -d --name loghub -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://db.exemplo:5432/loghub \
  -e DATABASE_USERNAME=loghub -e DATABASE_PASSWORD=<senha> \
  ghcr.io/loghub-open/loghub:latest
```

As tabelas são criadas e migradas sozinhas no boot. O banco precisa existir, mas pode estar vazio.

## Variáveis

| Variável | Padrão | |
|---|---|---|
| `LOGHUB_ADMIN_USERNAME` | `admin` | Login do admin |
| `LOGHUB_ADMIN_PASSWORD` | vazia | Vazia: a senha é gerada no primeiro boot. Definida: vale a cada boot |
| `LOGHUB_RETENTION_DAYS` | `14` | Logs mais antigos que isso são apagados todo dia, às 3h (UTC). `0` desliga |
| `DATABASE_URL` | vazia (SQLite) | URL JDBC do PostgreSQL |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | vazias | Credenciais do PostgreSQL |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=75` | Opções da JVM |

## HTTPS com proxy reverso (Caddy)

O LogHub fala HTTP na porta 8080. Na internet, coloque um proxy com HTTPS na frente: o login e as
chaves não podem trafegar em texto puro. O [Caddy](https://caddyserver.com) obtém e renova o
certificado sozinho. Crie um `Caddyfile`, trocando `logs.exemplo.com` pelo seu domínio (o DNS dele
precisa apontar para o servidor, e as portas 80 e 443 precisam estar abertas):

```
logs.exemplo.com {
	reverse_proxy loghub:8080
}
```

E um `docker-compose.caddy.yml`, na mesma pasta do `docker-compose.yml`:

```yaml
services:
  loghub:
    ports: !reset []          # só o Caddy fica exposto
    environment:
      # Usa o IP do cliente e o https informados pelo Caddy (limite de tentativas de login, cookie Secure).
      SERVER_FORWARD_HEADERS_STRATEGY: native
  caddy:
    image: caddy:2
    ports: ["80:80", "443:443"]
    volumes:
      - ./Caddyfile:/etc/caddy/Caddyfile:ro
      - caddy-data:/data
    restart: unless-stopped

volumes:
  caddy-data:
```

```bash
docker compose -f docker-compose.yml -f docker-compose.caddy.yml up -d
```

Os SDKs passam a usar `https://logs.exemplo.com`.

## Backup

**SQLite.** O banco é o arquivo `/data/loghub.db`. Pare o container para copiar um arquivo
consistente (leva segundos; os SDKs seguram os logs na fila e reenviam):

```bash
docker stop loghub
docker run --rm -v loghub-data:/data -v "$PWD":/backup alpine \
  tar czf /backup/loghub-$(date +%F).tar.gz -C /data .
docker start loghub
```

Com Compose, use `docker compose stop loghub` e `docker compose start loghub`. O volume se chama
`<pasta>_loghub-data`, e `docker volume ls` mostra o nome.

Para restaurar, extraia o backup num volume novo e suba o LogHub com ele. O volume antigo fica
intacto até você apagá-lo:

```bash
docker run --rm -v loghub-data-restaurado:/data -v "$PWD":/backup alpine \
  tar xzf /backup/loghub-AAAA-MM-DD.tar.gz -C /data
docker rm -f loghub
docker run -d --name loghub -p 8080:8080 -v loghub-data-restaurado:/data --restart unless-stopped \
  ghcr.io/loghub-open/loghub:latest
```

**PostgreSQL.** Use `pg_dump`:

```bash
docker compose -f docker-compose.yml -f docker-compose.postgres.yml exec postgres \
  pg_dump -U loghub loghub > loghub-$(date +%F).sql
```

## Atualizar

Faça um backup antes. Depois, baixe a imagem nova e recrie o container. As migrações do banco rodam
sozinhas no boot.

```bash
docker compose pull && docker compose up -d
```

Com `docker run`: `docker pull ghcr.io/loghub-open/loghub:latest`, `docker rm -f loghub` e o mesmo
`docker run` de antes. Os dados ficam no volume.

`latest` acompanha a `main`. Para controlar quando atualiza, fixe uma versão, por exemplo
`ghcr.io/loghub-open/loghub:0.1.0`. As versões e o que mudou em cada uma estão no
[CHANGELOG](../CHANGELOG.md).
