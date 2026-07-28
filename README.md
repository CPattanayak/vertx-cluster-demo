# Vert.x Cluster Demo (Hazelcast + Spring Boot + PostgreSQL) — Multi-Microservice Receivers

A sample two-service system demonstrating a clustered Vert.x event bus:

- **producer-service** — Spring Boot app exposing a REST API (Swagger/OpenAPI documented).
  Internally boots a **clustered Vert.x** instance (cluster manager = **Hazelcast**) and
  deploys a configurable pool of worker verticles that publish messages onto the cluster-wide
  event bus.
- **event-receiver-service**, **order-receiver-service**, **payment-receiver-service** —
  THREE fully independent Spring Boot microservices, each joining the *same*
  Hazelcast/Vert.x cluster, each with its own configurable worker pool, each listening
  on its own event-bus address, each persisting into its own table
  (`events` / `orders` / `payments`) in a **single shared PostgreSQL database**
  (`eventsdb`) using the **non-blocking Vert.x Reactive SQL Client**
  (`vertx-pg-client` + `vertx-sql-client-templates`) — no JDBC/Hibernate/JPA in the hot
  path. Flyway (blocking JDBC) is still used per service, but only once at startup to
  apply that service's own schema migration.
- **common** — shared DTOs.

Each receiver microservice can be built, deployed, scaled, and released independently —
e.g. `order-receiver-service` can run with 10 replicas while `payment-receiver-service`
runs with 2, with zero coordination required beyond all four services (producer +
3 receivers) sharing the same Hazelcast `clusterName` and the same Postgres instance.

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
                                          Vert.x Event Bus (clustered via Hazelcast, one shared cluster)

REST ──> [producer-service :8080] ─┬─ event.ingest   ──> [event-receiver-service   :8081] ──> events    ┐
          worker pool (N)          ├─ order.events    ──> [order-receiver-service   :8082] ──> orders   ├──> PostgreSQL (eventsdb)
          configurable             └─ payment.events   ──> [payment-receiver-service :8083] ──> payments ┘
```

Each receiver is a **separate Spring Boot process** (own JVM, own Dockerfile, own K8s
Deployment) — not just a separate verticle inside one process. They all join the same
Hazelcast cluster and all connect to the same Postgres instance/database, but are
otherwise fully independent: independently deployable, independently scalable,
independently restartable.

| Service | Port | Hazelcast port | Event-bus address | Table |
|---|---|---|---|---|
| `producer-service` | 8080 | 5701 | (routes to all three below) | — |
| `event-receiver-service` | 8081 | 5702 | `event.ingest` | `events` |
| `order-receiver-service` | 8082 | 5703 | `order.events` | `orders` |
| `payment-receiver-service` | 8083 | 5704 | `payment.events` | `payments` |

- Both services join **one logical Hazelcast cluster** (`clusterName = "vertx-cluster"`).
- The producer doesn't have separate verticles per domain — a single configurable
  `ProducerVerticle` worker pool forwards every message to whichever cluster-wide
  address is set as `targetAddress` in the message body. The REST controllers
  (`ProducerController`, `OrderController`, `PaymentController`) just set a different
  `targetAddress` per domain.
- The receiver runs **three independent receiver verticle groups side by side** in one
  process — a generic catch-all, an order receiver, and a payment receiver — see
  "Multiple independent receivers" below.
- Worker pool sizes are configurable per service, per domain, per environment, via
  YAML / env vars — no code changes needed to scale workers.

## Multiple independent receivers (order / payment / ...)

`receiver-service` isn't limited to a single generic consumer. It runs **three
independent receiver verticle groups** side by side, each listening on its own
event-bus address, each with its own configurable worker-pool size, each persisting
into its own table:

| Receiver                | Event-bus address | Table      | Config prefix         |
|--------------------------|-------------------|------------|------------------------|
| `ReceiverVerticle` (generic) | `event.ingest`     | `events`   | `app.vertx.generic.*`  |
| `OrderReceiverVerticle`      | `order.events`     | `orders`   | `app.vertx.order.*`    |
| `PaymentReceiverVerticle`    | `payment.events`   | `payments` | `app.vertx.payment.*`  |

On the producer side, three matching REST endpoints publish to each domain's address:

```bash
# generic
curl -X POST http://localhost:8080/api/v1/producer/events \
  -H "Content-Type: application/json" \
  -d '{"payload":"hello","source":"curl-test"}'

# order
curl -X POST http://localhost:8080/api/v1/producer/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId":"ORD-10293","customerId":"CUST-4471","payload":"{\"items\":[{\"sku\":\"ABC123\",\"qty\":2}]}","source":"checkout-service"}'

# payment
curl -X POST http://localhost:8080/api/v1/producer/payments \
  -H "Content-Type: application/json" \
  -d '{"orderId":"ORD-10293","amount":49.99,"currency":"USD","source":"payment-gateway"}'

