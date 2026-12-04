# TripDesk reference implementation

A **working reference** for the capstone described in [`docs/CAPSTONE.md`](../../docs/CAPSTONE.md). Build your own first from the day lessons, then compare against this, or start from it and break things on purpose.

Spring Boot 3.4.1, Java 21, Maven, package `dev.tripdesk`. **Zero external services by default**: H2 in memory, Caffeine cache, in-memory rate limiter, a logging event publisher, and a built-in flaky "pricing" stub.

```
src/main/java/dev/tripdesk
  trip/       Trip API (day 9), entity + repo + service (cache-aside, @Version, @PreAuthorize)
  booking/    Booking entity, POST /api/trips/{id}/bookings, BookingCreated event (day 10, 13)
  lab/        N+1 lab endpoints with Hibernate statistics (day 10)
  security/   OpenSecurityConfig (default) and JwtSecurityConfig (profile `secure`) (day 11)
  metrics/    Micrometer counter (day 12)
  pricing/    PricingClient (RestClient + Resilience4j) + flaky StubPriceController (day 13)
  outbox/     transactional outbox, relay, EventPublisher (log | kafka), idempotent consumer (day 13)
  cache/      Caffeine (default) / Redis (profile `redis`) cache manager with TTL jitter (day 17)
  ratelimit/  token-bucket limiter (in-memory | Redis Lua) + OncePerRequestFilter (day 18)
  web/        ApiErrors: @RestControllerAdvice -> RFC 7807 problem+json
src/main/resources  application*.yml, db/migration (Flyway), tokenbucket.lua
Dockerfile  compose.yaml  .dockerignore      (day 20)
k8s/        manifests + kustomization.yaml    (day 22-23)
ci-example/ci.yml                             (day 23; copy to .github/workflows/ in YOUR repo)
scripts/mint-token.sh                         (demo JWT for the `secure` profile)
```

## 1. Run it

Requires **JDK 21** (`java -version`). Maven is optional: the wrapper is included (`./mvnw`).

### Mode A: plain (open, H2)
```bash
./mvnw spring-boot:run            # or: mvn spring-boot:run
curl localhost:8080/actuator/health
```
Use `PORT=8089 ./mvnw spring-boot:run` if 8080 is taken. H2 data vanishes on restart (Flyway recreates the schema each boot).

### Mode B: `secure` profile (JWT resource server)
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=secure
TOKEN=$(scripts/mint-token.sh)                                   # demo HS256 token: scopes trips.read trips.write, role ADMIN
curl -i localhost:8080/api/trips                                  # 401: no token
curl -i -H "Authorization: Bearer $TOKEN" localhost:8080/api/trips  # 200
READONLY=$(scripts/mint-token.sh "trips.read" '[]')
curl -i -X DELETE -H "Authorization: Bearer $READONLY" localhost:8080/api/trips/1   # 403: authenticated, not allowed
```
The demo secret in `application-secure.yml` is for local use only. To use a real IdP (Keycloak etc.): `--tripdesk.security.jwt-mode=idp --spring.security.oauth2.resourceserver.jwt.issuer-uri=https://your-idp/realms/tripdesk`.

### Mode C: Docker Compose (Postgres + Redis + API)
```bash
docker compose up --build                       # API on :8080, profiles postgres,redis
docker compose --profile kafka up --build       # also a Kafka broker (set SPRING_PROFILES_ACTIVE=postgres,redis,kafka first)
docker compose down -v                          # -v deletes the Postgres volume
```
Profiles are combinable: `-Dspring-boot.run.profiles=postgres,redis` against your own Postgres/Redis, `kafka` for the Kafka outbox publisher + consumer.

### Tests
```bash
./mvnw test        # ~40 tests; the Testcontainers test is skipped automatically when Docker is not running
```

