#!/usr/bin/env bash
# Teste de carga simples da ingestão: RATE eventos/s, em lotes de BATCH, por DURATION segundos.
# uso: scripts/load-test.sh <url> <X-API-KEY> [RATE=1000] [DURATION=60] [BATCH=100]
# ex.: scripts/load-test.sh http://localhost:8080 lh_... 1000 60
set -euo pipefail
export LC_ALL=C
URL=${1:?url}; KEY=${2:?X-API-KEY}; RATE=${3:-1000}; DURATION=${4:-60}; BATCH=${5:-100}
REQS=$(( (RATE + BATCH - 1) / BATCH ))
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

TS=$(date -u +%FT%TZ)
{ printf '['
  for i in $(seq "$BATCH"); do
    [ "$i" -gt 1 ] && printf ','
    printf '{"environment":"load","level":"INFO","message":"load test %d","timestamp":"%s"}' "$i" "$TS"
  done
  printf ']'; } > "$TMP/batch.json"

post() {
  seq "$REQS" | xargs -P "$REQS" -I{} curl -s -o /dev/null -w '%{http_code} %{time_total}\n' \
    -H "X-API-KEY: $KEY" -H 'Content-Type: application/json' \
    --data-binary @"$TMP/batch.json" "$URL/api/logs" >> "$TMP/results"
}

echo "Alvo: $RATE eventos/s ($REQS requests/s de $BATCH eventos) por ${DURATION}s"
start=$(date +%s.%N)
# ponytail: um disparo por segundo em background; sem controle fino de ritmo.
for _ in $(seq "$DURATION"); do post & sleep 1; done
wait
elapsed=$(echo "$(date +%s.%N) - $start" | bc)

sort -k2 -n "$TMP/results" | awk -v batch="$BATCH" -v elapsed="$elapsed" '
  { n++; t[n] = $2; if ($1 == 200) ok++; else err[$1]++ }
  END {
    printf "Requests: %d (200: %d)", n, ok; for (c in err) printf ", %s: %d", c, err[c]; print ""
    printf "Eventos aceitos: %d em %.1fs = %.0f eventos/s\n", ok * batch, elapsed, ok * batch / elapsed
    printf "Latência por request: p50 %.3fs, p95 %.3fs, máx %.3fs\n", t[int(n*0.5)+1], t[int(n*0.95)], t[n]
  }'
