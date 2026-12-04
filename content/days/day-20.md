---
{
  "day": 20,
  "week": 3,
  "title": "Docker deep-dive: containerize TripDesk",
  "summary": "Understand what a container really is, write a small secure image, and run the full stack with Compose.",
  "quiz": "devops",
  "labs": [
    {"label": "Dockerfile and Compose for TripDesk", "path": "labs/tripdesk"}
  ],
  "deeper": [
    {"label": "Docker: build best practices", "url": "https://docs.docker.com/build/building/best-practices/", "kind": "docs"},
    {"label": "Docker: multi-stage builds", "url": "https://docs.docker.com/build/building/multi-stage/", "kind": "docs"},
    {"label": "Spring Boot: efficient container images", "url": "https://docs.spring.io/spring-boot/reference/packaging/container-images/index.html", "kind": "docs"},
    {"label": "Julia Evans: what even is a container?", "url": "https://jvns.ca/blog/2016/10/10/what-even-is-a-container/", "kind": "article"}
  ],
  "tasks": [
    { "title": "Containers vs VMs: namespaces, cgroups, layers, image vs container, registries", "track": "devops", "type": "learn", "minutes": 35 },
    { "title": "Lab: multi-stage Dockerfile for TripDesk (layer caching, non-root user, JRE-only runtime)", "track": "devops", "type": "hands-on", "minutes": 50 },
    { "title": "Lab: docker compose up: TripDesk + Postgres + Redis + Kafka, with health checks", "track": "devops", "type": "hands-on", "minutes": 45 },
    { "title": "Mixed DSA review: redo 3 earlier problems from memory", "track": "dsa", "type": "review", "minutes": 45 }
  ]
}
---
## What a container is
A **process** (or tree) isolated by Linux **namespaces** (pid, net, mnt, uts, ipc, user) and limited by **cgroups** (CPU, memory). It shares the host kernel, so it starts in milliseconds and is lighter than a VM. An **image** is read-only, layered (union filesystem), content-addressed by digest; a **container** adds a writable layer.

## Lab: a production-grade Dockerfile
```dockerfile
# ---- build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw -q -B dependency:go-offline        # cached until pom.xml changes
COPY src src
RUN ./mvnw -q -B package -DskipTests
RUN java -Djarmode=tools -jar target/*.jar extract --layers --destination /layers

# ---- runtime stage ----
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /layers/dependencies/ ./
COPY --from=build /layers/spring-boot-loader/ ./
COPY --from=build /layers/snapshot-dependencies/ ./
COPY --from=build /layers/application/ ./
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=15s --timeout=3s CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-jar", "tripdesk.jar"]
```
(Adjust the layer paths to your Boot version, or use `./mvnw spring-boot:build-image` for Buildpacks.)

```bash
docker build -t tripdesk:0.1 .
docker images tripdesk:0.1                        # compare size to a single-stage build
docker history tripdesk:0.1                       # see layers
docker run --rm -p 8080:8080 --memory=512m tripdesk:0.1
docker exec -it <id> id                           # confirm you're NOT root
```
Checklist to explain: why multi-stage? why copy `pom.xml` before `src`? why a non-root user? what does `--memory` do to JVM heap sizing? what's in `.dockerignore`? Why pin base images by digest in production?

## Lab: Compose
```yaml
# compose.yaml
services:
  db:
    image: postgres:16-alpine
    environment: { POSTGRES_PASSWORD: pw, POSTGRES_DB: tripdesk }
    healthcheck: { test: ["CMD-SHELL", "pg_isready -U postgres"], interval: 5s, retries: 10 }
    volumes: [dbdata:/var/lib/postgresql/data]
  redis:
    image: redis:7-alpine
  api:
    build: .
    ports: ["8080:8080"]
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/tripdesk
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: pw
      SPRING_DATA_REDIS_HOST: redis
    depends_on:
      db: { condition: service_healthy }
volumes:
  dbdata:
```
```bash
docker compose up --build -d
docker compose logs -f api
curl localhost:8080/actuator/health
docker compose down -v          # -v also deletes the volume: know the difference
```
**Experiments**
1. `docker compose stop db`: how does the API behave (health, logs, circuit breaker)? Restart it.
2. Remove the volume mapping, recreate, and watch your data vanish. Explain why.
3. Scan the image: `docker scout quickstart` or `trivy image tripdesk:0.1`. Fix or justify the top finding.

## Interview answers to rehearse
- "A container keeps restarting. How do you debug?" → `docker ps -a` (exit code 137 = OOM-killed), `docker logs`, `docker inspect`, resource limits, health check, run with a shell override.
- "Image size and security?" → slim/distroless base, multi-stage, no secrets in layers (they persist in history), non-root, read-only FS, scan in CI, SBOM.
- "ENTRYPOINT vs CMD?" → ENTRYPOINT is the executable, CMD its default args (overridable).
- "How is data persisted?" → volumes/bind mounts; containers are ephemeral.