# read them back
curl http://localhost:8082/api/v1/receiver/orders
curl http://localhost:8083/api/v1/receiver/payments
```

### Adding a new receiver domain (e.g. "inventory")

The pattern is the same for every domain, so adding a new one is mechanical:

1. **Receiver side**: add `InventoryRecord` (model), `InventoryRepository`
   (SQL Client Templates, mirrors `OrderRepository`), `InventoryPersistenceService`
   (mirrors `OrderPersistenceService`), `InventoryReceiverVerticle` (mirrors
   `OrderReceiverVerticle`), a Flyway migration for the `inventory` table, and an
   `InventoryQueryController` for read access.
2. Add an `inventory` nested `ReceiverConfig` block to `VertxProperties` and deploy it
   alongside the other three in `VertxClusterConfig`.
3. **Producer side**: add `InventoryPublishRequest`, an `InventoryController` with a
   `POST /api/v1/producer/inventory` endpoint, and an `inventoryEventBusAddress`
   property + `publishInventory(...)` method on `EventPublisherService`.
4. Add the new address/worker-instance properties to all four YAML profiles
   (`application.yml`, `-dev`, `-local`, `-prod`) on both services.

No changes are needed to `ProducerVerticle` itself — it already forwards to whatever
`targetAddress` a request sets, so it works unmodified for any number of domains.

## Project layout

```
vertx-cluster-demo/
├── pom.xml                       # parent POM
├── common/                       # shared EventMessage DTO
├── producer-service/
│   ├── src/main/java/.../controller/  # ProducerController, OrderController, PaymentController
│   ├── src/main/java/.../verticle/    # ProducerVerticle (generic dispatcher, routes by targetAddress)
│   ├── src/main/resources/
│   │   ├── application.yml           # shared defaults
│   │   ├── application-dev.yml       # LOCAL DEV profile (docker-compose, static TCP-IP discovery)
│   │   ├── application-local.yml     # STANDALONE/IDE profile (127.0.0.1, distinct ports, no Docker)
│   │   └── application-prod.yml      # KUBERNETES / PROD profile (Hazelcast Kubernetes discovery)
│   └── Dockerfile
├── receiver-service/
│   ├── src/main/java/.../verticle/    # ReceiverVerticle, OrderReceiverVerticle, PaymentReceiverVerticle
│   ├── src/main/java/.../repository/  # EventRepository, OrderRepository, PaymentRepository
│   ├── src/main/java/.../service/     # EventPersistenceService, OrderPersistenceService, PaymentPersistenceService
│   ├── src/main/java/.../controller/  # EventQueryController, OrderQueryController, PaymentQueryController
│   ├── src/main/resources/db/migration/  # V1 events, V2 orders, V3 payments
│   └── (same 4 application*.yml profiles as producer, + reactive Postgres client/Flyway)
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
- Event receiver: http://localhost:8081/swagger-ui.html
- Order receiver: http://localhost:8082/swagger-ui.html
- Payment receiver: http://localhost:8083/swagger-ui.html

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

(`order-receiver-service` and `payment-receiver-service` expose the same
`CompactableFeature` endpoint pattern on `8082`/`8083` respectively.)

For order/payment endpoints (`/api/v1/producer/orders`, `/api/v1/producer/payments`,
`/api/v1/receiver/orders`, `/api/v1/receiver/payments`), see "Multiple independent
receivers" above.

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
kubectl apply -f k8s/12-event-receiver-service-deployment.yaml
kubectl apply -f k8s/13-order-receiver-service-deployment.yaml
kubectl apply -f k8s/14-payment-receiver-service-deployment.yaml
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

Both services share these top-level properties under `app.vertx.*`:

| Property                 | Meaning                                              |
|---------------------------|-------------------------------------------------------|
| `worker`                  | Whether verticles run on Vert.x's worker thread pool. Producer keeps `true` (may do blocking-ish dispatch logic); receiver uses `false` since the reactive Postgres client is fully non-blocking and can safely run on the event loop |
| `kubernetes`              | `false` (dev/local) uses static TCP-IP member discovery; `true` (prod) uses the `hazelcast-kubernetes` discovery plugin |
| `cluster-members`         | Static `host:port` member list for TCP-IP discovery — docker-compose service names in `dev`, `127.0.0.1:port` in `local` |
| `hazelcast-port`          | Port this node's Hazelcast member binds to — only needs distinct values from other nodes when running multiple services as separate local JVMs sharing `127.0.0.1` (see `local` profile) |
| `kubernetes-namespace` / `kubernetes-service-name` | Kubernetes namespace + headless Service name used for pod discovery in prod |

**producer-service** additionally has one target address per domain (no per-domain
worker pool needed — the single `ProducerVerticle` pool, sized by
`app.vertx.worker-instances`, routes to whichever address a request specifies):

| Property                    | Meaning                                    |
|-------------------------------|---------------------------------------------|
| `worker-instances`            | Size of the single `ProducerVerticle` worker pool |
| `event-bus-address`           | Target address for generic `/events` publishes |
| `order-event-bus-address`     | Target address for `/orders` publishes |
| `payment-event-bus-address`   | Target address for `/payments` publishes |

**receiver-service** has three independent nested receiver groups, each with its own
address and worker-pool size (see "Multiple independent receivers" above):

```yaml
app:
  vertx:
    generic:
      event-bus-address: event.ingest
      worker-instances: 4
    order:
      event-bus-address: order.events
      worker-instances: 8
    payment:
      event-bus-address: payment.events
      worker-instances: 8
```

Hazelcast discovery is assembled **programmatically** in `VertxClusterConfig` from
these typed properties — no XML config file is loaded at runtime.

Override any of these via environment variables in Kubernetes — producer:
`VERTX_WORKER_INSTANCES`, `EVENT_BUS_ADDRESS`, `ORDER_EVENT_BUS_ADDRESS`,
`PAYMENT_EVENT_BUS_ADDRESS`, `HAZELCAST_NAMESPACE`, `HAZELCAST_SERVICE_NAME`; receiver:
`VERTX_WORKER_INSTANCES`, `ORDER_WORKER_INSTANCES`, `PAYMENT_WORKER_INSTANCES`,
`ORDER_EVENT_BUS_ADDRESS`, `PAYMENT_EVENT_BUS_ADDRESS` — without rebuilding the image.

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
