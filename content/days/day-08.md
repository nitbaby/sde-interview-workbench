---
{
  "day": 8, "week": 2,
  "title": "Spring core: IoC, DI, bean lifecycle, auto-config & trees",
  "summary": "Understand what Spring Boot actually does for you, then bootstrap TripDesk. Tree traversals in DSA.",
  "quiz": "spring",
  "labs": [
    {"label": "TripDesk reference app (compare with yours)", "path": "labs/tripdesk"},
    {"label": "Tree problems", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Spring Framework: the IoC container", "url": "https://docs.spring.io/spring-framework/reference/core/beans.html", "kind": "docs"},
    {"label": "Spring Boot: creating your own auto-configuration", "url": "https://docs.spring.io/spring-boot/reference/features/developing-auto-configuration.html", "kind": "docs"},
    {"label": "Spring Boot reference documentation", "url": "https://docs.spring.io/spring-boot/reference/index.html", "kind": "docs"},
    {"label": "VisuAlgo: BST visualisation", "url": "https://visualgo.net/en/bst", "kind": "tool"}
  ],
  "tasks": [
    { "title": "IoC container, DI styles, bean scopes, lifecycle, @Configuration vs @Component", "track": "spring", "type": "learn", "minutes": 45 },
    { "title": "Lab: bootstrap TripDesk (start.spring.io: Web, Validation, Data JPA, H2, Actuator) and add a custom auto-configuration-style bean", "track": "spring", "type": "hands-on", "minutes": 50, "links": [{ "label": "Spring Initializr", "url": "https://start.spring.io" }] },
    { "title": "How auto-configuration works: conditions, spring.factories / AutoConfiguration.imports, --debug report", "track": "spring", "type": "learn", "minutes": 25 },
    { "title": "Trees: DFS/BFS, Max Depth, Level Order, Lowest Common Ancestor", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Binary Tree Level Order", "url": "https://leetcode.com/problems/binary-tree-level-order-traversal/" }] }
  ]
}
---
## What Spring Boot adds on top of Spring
1. **Starters**: curated dependency sets.
2. **Auto-configuration**: `@EnableAutoConfiguration` loads classes listed in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, each guarded by `@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`.
3. **Externalized config**: `application.yml`, profiles, env vars, `@ConfigurationProperties`.
4. **Production features**: Actuator, embedded server, graceful shutdown.

## DI: the senior answer
- Prefer **constructor injection**: immutability, explicit dependencies, testable without Spring, fails fast on cycles.
- Field injection hides dependencies and blocks `final`.
- Singleton is the default scope, and singleton beans must be **stateless / thread-safe**.
- Injecting a prototype/request-scoped bean into a singleton needs a scoped proxy or `ObjectProvider`.

## Bean lifecycle (know the order)
instantiate → populate dependencies → `*Aware` callbacks → `BeanPostProcessor.before` → `@PostConstruct` → `afterPropertiesSet` → `BeanPostProcessor.after` (AOP proxies are created here) → ready → `@PreDestroy`.

## Lab: bootstrap and poke the container
1. Generate the project (Java 21, Maven, Spring Boot 3.x): dependencies *Spring Web, Validation, Spring Data JPA, H2, Actuator*.
2. Add:
```java
@ConfigurationProperties(prefix = "tripdesk")
public record TripDeskProps(String region, int maxTravellers) {}

@Configuration
@EnableConfigurationProperties(TripDeskProps.class)
class AppConfig {
    @Bean
    @ConditionalOnProperty(name = "tripdesk.audit", havingValue = "true")
    AuditListener auditListener() { return new AuditListener(); }
}
```
3. `application.yml`:
```yaml
tripdesk:
  region: eu-west-1
  max-travellers: 6
  audit: true
```
4. Run with `--debug` and find your `AuditListener` under "Positive matches". Flip `audit` to false and see it move to "Negative matches".
5. Create a `@Component` with a constructor dependency on another bean, then intentionally introduce a circular dependency and read the error. How would you break the cycle properly (not with `@Lazy`)?

**Explain**: why does `@Transactional` on a `private` method or a self-invoked method do nothing? (Answer: Spring AOP proxies only intercept calls through the proxy.)

## DSA: trees
```java
// BFS level order
List<List<Integer>> levelOrder(TreeNode root) {
    List<List<Integer>> out = new ArrayList<>();
    if (root == null) return out;
    Deque<TreeNode> q = new ArrayDeque<>(List.of(root));
    while (!q.isEmpty()) {
        int size = q.size();                       // freeze the level size
        List<Integer> level = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            TreeNode n = q.poll();
            level.add(n.val);
            if (n.left != null) q.add(n.left);
            if (n.right != null) q.add(n.right);
        }
        out.add(level);
    }
    return out;
}

// DFS recursion template: ask "what does each subtree return to its parent?"
int maxDepth(TreeNode n) { return n == null ? 0 : 1 + Math.max(maxDepth(n.left), maxDepth(n.right)); }

TreeNode lca(TreeNode n, TreeNode p, TreeNode q) {
    if (n == null || n == p || n == q) return n;
    TreeNode l = lca(n.left, p, q), r = lca(n.right, p, q);
    return (l != null && r != null) ? n : (l != null ? l : r);
}
```
Practise saying the recursion's **return contract** aloud before coding.
