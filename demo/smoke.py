"""Check a running local demo. Uses only the Python standard library."""
import json
import os
from urllib.error import HTTPError
from urllib.request import Request, urlopen

BASE = os.environ.get("DEMO_URL", "http://127.0.0.1:8081").rstrip("/")


def call(path, method="GET", payload=None):
    body = json.dumps(payload).encode() if payload is not None else None
    request = Request(BASE + path, data=body, method=method, headers={"Content-Type": "application/json"})
    try:
        with urlopen(request, timeout=15) as response:
            return response.status, response.read().decode()
    except HTTPError as error:
        return error.code, error.read().decode()


def read(path):
    status, content = call(path)
    assert status == 200, (path, status)
    return json.loads(content)


def main():
    assert read("/actuator/health")["status"] == "UP"
    assert call("/cache/clear", "POST")[0] == 204, "Run with cache clearing enabled"
    before = read("/metrics")
    assert len(read("/api/reports")) == 3
    for report, row_count in [("customer-count", 1), ("top-states", 5), ("state-distribution", 12)]:
        cold = read("/api/reports/" + report)
        warm = read("/api/reports/" + report)
        assert (cold["cache"], warm["cache"]) == ("MISS", "HIT")
        assert len(cold["rows"]) == row_count
        assert cold["rows"] == warm["rows"]
        assert cold["elapsedMs"] > 0 and warm["elapsedMs"] > 0
    assert sum(row["count"] for row in cold["rows"]) == 120000
    assert call("/analytics/query", "POST", {"query": "SELECT 1"})[0] == 400
    after = read("/metrics")
    assert after["cacheMisses"] - before["cacheMisses"] == 3
    assert after["cacheHits"] - before["cacheHits"] == 3
    assert after["blockedQueries"] - before["blockedQueries"] == 1
    assert after["totalQueries"] - before["totalQueries"] == 7
    assert call("/customers/count") == (200, "Customer Count = 120000")
    assert len(read("/analytics/top-5-states")) == 5
    assert len(read("/analytics/state-distribution")) == 12
    status, count = call("/analytics/query", "POST", {"query": "SELECT COUNT(*) FROM customers"})
    assert status == 200 and json.loads(count) == [{"count": 120000}]
    assert call("/cache/clear")[0] == 405
    assert call("/api/reports/unknown")[0] == 404
    status, metrics = call("/actuator/prometheus")
    assert status == 200 and "analytics_report_duration_seconds_count" in metrics
    for asset, marker in [("/", "Cache observatory"), ("/styles.css", ".metrics"), ("/dashboard.js", "renderTrace")]:
        status, content = call(asset)
        assert status == 200 and marker in content
    print("Passed: dashboard assets, health, report catalog, cache miss/hit pairs, seed totals, SQL policy and metrics.")


if __name__ == "__main__":
    main()
