#!/usr/bin/env bash
set -euo pipefail

orchestrator_dir="$PWD"

mkdir -p "$orchestrator_dir"/build/definitionsToBeImported

cd "$orchestrator_dir/../prl-ccd-definitions"
yarn generate-excel-local

cp definitions/private-law/xlsx/ccd-config-PRL-local.xlsx "$orchestrator_dir/build/definitionsToBeImported/"
if [[ "${PRL_BULK_SCAN_ENABLED:-false}" == true ]]; then
  CCD_DEF_BULK_SCAN_ORCHESTRATOR_URL=http://localhost:8582 yarn generate-exception-record-local
  cp build/exception-record/ccd-config-PRL-exception-record-local.xlsx "$orchestrator_dir/build/definitionsToBeImported/"
fi
