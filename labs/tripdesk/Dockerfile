# syntax=docker/dockerfile:1
# ---- build stage: full JDK + Maven wrapper ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# Copy build descriptors first: this layer (and the dependency download) is cached until pom.xml changes.
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B package -DskipTests
# Split the fat jar into layers (dependencies change rarely, application code changes often).
RUN java -Djarmode=tools -jar target/tripdesk.jar extract --layers --destination /layers

# ---- runtime stage: JRE only, non-root ----
FROM eclipse-temurin:21-jre
# curl is used by HEALTHCHECK; --no-install-recommends + cleaning apt lists keeps the layer small.
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --no-create-home app
WORKDIR /app
COPY --from=build /layers/dependencies/ ./
COPY --from=build /layers/spring-boot-loader/ ./
COPY --from=build /layers/snapshot-dependencies/ ./
COPY --from=build /layers/application/ ./
USER 10001
EXPOSE 8080
# Size the heap from the container memory limit instead of the host's RAM; die (and be restarted) on OOM.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
# Liveness never depends on Postgres/Redis, so an outage does not restart-loop the container.
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-jar", "tripdesk.jar"]
