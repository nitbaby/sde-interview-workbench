# Capstone: TripDesk

A small travel-booking platform you build in your **own repo** across the 30 days. A working reference lives in [`labs/tripdesk`](../labs/tripdesk) (and the UI in [`labs/tripdesk-ui`](../labs/tripdesk-ui)): build each milestone yourself first, then compare. It threads every track together, and gives you a project to talk about in interviews.

| Day | Milestone |
|---|---|
| 1 | Create repo, JDK 21, Maven wrapper, Git |
| 8 | Spring Boot skeleton (Web, Validation, JPA, Actuator) |
| 9 | Trips REST API, validation, problem+json |
| 10 | JPA entities (Trip, Booking), Flyway, N+1 fixed |
| 11 | JWT resource server + role checks |
| 12 | Slice + Testcontainers tests, Actuator metrics |
| 13 | Resilient pricing client; `BookingCreated` events on Kafka (outbox) |
| 17 | Redis cache-aside for trip reads |
| 18 | Token-bucket rate limiting filter |
| 20 | Multi-stage Dockerfile + Compose (API, Postgres, Redis, Kafka) |
| 22-23 | Kubernetes manifests, probes, HPA, CI pipeline |
| 24 | S3/SQS integration (LocalStack) + AWS architecture diagram |
| 25-26 | React UI, OIDC login, nginx/CloudFront serving |
| 27-28 | LLM concierge agent + MCP server with approval gate and evals |

## Domain model
- **Trip**: `id, destination, startDate, nights, travellers, version`
- **Booking**: `id, tripId, traveller, status (NEW|PAID|CANCELLED), createdAt`
- **Events**: `BookingCreated{eventId, tripId, bookingId, occurredAt}`

## Non-functional goals (practise saying these)
- p95 `GET /api/trips/{id}` < 100 ms with cache, < 300 ms without.
- Zero failed requests during a rolling deploy.
- No double-booking under concurrent requests.
- Every external call has a timeout; every consumer is idempotent.

## Definition of done
README with an architecture diagram and "how to run in one command" (`docker compose up`), an ADR (`docs/adr/`) for each major decision, a load-test result, and a short write-up of what you'd change at 100× scale.
