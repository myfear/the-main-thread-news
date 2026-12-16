#!/usr/bin/env bash
# A re-run uses the original event SHA. Never pay for a stale draft or deploy an old checkout.
set -euo pipefail
remote=$(git -c credential.helper= -c 'credential.helper=!gh auth git-credential' ls-remote --exit-code origin refs/heads/main)
if [[ "${remote%%[[:space:]]*}" != "$(git rev-parse HEAD)" ]]; then
  echo '::error::main has advanced. Dispatch a fresh run, or select Rebuild for a saved edition.'
  exit 1
fi
