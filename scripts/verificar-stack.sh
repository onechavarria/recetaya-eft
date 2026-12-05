#!/usr/bin/env bash
set -euo pipefail
for i in {1..60}; do
  ready=$(docker stack services recetaya-eft --format '{{.Replicas}}' | awk -F/ '$1 == $2 && $2 > 0 {n++} END {print n+0}')
  if [[ "$ready" == 4 ]] && curl --max-time 5 -fsS http://127.0.0.1:8081/api/usuarios >/dev/null && curl --max-time 5 -fsS http://127.0.0.1:8082/api/recetas >/dev/null; then
    docker stack services recetaya-eft
    docker stack ps recetaya-eft
    exit 0
  fi
  sleep 10
done
docker stack ps recetaya-eft --no-trunc
exit 1
