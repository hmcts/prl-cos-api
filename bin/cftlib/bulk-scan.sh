#!/usr/bin/env bash
set -euo pipefail

bulk_root="$(cd "$(dirname "$0")/../.." && pwd)"
bulk_credentials_file="$bulk_root/build/cftlib/bulk-scan.json"
bulk_compose_runner="$bulk_root/bin/cftlib/bulk-scan-credentials.mjs"
bulk_action="${1:-}"

case "$bulk_action" in
  start)
    if [[ ! -s "$bulk_credentials_file" ]]; then
      mkdir -p "$(dirname "$bulk_credentials_file")"
      umask 077
      bulk_temp_file="$(mktemp "${bulk_credentials_file}.XXXXXX")"
      trap 'rm -f "$bulk_temp_file"' EXIT
      printf '{\n' >> "$bulk_temp_file"
      bulk_separator=''
      while read -r bulk_variable bulk_secret_name; do
        printf '%s"%s": ' "$bulk_separator" "$bulk_variable" >> "$bulk_temp_file"
        az keyvault secret show --vault-name bulk-scan-aat --name "$bulk_secret_name" \
          --query value -o json >> "$bulk_temp_file"
        bulk_separator=','
      done <<'SECRETS'
IDAM_CLIENT_SECRET idam-client-secret
IDAM_USERS_PRIVATELAW_USERNAME idam-users-privatelaw-username
IDAM_USERS_PRIVATELAW_PASSWORD idam-users-privatelaw-password
SECRETS
      printf '}\n' >> "$bulk_temp_file"
      mv "$bulk_temp_file" "$bulk_credentials_file"
      trap - EXIT
    fi

    node "$bulk_compose_runner" up -d

    bulk_deadline=$((SECONDS + 120))
    until curl --fail --silent --max-time 10 http://localhost:8582/health/readiness > /dev/null; do
      if (( SECONDS >= bulk_deadline )); then
        echo 'Bulk-scan-orchestrator did not become ready. Run ./bin/cftlib/bulk-scan.sh logs.' >&2
        exit 1
      fi
      sleep 2
    done
    echo 'Bulk-scan-orchestrator is ready at http://localhost:8582.'
    ;;
  stop|logs)
    node "$bulk_compose_runner" "$bulk_action"
    ;;
  *)
    echo 'Usage: ./bin/cftlib/bulk-scan.sh start|stop|logs' >&2
    exit 1
    ;;
esac
