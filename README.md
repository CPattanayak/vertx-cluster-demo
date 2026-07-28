# Vert.x Cluster Demo (Hazelcast + Spring Boot + PostgreSQL)

A sample two-service system demonstrating a clustered Vert.x event bus:

- **producer-service** — Spring Boot app exposing a REST API (Swagger/OpenAPI documented).
  Internally boots a **clustered Vert.x** instance (cluster manager = **Hazelcast**) and
  deploys a configurable pool of worker verticles that publish messages onto the cluster-wide
  event bus.
- **receiver-service** — joins the *same* Hazelcast/Vert.x cluster, consumes messages from the
  event bus with its own configurable worker pool, and persists them into **PostgreSQL**
  using the **non-blocking Vert.x Reactive SQL Client** (`vertx-pg-client` +
  `vertx-sql-client-templates`) — no JDBC/Hibernate/JPA in the hot path. Flyway (blocking
  JDBC) is still used, but only once at startup to apply schema migrations.
- **common** — shared DTOs.

Both services also expose a **`CompactableFeature`** REST endpoint
(`/api/v1/feature/compactable`) for managing "compactable" runtime maintenance features:
producer-side triggers Hazelcast map/cluster maintenance, receiver-side triggers a
PostgreSQL `VACUUM` on the `events` table. Both are feature-flag gated and fully
Swagger-documented.

## Why Hazelcast

This project originally used Apache Ignite as the Vert.x cluster manager. Ignite 2.x
requires several JDK `--add-opens` module flags to run on Java 17+ (its own launch
scripts add these automatically; running via a plain `java -jar` or an IDE does not),
which adds friction for local development. **Hazelcast needs none of that** — it runs
cleanly on Java 17+ out of the box, which is why this project now uses
`io.vertx:vertx-hazelcast` as the cluster manager instead.

## Architecture

```
        REST                 Vert.x Event Bus (clustered via Hazelcast)        JDBC
Client ------> [producer-service] <=====================================> [receiver-service] ------> PostgreSQL
                 worker pool (N)         event.ingest address                worker pool (N)
                 configurable                                                configurable
```

- Both services join **one logical Hazelcast cluster** (`clusterName = "vertx-cluster"`).
  Producer publishes to a local dispatch address, which is forwarded to the shared
  `event.ingest` event-bus address; whichever receiver-service node is picked handles
  persistence.
- Worker pool size (`app.vertx.worker-instances`) is configurable per service, per
  environment, via YAML / env vars — no code changes needed to scale workers.

## Project layout

```
vertx-cluster-demo/
├── pom.xml                       # parent POM
├── common/                       # shared EventMessage DTO
├── producer-service/
│   ├── src/main/java/...         # Spring Boot app, Vert.x cluster bootstrap, REST controllers
│   ├── src/main/resources/
│   │   ├── application.yml           # shared defaults
│   │   ├── application-dev.yml       # LOCAL DEV profile (docker-compose, static TCP-IP discovery)
│   │   ├── application-local.yml     # STANDALONE/IDE profile (127.0.0.1, distinct ports, no Docker)
│   │   └── application-prod.yml      # KUBERNETES / PROD profile (Hazelcast Kubernetes discovery)
│   └── Dockerfile
├── receiver-service/              # mirrors producer-service, + reactive Postgres client/Flyway
├── docker-compose.yml             # local dev stack: postgres + receiver + producer
└── k8s/                           # Kubernetes manifests for prod
```

Hazelcast cluster discovery (static TCP-IP member list for dev/local, the
`hazelcast-kubernetes` discovery plugin for prod) is built **programmatically** in
`VertxClusterConfig`, driven by typed `app.vertx.*` properties — no XML config file to
load, no extra classpath module requirements.

## Running locally (dev profile, docker-compose)

Build context for both Dockerfiles is the **repo root** (so the parent POM + `common`
module are available during the multi-stage Maven build).

```bash
cd vertx-cluster-demo
docker compose up --build
```

This starts:
- `postgres` on `5432` (db `eventsdb`, user `events_user` / `events_pass`)
- `receiver-service` on `8081` — joins the Hazelcast cluster, applies Flyway migrations,
  listens on the `event.ingest` event-bus address, persists into Postgres
- `producer-service` on `8080` — joins the same Hazelcast cluster, exposes the REST API

Swagger UI:
- Producer: http://localhost:8080/swagger-ui.html
- Receiver: http://localhost:8081/swagger-ui.html

### Try it

```bash
# Publish an event through the producer's REST endpoint
curl -X POST http://localhost:8080/api/v1/producer/events \
  -H "Content-Type: application/json" \
  -d '{"payload":"hello from producer","source":"curl-test"}'

# Read it back from the receiver (once persisted)
curl http://localhost:8081/api/v1/receiver/events

# CompactableFeature endpoints
curl http://localhost:8080/api/v1/feature/compactable
curl -X POST http://localhost:8080/api/v1/feature/compactable/hazelcast-map-compaction/compact

curl http://localhost:8081/api/v1/feature/compactable
curl -X POST http://localhost:8081/api/v1/feature/compactable/postgres-events-vacuum/compact
```

## Running standalone from an IDE (local profile, no Docker)

If you want to run a service directly from IntelliJ/`java -jar` on your host machine
instead of via docker-compose, use the **`local`** profile instead of `dev`. The `dev`
profile's discovery addresses (`producer-service`, `receiver-service`) are docker-compose
service DNS names that only resolve *inside* the Docker network — running outside Docker
with `dev` active will make Hazelcast fail to resolve those hostnames. `local` uses
`127.0.0.1` instead, with each service bound to a distinct Hazelcast port so two local
JVM processes on the same machine don't collide (producer: `5701`, receiver: `5702`).

