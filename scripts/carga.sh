#!/usr/bin/env bash
set -euo pipefail
# Ejecutar desde el manager o localmente mediante túnel SSH.
url=${1:-http://127.0.0.1:8082/api/recetas}
n=${2:-100}
p=${3:-10}
[[ "$n" =~ ^[1-9][0-9]{0,3}$ && "$p" =~ ^[1-9][0-9]?$ ]] || exit 2
export url
tmp=$(mktemp)
trap 'rm -f "$tmp"' EXIT
seq "$n" | xargs -P "$p" -I{} sh -c 'curl -s -o /dev/null --max-time 15 -w "%{http_code} %{time_total}\n" "$url" || true' > "$tmp"
awk '{n++; sum+=$2; if($1==200) ok++; if($2>max) max=$2} END {if(n) printf "Peticiones: %d | HTTP 200: %d | Promedio: %.3fs | Maximo: %.3fs\n", n,ok,sum/n,max; exit !(n && ok==n)}' "$tmp"
