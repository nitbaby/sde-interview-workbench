---
{
  "day": 14, "week": 2,
  "title": "Week 2 review & backend mock",
  "summary": "Finish the TripDesk API, tag a release, and rehearse a Spring Boot deep-dive interview.",
  "quiz": "spring",
  "deeper": [
    {"label": "Spring MVC: DispatcherServlet", "url": "https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html", "kind": "docs"},
    {"label": "Spring Boot: graceful shutdown", "url": "https://docs.spring.io/spring-boot/reference/web/graceful-shutdown.html", "kind": "docs"},
    {"label": "HikariCP: about pool sizing", "url": "https://github.com/brettwooldridge/HikariCP/wiki/About-Pool-Sizing", "kind": "article"},
    {"label": "Spring Boot: actuator endpoints", "url": "https://docs.spring.io/spring-boot/reference/actuator/endpoints.html", "kind": "docs"}
  ],
  "tasks": [
    { "title": "Take the Spring Boot quiz and redo the Java quiz; flashcard every miss", "track": "spring", "type": "review", "minutes": 30 },
    { "title": "TripDesk API checklist: tests green, README, Dockerfile-ready, tag v0.1", "track": "spring", "type": "hands-on", "minutes": 60 },
    { "title": "Mock: explain the lifecycle of one HTTP request through Spring (filters to DB and back), 10 minutes aloud", "track": "career", "type": "mock", "minutes": 20 },
    { "title": "Timed DSA set: tree + graph + heap problems (3 in 75 min)", "track": "dsa", "type": "mock", "minutes": 75 }
  ]
}
---
## TripDesk v0.1 definition of done
- [ ] `POST/GET/PUT/DELETE /api/trips`, `POST /api/trips/{id}/bookings`
- [ ] Validation + problem+json errors
- [ ] JPA with Flyway migration (not `ddl-auto=create`)
- [ ] JWT resource server with at least one role-protected endpoint
- [ ] Unit, slice and one Testcontainers integration test
- [ ] Actuator health probes + a custom metric
- [ ] Resilient pricing client
- [ ] README with run instructions

## Request lifecycle: the answer to rehearse
Client → (TLS/LB) → embedded Tomcat thread → servlet **filter chain** (Spring Security, CORS, tracing) → `DispatcherServlet` → `HandlerMapping` → interceptors → argument resolution (`@RequestBody` via Jackson, `@Valid`) → controller → service (transactional proxy opens a tx) → repository → Hibernate → JDBC connection from HikariCP → DB → back up: entity → DTO → `HttpMessageConverter` → response; exceptions → `@ControllerAdvice`.

Where would you add: rate limiting? auth? request logging? a correlation ID? Justify the layer for each.

## Rapid-fire (answer in under 30 seconds each)
1. `@Component` vs `@Bean`?
2. Why constructor injection?
3. How does `@Transactional` work and when does it silently not work?
4. What is the N+1 problem and 3 fixes?
5. `@SpringBootTest` vs slices: when each?
6. How do you handle config per environment and secrets?
7. Explain Spring Boot graceful shutdown.
8. How would you make this API idempotent?
9. HikariCP pool sizing: how many connections and why not 200?
10. What happens when the DB is down at startup / at runtime?

## Time-boxed DSA set
Pick one tree, one graph, one heap problem you haven't seen. 25 minutes each. After each: write the pattern name and the single insight that unlocked it.

## Week 2 retrospective
- Which Spring concept did you only *use* but can't *explain*? Study it now.
- Commit and push TripDesk. Tag `v0.1`. You'll containerize it in week 3.
