# Redis Analytics Monitoring Platform

## Tech Stack

- Spring Boot
- PostgreSQL
- Redis (Memurai)
- Prometheus
- Grafana
- Micrometer

## Features

- Dynamic SQL Query Engine
- Redis Query Caching
- TTL-based Cache Expiry
- Cache Invalidation
- Query Security (SELECT only)
- Prometheus Metrics
- Grafana Dashboards

## Endpoints

GET /customers/count

POST /analytics/query

GET /metrics

GET /cache/clear

## Monitoring

Prometheus:
http://localhost:9090

Grafana:
http://localhost:3000
