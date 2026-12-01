# M6: кратко для защиты

## Что реализовано

Spring Boot отдаёт Prometheus metrics на `GET /metrics` и пишет request logs в JSON. Docker Compose запускает App, Prometheus и Grafana. Dashboard хранится в Git и автоматически загружается в Grafana. Kubernetes Pod получает scrape annotations. Terraform описывает Docker image, network и container.

## Какие файлы изменились

- `pom.xml`, `src/main/java/kz/aibek/devstudy/RequestMetrics.java`, `src/main/resources/application.properties` — dependencies, metrics и JSON logs.
- `monitoring/`, `dashboards/devstudy-red.json` — monitoring stack и dashboard.
- `k8s/deployment.yaml` — Pod scrape annotations.
- `infra/`, `.gitignore` — Terraform и защита от commit state.
- `.github/workflows/m6.yml` — официальный M6 check в Pull Request.

## Как работают метрики

`Counter` `http_requests_total` увеличивается после каждого HTTP request. Labels: `method`, route template (`/healthz`, `/topics`, `/`) и status `code`. Неизвестный путь получает `route="unmatched"`.

`Histogram` `http_request_duration_seconds` записывает реальное время request в seconds. Buckets и `_count` позволяют считать p95 по всем Pod. Raw URL вроде `/items/123` нельзя использовать как route label: каждый новый ID создаст отдельный time series и увеличит память Prometheus.

Prometheus каждые 5 секунд делает scrape `http://app:8080/metrics` внутри Compose network и сохраняет samples.

## Четыре Grafana panels

1. **Requests per second by route** — частота запросов для каждого route.
2. **Error rate** — доля HTTP 5xx.
3. **P95 latency** — время, быстрее которого завершились примерно 95% requests.
4. **Service availability** — `up{job="app"}`: `1` означает успешный scrape, `0` — неуспешный.

Annotations находятся в `spec.template.metadata.annotations`, потому что Prometheus обнаруживает Pod, а Pod наследует metadata из template Deployment.

## Команды для демонстрации

```bash
docker compose -f monitoring/compose.yaml up -d --build
docker compose -f monitoring/compose.yaml ps
curl -s localhost:8080/healthz
for i in $(seq 1 20); do curl -s localhost:8080/healthz > /dev/null; done
curl -s localhost:8080/metrics | grep '^http_'
curl -s 'localhost:9090/api/v1/query?query=up%7Bjob%3D%22app%22%7D'
open http://localhost:3000/d/devstudy-red
python3 ~/inf345-week12-lab/mark_m6.py --path . --url http://localhost:8080
python3 ~/inf345-week11-lab/check_iac.py --path . --tool terraform
```