## 2. Endpoint cheat-sheet
```bash
B=localhost:8080
# Day 9: Trips
curl -i -X POST $B/api/trips -H 'Content-Type: application/json' \
  -d '{"destination":"Lisbon","startDate":"2030-03-01","nights":4,"travellers":2}'      # 201 + Location
curl -i -X POST $B/api/trips -H 'Content-Type: application/json' -d '{"destination":"","nights":0}'   # 422 problem+json with errors map
curl -i $B/api/trips/999                                                                 # 404 problem+json
curl "$B/api/trips?destination=lis&page=0&size=5&sort=id,desc"                           # search + pagination
curl -i -X PUT $B/api/trips/1 -H 'Content-Type: application/json' \
  -d '{"destination":"Porto","startDate":"2030-03-01","nights":4,"travellers":2,"version":0}'   # 200, version -> 1
#   run the same PUT again (still version 0)                                             -> 409 Version conflict
curl -i -X DELETE $B/api/trips/1                                                         # 204 (needs ADMIN role in secure profile)
# Bookings + outbox (watch the app log for "PUBLISH topic=bookings.created")
curl -i -X POST $B/api/trips/1/bookings -H 'Content-Type: application/json' -d '{"traveller":"Ada"}'
# Day 10: N+1 lab (statementCount comes from Hibernate Statistics)
curl -X POST "$B/api/lab/seed?trips=20&bookingsPerTrip=3"
curl $B/api/lab/n-plus-one/slow                  # statementCount = trips + 1
curl $B/api/lab/n-plus-one/fast-join-fetch       # statementCount = 1
curl $B/api/lab/n-plus-one/fast-entity-graph     # statementCount = 1
# Day 12: observability
curl $B/actuator/health/liveness ; curl $B/actuator/health/readiness
curl -s $B/actuator/prometheus | grep tripdesk_bookings
# Day 13: resilience
for i in $(seq 12); do curl -s $B/api/trips/1/price; echo; sleep 0.25; done   # degraded:true once the circuit opens
curl -s $B/actuator/circuitbreakers                                           # CLOSED -> OPEN (-> HALF_OPEN after 10 s)
curl -i $B/stub/prices/abc                                                    # the flaky stub itself: ~60% 503
# Day 18: rate limit (burst 10, then 5/s per IP or X-Api-Key)
for i in $(seq 30); do curl -s -o /dev/null -w "%{http_code} " $B/api/trips; done; echo   # 200s then 429s (+ Retry-After)
```
Handy flags: `--tripdesk.stub.failure-rate=0.2 --tripdesk.stub.seed=42` (reproducible stub), `--tripdesk.rate-limit.capacity=3`, `--tripdesk.rate-limit.enabled=false`, `--spring.jpa.properties.hibernate.default_batch_fetch_size=50` (third N+1 fix: re-run `/slow`).

## 3. Tasks for you (build first, then compare)
Rule: write it yourself from the lesson, run it, **then** diff against the file named here.

| Day | Build this yourself first | Compare against / experiment |
|---|---|---|
| 8 | Skeleton + `TripDeskProps`, a conditional bean; run with `--debug` | `TripDeskApplication`, `application.yml` (note `autoconfigure.exclude` for Kafka toggled by a profile) |
| 9 | CRUD, DTO records, validation, `@RestControllerAdvice` | `trip/*`, `web/ApiErrors` (extends `ResponseEntityExceptionHandler`; why?). Stretch: add `Idempotency-Key` to `POST /api/trips` |
| 10 | Trip/Booking entities, Flyway V1, reproduce N+1, fix it | `Trip`, `Booking`, `V1__*.sql`, `lab/*`, `NPlusOneLabTest`. Then try `default_batch_fetch_size`, and join fetch + pagination (what breaks?). Write the two-thread `@Version` test (`TripRepositoryTest` uses sequential transactions; do it with real threads) |
| 11 | Resource server, `401` vs `403` tests with `jwt()` | `JwtSecurityConfig`, `SecurityTest`; mint tokens with `scripts/mint-token.sh`; try Keycloak with `jwt-mode=idp` |
| 12 | `@WebMvcTest`, `@DataJpaTest`, Testcontainers IT, a Micrometer counter | `TripControllerTest`, `TripRepositoryTest`, `TripRepositoryPostgresTest`, `BookingMetrics`. Mutation check: delete `@NotBlank`; which test fails? |
| 13 | `PricingClient` + Resilience4j; outbox; idempotent consumer | `pricing/*`, `outbox/*`, `PricingClientCircuitTest`, `OutboxAndIdempotencyTest`. Question: with the circuit open, how many retries happen? (see the `ignoreExceptions` entry in `application.yml`) Then run with profile `kafka` and kill the consumer mid-flight |
| 17 | Cache-aside for `GET /api/trips/{id}`, TTL + jitter, measure p95 | `cache/CacheConfig`, `TripService` (`@Cacheable`/`@CacheEvict`), `TripApiTest.readsAreCachedAndWritesEvict`. Gaps to close yourself: negative caching, single-flight on stampede, a breaker around Redis |
| 18 | Token bucket + filter + test with a fake clock | `ratelimit/*`, `tokenbucket.lua` (Redis profile only), `InMemoryTokenBucketLimiterTest`. Why does the filter run after Spring Security, and is that right? Fail-open vs fail-closed? |
| 20 | Multi-stage Dockerfile, Compose | `Dockerfile`, `compose.yaml`: `docker history`, `docker exec ... id` (non-root), `docker compose stop db` (what do health and logs say?) |
| 22-23 | Manifests, probes, HPA, rolling update with zero failed requests | `k8s/` (`kubectl kustomize k8s`), `ci-example/ci.yml`. Load `k8s/optional/deps.yaml` for demo Postgres/Redis |

