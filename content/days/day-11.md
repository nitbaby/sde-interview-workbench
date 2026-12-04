---
{
  "day": 11, "week": 2,
  "title": "Spring Security, JWT & OAuth2; graphs BFS/DFS",
  "summary": "Secure the TripDesk API: filter chain, stateless JWT resource server, method security. Graph traversal patterns.",
  "quiz": "spring",
  "labs": [
    {"label": "TripDesk 'secure' profile (JWT, 401 vs 403)", "path": "labs/tripdesk"},
    {"label": "Number of Islands", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Spring Security reference", "url": "https://docs.spring.io/spring-security/reference/", "kind": "docs"},
    {"label": "Spring Security: OAuth2 resource server (JWT)", "url": "https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html", "kind": "docs"},
    {"label": "RFC 7636: PKCE", "url": "https://www.rfc-editor.org/rfc/rfc7636", "kind": "docs"},
    {"label": "OWASP JSON Web Token cheat sheet", "url": "https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html", "kind": "article"},
    {"label": "VisuAlgo: graph traversal", "url": "https://visualgo.net/en/dfsbfs", "kind": "tool"}
  ],
  "tasks": [
    { "title": "Security fundamentals: authN vs authZ, OAuth2/OIDC flows, JWT pitfalls, CSRF/CORS", "track": "spring", "type": "learn", "minutes": 45 },
    { "title": "Lab: secure TripDesk as an OAuth2 resource server (JWT) with roles and @PreAuthorize; test with MockMvc", "track": "spring", "type": "hands-on", "minutes": 65 },
    { "title": "Graphs: BFS shortest path, DFS components - Number of Islands, Clone Graph, Rotting Oranges", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Number of Islands", "url": "https://leetcode.com/problems/number-of-islands/" }] }
  ]
}
---
## Concepts you must articulate
- **Authentication** = who are you; **authorization** = what may you do.
- **OAuth2** delegates access; **OIDC** adds identity (ID token) on top. For SPAs/mobile use **Authorization Code + PKCE**; for service-to-service use **Client Credentials**. Don't use the implicit or password grants.
- **JWT**: signed (JWS) claims; validate signature, `iss`, `aud`, `exp`. Don't store secrets inside; can't be revoked before expiry, so use short TTLs + refresh tokens, or a denylist for logout.
- **Session vs token**: sessions are easy to revoke but need sticky/shared state; tokens scale statelessly.
- **CSRF** matters when auth is a cookie; for bearer tokens in headers it's not applicable. **CORS** is a browser rule that the server relaxes, not a security control for the API.

## Lab: resource server
```xml
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-oauth2-resource-server</artifactId></dependency>
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
<dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-test</artifactId><scope>test</scope></dependency>
```
```java
@Configuration
@EnableMethodSecurity
class SecurityConfig {
    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())                                 // stateless bearer API
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/trips/**").hasAnyAuthority("SCOPE_trips.read")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
            .build();
    }
}

@PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
public List<Trip> tripsOf(String userId) { ... }
```
```yaml
spring.security.oauth2.resourceserver.jwt.issuer-uri: https://your-idp/realms/tripdesk   # Keycloak/Auth0/Cognito
```
No IdP handy? Run Keycloak: `docker run -p 8081:8080 -e KEYCLOAK_ADMIN=admin -e KEYCLOAK_ADMIN_PASSWORD=admin quay.io/keycloak/keycloak start-dev`, create a realm, client and user, then fetch a token with the password or code flow and call the API.

**Test without an IdP**:
```java
mockMvc.perform(get("/api/trips").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_trips.read"))))
       .andExpect(status().isOk());
mockMvc.perform(get("/api/trips")).andExpect(status().isUnauthorized());
mockMvc.perform(post("/api/trips").with(jwt())).andExpect(status().isForbidden());
```
Write the 401 vs 403 distinction on a sticky note.

## DSA: graph traversal template
```java
int numIslands(char[][] g) {
    int count = 0;
    for (int r = 0; r < g.length; r++)
        for (int c = 0; c < g[0].length; c++)
            if (g[r][c] == '1') { count++; sink(g, r, c); }
    return count;
}
void sink(char[][] g, int r, int c) {
    if (r < 0 || c < 0 || r >= g.length || c >= g[0].length || g[r][c] != '1') return;
    g[r][c] = '0';                                 // mark visited
    sink(g, r + 1, c); sink(g, r - 1, c); sink(g, r, c + 1); sink(g, r, c - 1);
}
```
- **BFS** = shortest path in unweighted graphs, "minimum steps", multi-source (Rotting Oranges: enqueue all sources first).
- **DFS** = connectivity, cycle detection, backtracking.
- Always decide: adjacency list vs grid; how do I mark visited; can recursion depth blow up (use an explicit stack)?