No special JVM flags are required — this is one of the main advantages of Hazelcast over
Ignite for local development. Just set `SPRING_PROFILES_ACTIVE=local` as an environment
variable for each service in your IntelliJ Run Configuration.

For receiver-service, Postgres must be reachable at `localhost:5432` — the simplest way
is `docker compose up postgres` to start just the database container, then point the
`local` profile's `spring.datasource.*` / `app.postgres.*` at `localhost` (already the
default in `application-local.yml`).

To run both producer and receiver standalone at the same time, start both — since they
use distinct Hazelcast ports (`5701` vs `5702`) and both addresses are listed in each
service's `cluster-members`, they'll find each other and form the cluster over
`127.0.0.1`. If you only need to smoke-test one service in isolation, it still starts
fine without its peer, it just won't have a live cluster partner yet. Watch the startup
log for a line like:
```
Members {size:2, ver:2} [
    Member [127.0.0.1]:5701 - ...
    Member [127.0.0.1]:5702 - ... this
]
```
`size:2` confirms both nodes found each other.

## Running in Kubernetes (prod profile)

Manifests are in `k8s/`, applied in order:

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-rbac.yaml
kubectl apply -f k8s/02-hazelcast-headless-service.yaml
kubectl apply -f k8s/03-postgres.yaml
kubectl apply -f k8s/10-receiver-deployment.yaml
kubectl apply -f k8s/11-producer-deployment.yaml
```

Key production details:
- Both Deployments run with `SPRING_PROFILES_ACTIVE=prod`, activating
  `application-prod.yml`, which sets `app.vertx.kubernetes=true` so `VertxClusterConfig`
  enables the `hazelcast-kubernetes` discovery plugin.
- Hazelcast discovery in K8s is pointed at the **headless Service**
  `hazelcast-cluster-service` (matches pods labeled `hazelcast-cluster-member: "true"`).
  This requires the RBAC `Role`/`RoleBinding` in `01-rbac.yaml` (list/get pods & endpoints)
  — the `hazelcast-kubernetes` plugin queries the Kubernetes API to enumerate peer pods.
- Worker pool size is set via the `VERTX_WORKER_INSTANCES` env var per Deployment
  (defaults to `8`), independent from the number of pod replicas — so you can scale
  "workers per pod" and "pod replica count" separately.
- Postgres credentials come from a K8s `Secret` (`postgres-credentials`) — replace the
  placeholder password with a real secret manager (Sealed Secrets, External Secrets, etc.)
  before using this anywhere real.
- `producer-service-external` is a `LoadBalancer` Service exposing the REST API outside
  the cluster; `receiver-service` stays `ClusterIP`-only (internal reads/admin only).
- Postgres itself is deployed as a simple single-node `StatefulSet` for demo purposes —
  swap this for a managed/HA Postgres (RDS, CloudSQL, Patroni, etc.) in real production.

## Configurable workers

Both services expose the same properties under `app.vertx.*`:

| Property                 | Meaning                                              |
|---------------------------|-------------------------------------------------------|
| `worker-instances`        | Number of verticle instances deployed (worker pool size) |
| `worker`                  | Whether verticles run on Vert.x's worker thread pool. Producer keeps `true` (may do blocking-ish dispatch logic); receiver uses `false` since the reactive Postgres client is fully non-blocking and can safely run on the event loop |
| `event-bus-address`       | Shared cluster-wide event bus address (`event.ingest`) |
| `kubernetes`              | `false` (dev/local) uses static TCP-IP member discovery; `true` (prod) uses the `hazelcast-kubernetes` discovery plugin |
| `cluster-members`         | Static `host:port` member list for TCP-IP discovery — docker-compose service names in `dev`, `127.0.0.1:port` in `local` |
| `hazelcast-port` | Port this node's Hazelcast member binds to — only needs distinct values from other nodes when running multiple services as separate local JVMs sharing `127.0.0.1` (see `local` profile) |
| `kubernetes-namespace` / `kubernetes-service-name` | Kubernetes namespace + headless Service name used for pod discovery in prod |

Hazelcast discovery is assembled **programmatically** in `VertxClusterConfig` from these
typed properties — no XML config file is loaded at runtime.

Override any of these via environment variables in Kubernetes
(`VERTX_WORKER_INSTANCES`, `EVENT_BUS_ADDRESS`, `HAZELCAST_NAMESPACE`,
`HAZELCAST_SERVICE_NAME`) without rebuilding the image.

## Notes / things to adapt before real production use

- This was authored without a live Maven Central connection to compile against, so
  **run `mvn clean package` locally / in CI before deploying** to catch any dependency
  version drift (Spring Boot 3.3.2, Vert.x 4.5.9, Hazelcast via `vertx-hazelcast`,
  `hazelcast-kubernetes` 2.2.3, springdoc 2.5.0).
- The Postgres `VACUUM` compaction endpoint runs a native query; in real deployments
  prefer a scheduled autovacuum tuning strategy or a dedicated maintenance job, since
  `VACUUM FULL`-style operations can lock tables.
- Rotate the placeholder Postgres password in `k8s/03-postgres.yaml` before use.
- Hazelcast's cluster port (`5701` by default) must be reachable pod-to-pod; check any
  NetworkPolicies in your cluster.
- Neither Dockerfile needs special JVM flags for Hazelcast (unlike the earlier
  Ignite-based version, which required a set of `--add-opens` flags to run on Java 17+).
