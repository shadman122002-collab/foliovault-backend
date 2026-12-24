#!/usr/bin/env bash
set -euo pipefail

repo_root="$(git rev-parse --show-toplevel)"
image_tag="foliovault-backend-ci:${GITHUB_SHA:-local}"
container_name="foliovault-backend-ci-${GITHUB_RUN_ID:-local}-${GITHUB_RUN_ATTEMPT:-1}"
host_port="${FOLIOVAULT_SMOKE_PORT:-18080}"

cleanup() {
  docker rm -f "$container_name" >/dev/null 2>&1 || true
  docker image rm "$image_tag" >/dev/null 2>&1 || true
}
trap cleanup EXIT

cd "$repo_root"
docker build --pull -t "$image_tag" -f backend/Dockerfile backend

docker run -d \
  --name "$container_name" \
  -p "127.0.0.1:${host_port}:8000" \
  -e ENV=test \
  -e DATABASE_URL=sqlite:////tmp/foliovault-container-smoke.db \
  -e STORAGE_BACKEND=local \
  -e LOCAL_STORAGE_DIR=/tmp/foliovault-container-smoke-storage \
  -e OWNER_BOOTSTRAP_SECRET=CI-only-bootstrap-secret-2026 \
  -e MASTER_ENCRYPTION_KEY=ERERERERERERERERERERERERERERERERERERERERERE= \
  -e ACTIVATION_HMAC_PEPPER=ci-only-activation-pepper \
  -e TOKEN_SIGNING_SECRET=ci-only-token-signing-secret-at-least-32-characters \
  "$image_tag" >/dev/null

if ! FOLIOVAULT_SMOKE_URL="http://127.0.0.1:${host_port}/api/v1/health" python - <<'PY'
import json
import os
import time
import urllib.error
import urllib.request

url = os.environ["FOLIOVAULT_SMOKE_URL"]
deadline = time.monotonic() + 60
last_error = "container did not respond"

while time.monotonic() < deadline:
    try:
        with urllib.request.urlopen(url, timeout=3) as response:
            payload = json.loads(response.read().decode("utf-8"))
            if response.status == 200 and payload.get("status") == "ok":
                print("Production Docker image startup + Alembic + API health: PASS")
                print("Health response status: 200; application database and storage adapter initialized.")
                raise SystemExit(0)
            last_error = f"unexpected health response: HTTP {response.status}: {payload}"
    except (urllib.error.URLError, TimeoutError, OSError) as error:
        last_error = str(error)
    time.sleep(2)

print(f"Container health check failed: {last_error}")
raise SystemExit(1)
PY
then
  echo "---- Docker container logs ----"
  docker logs "$container_name" || true
  exit 1
fi