## 4. Design notes (the "why")
- **Errors**: 422 for validation (the lesson's choice), 404/409 problem+json; 500 hides internals. Security exceptions are re-thrown so you still get 401/403.
- **Optimistic locking**: `PUT` carries `version`; a stale value, or a concurrent flush, becomes `ObjectOptimisticLockingFailureException` -> 409.
- **Open-in-view is off**, so a lazy collection touched in the web layer fails loudly instead of silently querying.
- **Outbox**: booking row and outbox row commit in one transaction (`Propagation.MANDATORY`); relay is at-least-once, consumers dedupe on `eventId`.
- **Cache TTL jitter**: base 300 s plus 0-20% random per entry so a burst of reads does not expire together. Redis values use the JDK serializer (`TripResponse` is `Serializable`); switch to JSON when you need cross-language readers.
- **Resilience order**: Retry (outer, with the fallback) wraps CircuitBreaker wraps the HTTP call with connect 300 ms / read 800 ms timeouts. An open circuit fails fast and is not retried.
- **Liveness vs readiness**: neither depends on Postgres/Redis. Decide deliberately before changing that (day 22).
- **Secrets**: every password in this directory is an obvious demo value. Do not reuse.

## 5. Verified vs not verified on the author's machine

**Verified (JDK 21, Maven 3.9, macOS, no Docker daemon)**
- `mvn test`: all tests pass; the Testcontainers Postgres test is reported as *skipped* (no Docker).
- `mvn spring-boot:run` with the default profile, then curl: 201 + `Location`, 422 problem+json, 404, 409 on stale `PUT`, booking 201, search/pagination; N+1 lab shows 22 statements (slow) vs 1 (join fetch, entity graph) for 21 trips; rate limit returns 429 after the burst; the pricing stub fails ~60%, the circuit breaker goes OPEN and responses degrade; `tripdesk_bookings_total` appears in `/actuator/prometheus`; outbox relay logs `PUBLISH`.
- `secure` profile with `scripts/mint-token.sh`: 401 without/with a tampered token, 403 for missing scope/role, 200/201/204 otherwise.
- `java -Djarmode=tools ... extract --layers` produces the layout the Dockerfile copies, and the merged layers start and report `UP`.
- `docker compose config -q` (syntax only) and `kubectl kustomize k8s` render cleanly.
- `./mvnw -v` downloads and runs the wrapper's Maven.

**Not verified**
- `docker build`, `docker run`, `docker compose up`, the container HEALTHCHECK, the Trivy step: Docker was not available. Read carefully, never executed.
- Testcontainers/Postgres: the migrations are portable SQL, but only H2 (PostgreSQL mode) ran them.
- Profiles `redis` (Redis cache, Lua script, `RedisTokenBucketLimiter`), `postgres`, and `kafka` (Kafka publisher/listener): compiled only, never run against real services.
- Kubernetes: manifests were rendered with kustomize but never applied to a cluster (`kubectl apply --dry-run` needs an API server for discovery). Ingress, HPA and rolling-update behaviour are untested.
- `ci-example/ci.yml` has not run on GitHub Actions.
- `./mvnw verify` end to end with the wrapper (tests were run with a locally installed Maven).
