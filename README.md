# Redis Analytics Monitoring Platform

A Spring Boot application that makes query caching visible. Run a customer report once to read from PostgreSQL, then run it again to see Redis serve the same rows. The dashboard shows the SQL, cache outcome and service time for each request.

![Cache observatory after a 12-request sample workload, showing cache hits, misses, timings and the selected report.](docs/observatory.png)

## Run locally

Install Git, Python 3, and Docker with Docker Compose. If you use Docker Desktop, start it and wait for the engine to be ready.

Open PowerShell or a terminal and download the project.

```sh
git clone https://github.com/Sandesh522/redis-analytics-monitoring-platform.git
cd redis-analytics-monitoring-platform
```

Generate the local database passwords and start the app. On Windows, use `py demo/setup.py` in place of `python3 demo/setup.py`. The script saves the passwords in a git-ignored `.env` file.

```sh
python3 demo/setup.py
docker compose up --build -d
```

Open the [cache observatory](http://localhost:8081) when the [health endpoint](http://localhost:8081/actuator/health) reports `UP`. Docker seeds 120,000 synthetic customer records across 12 Brazilian states. The database and Redis stay on the internal Compose network.

## A two-minute walkthrough

1. Open a fresh dashboard tab. Select **Clear report cache**, then **Run sample workload**. Starting cold, the 12 requests produce three misses and nine hits, a 75% hit rate.
2. Select a purple bar and a green bar for the same report. The inspector shows the same rows, the database or cache outcome, and the time Spring Boot spent serving that lookup. Times vary by machine.
3. Choose **Top five states** and select **Run query**. São Paulo (`SP`) leads the synthetic dataset with 38,400 customers. Repeat the query within five minutes to see a cache hit.

The trace keeps the last 24 requests from the current tab. The three summary figures cover all completed lookups in that tab. The [metrics API](http://localhost:8081/metrics) and Prometheus counters cover all clients since the application started.

## How a lookup works

```mermaid
flowchart LR
    A[Dashboard or API client] --> B[Spring Boot report catalog]
    B --> C{Redis lookup}
    C -->|Hit| D[Return cached rows]
    C -->|Miss| E[Query PostgreSQL]
    E --> F[Store JSON in Redis for 5 minutes]
    F --> G[Return rows]
    B -. timings and counts .-> M[Micrometer]
    M --> P[Prometheus]
    P --> H[Grafana]
```

- **Cache policy.** Each report has a versioned key and a five-minute TTL. The first request after expiry or explicit clearing refreshes that report. Concurrent cold requests can both reach PostgreSQL. Results can reflect an earlier database state until the entry expires.
- **Query boundary.** The API executes three server-owned SQL statements with a read-only PostgreSQL role and a five-second query timeout. The SQL compatibility route accepts catalog statements and the original customer-count shorthand. Unsupported SQL returns HTTP 400.
- **Timing.** The service measures the Redis lookup and either JSON decoding on a hit, or the database query, JSON encoding and Redis write on a miss. Browser and network time are outside that measurement.

## Monitoring

Start the optional monitoring services alongside the app.

```sh
docker compose --profile monitoring up -d
```

[Grafana](http://localhost:3000/d/cache-observatory/redis-analytics) opens a provisioned dashboard for completed reports, mean service time by cache outcome and rejected SQL requests. [Prometheus targets](http://localhost:9090/targets) shows the Spring Boot scrape target. The scrape interval is five seconds. Generate a few workloads over a minute to populate the latency-rate panel. Both interfaces bind to loopback, and Grafana opens in viewer mode.

## HTTP API

| Method | Path | Result |
| --- | --- | --- |
| GET | `/api/reports` | Report IDs, labels and accepted SQL |
| GET | `/api/reports/{id}` | Report rows, SQL, `HIT` or `MISS`, and `elapsedMs` |
| GET | `/customers/count` | Customer count as text |
| GET | `/analytics/state-distribution`, `/analytics/top-5-states` | State and count rows |
| POST | `/analytics/query` | Rows for an accepted SQL statement sent as `{"query":"SELECT COUNT(*) FROM customers"}` |
| POST | `/cache/clear` | Remove the three report keys. Enabled in local Compose, disabled by default elsewhere |
| GET | `/metrics` | Completed hits, misses, rejected requests and their total |
| GET | `/actuator/health`, `/actuator/prometheus` | Dependency health and scrape output |

For example, call the same report twice and compare the `cache` and `elapsedMs` fields.

```sh
curl http://localhost:8081/api/reports/top-states
curl http://localhost:8081/api/reports/top-states
```

## Verification

With the local stack running and idle, run the end-to-end check. It clears the three report keys, verifies cold/warm pairs against the seeded dataset, checks the older routes and verifies counter changes and Prometheus output.

```sh
python3 demo/smoke.py
```

The Docker build runs the Java unit tests. With JDK 17 or later installed, run them separately with `./mvnw test` on macOS/Linux or `.\mvnw.cmd test` on Windows. [GitHub Actions](https://github.com/Sandesh522/redis-analytics-monitoring-platform/actions/workflows/verify.yml) builds the app and runs the integration check on pushes and pull requests.

To stop the local stack, run `docker compose --profile monitoring down`. To also discard the disposable database and monitoring volumes, add `--volumes`.
