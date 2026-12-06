#!/usr/bin/env bash
set -euo pipefail

echo "Packaging VoiceGuard..."
mvn -B -DskipTests package

echo "Starting VoiceGuard on an isolated in-memory H2 database..."
SPRING_DATASOURCE_URL='jdbc:h2:mem:voiceguard;DB_CLOSE_DELAY=-1' \
  java -jar target/voiceguard-1.0.0.jar > /tmp/voiceguard-e2e-app.log 2>&1 &
APP_PID=$!

cleanup() {
  kill "$APP_PID" 2>/dev/null || true
  wait "$APP_PID" 2>/dev/null || true
}
trap cleanup EXIT

python3 - <<'PY'
import json
import math
import time
import urllib.request

BASE = "http://127.0.0.1:8080"
def request(method, path, payload=None):
    data = None if payload is None else json.dumps(payload).encode()
    req = urllib.request.Request(
        BASE + path, data=data, method=method,
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req, timeout=10) as response:
        return response.status, json.loads(response.read().decode())

ready = False
for _ in range(60):
    try:
        request("GET", "/api/v1/metrics")
        ready = True
        break
    except Exception:
        time.sleep(1)
if not ready:
    raise SystemExit("Application did not become ready; inspect /tmp/voiceguard-e2e-app.log")

with open("sample-data/call-safe.json", encoding="utf-8") as file:
    safe = json.load(file)
with open("sample-data/call-flagged.json", encoding="utf-8") as file:
    flagged = json.load(file)

status, safe_result = request("POST", "/api/v1/audits", safe)
assert status == 201 and safe_result["status"] == "PASS", (status, safe_result)
status, flagged_result = request("POST", "/api/v1/audits", flagged)
assert status == 201 and flagged_result["status"] == "FLAGGED", (status, flagged_result)
print("E2E PASS: safe sample -> PASS; flagged sample -> FLAGGED")

latencies_ms = []
started = time.perf_counter()
for index in range(500):
    payload = {
        "callId": f"benchmark-{index}",
        "transcript": [{"speaker": "AGENT", "text": "I can explain the available options."}],
        "unauthorizedActions": []
    }
    before = time.perf_counter()
    code, result = request("POST", "/api/v1/audits", payload)
    latencies_ms.append((time.perf_counter() - before) * 1000)
    if code != 201 or result["status"] != "PASS":
        raise SystemExit(f"Benchmark request {index} failed: {code} {result}")

total_seconds = time.perf_counter() - started
ordered = sorted(latencies_ms)
def percentile(p):
    return ordered[max(0, math.ceil(p * len(ordered)) - 1)]
print(
    "BENCHMARK calls=500 mode=sequential "
    f"throughput={len(latencies_ms) / total_seconds:.2f} req/s "
    f"p50={percentile(0.50):.2f}ms "
    f"p95={percentile(0.95):.2f}ms "
    f"p99={percentile(0.99):.2f}ms"
)
PY

echo "VoiceGuard end-to-end run completed."
