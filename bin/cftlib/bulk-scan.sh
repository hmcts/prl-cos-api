#!/usr/bin/env bash
set -euo pipefail

bulk_root="$(cd "$(dirname "$0")/../.." && pwd)"
bulk_env_file="$bulk_root/build/cftlib/bulk-scan.env"
bulk_compose_file="$bulk_root/docker/bulk-scan/compose.yaml"
bulk_action="${1:-}"

case "$bulk_action" in
  start)
    if [[ ! -s "$bulk_env_file" ]]; then
      mkdir -p "$(dirname "$bulk_env_file")"
      umask 077
      bulk_temp_file="$(mktemp "${bulk_env_file}.XXXXXX")"
      trap 'rm -f "$bulk_temp_file"' EXIT
      while read -r bulk_variable bulk_secret_name; do
        printf '%s=' "$bulk_variable" >> "$bulk_temp_file"
        az keyvault secret show --vault-name bulk-scan-aat --name "$bulk_secret_name" \
          --query value -o tsv >> "$bulk_temp_file"
      done <<'SECRETS'
IDAM_CLIENT_SECRET idam-client-secret
IDAM_USERS_PRIVATELAW_USERNAME idam-users-privatelaw-username
IDAM_USERS_PRIVATELAW_PASSWORD idam-users-privatelaw-password
SECRETS
      mv "$bulk_temp_file" "$bulk_env_file"
      trap - EXIT
    fi

    docker compose --project-name prl-bulk-scan-local --env-file "$bulk_env_file" \
      -f "$bulk_compose_file" up -d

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
    if [[ ! -s "$bulk_env_file" ]]; then
      exit 0
    fi
    docker compose --project-name prl-bulk-scan-local --env-file "$bulk_env_file" \
      -f "$bulk_compose_file" "$bulk_action"
    ;;
  *)
    echo 'Usage: ./bin/cftlib/bulk-scan.sh start|stop|logs' >&2
    exit 1
    ;;
esac
