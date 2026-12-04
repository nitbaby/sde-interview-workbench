---
{
  "day": 9, "week": 2,
  "title": "REST API design, validation, error handling & BSTs",
  "summary": "Build the TripDesk trips API the way a senior would: DTOs, validation, problem+json errors, idempotency, pagination.",
  "quiz": "spring",
  "labs": [
    {"label": "TripDesk REST API, validation, problem+json", "path": "labs/tripdesk"},
    {"label": "Validate BST", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "RFC 9457: Problem Details for HTTP APIs", "url": "https://www.rfc-editor.org/rfc/rfc9457.html", "kind": "docs"},
    {"label": "Spring MVC: error responses (ProblemDetail)", "url": "https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html", "kind": "docs"},
    {"label": "Stripe: idempotent requests", "url": "https://docs.stripe.com/api/idempotent_requests", "kind": "docs"},
    {"label": "Microsoft REST API Guidelines", "url": "https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md", "kind": "article"}
  ],
  "tasks": [
    { "title": "REST design: resources, status codes, idempotency, pagination, versioning, HATEOAS (when not to)", "track": "spring", "type": "learn", "minutes": 35 },
    { "title": "Lab: implement /api/trips CRUD with DTOs, Bean Validation, @RestControllerAdvice returning RFC 7807 ProblemDetail", "track": "spring", "type": "hands-on", "minutes": 70 },
    { "title": "Lab: exercise the API with curl or HTTPie, including bad inputs", "track": "spring", "type": "hands-on", "minutes": 20 },
    { "title": "BST: Validate BST, Kth Smallest, Serialize/Deserialize", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Validate BST", "url": "https://leetcode.com/problems/validate-binary-search-tree/" }] }
  ]
}
---
## REST design rules interviewers check
| Concern | Do |
|---|---|
| Naming | plural nouns: `/trips/{id}/bookings` |
| Create | `POST /trips` → `201 Created` + `Location` header |
| Idempotency | `PUT`/`DELETE` idempotent; for `POST` payments use an `Idempotency-Key` header |
| Errors | consistent body (RFC 7807 `application/problem+json`), correct 4xx vs 5xx |
| Pagination | cursor/keyset for large/live data; `page`+`size` OK for small admin lists |
| Versioning | URI (`/v1`) or header; design to avoid breaking changes (additive only) |
| Never | expose JPA entities directly; return 200 with an error body |

## Lab: the trips API
```java
public record CreateTripRequest(
    @NotBlank @Size(max = 80) String destination,
    @NotNull @FutureOrPresent LocalDate startDate,
    @Min(1) @Max(60) int nights,
    @Min(1) @Max(10) int travellers) {}

public record TripResponse(Long id, String destination, LocalDate startDate, int nights, int travellers) {}

@RestController
@RequestMapping("/api/trips")
class TripController {
    private final TripService service;
    TripController(TripService service) { this.service = service; }

    @PostMapping
    ResponseEntity<TripResponse> create(@Valid @RequestBody CreateTripRequest req, UriComponentsBuilder uri) {
        TripResponse created = service.create(req);
        return ResponseEntity.created(uri.path("/api/trips/{id}").build(created.id())).body(created);
    }

    @GetMapping("/{id}")
    TripResponse get(@PathVariable Long id) { return service.get(id); }

    @GetMapping
    Page<TripResponse> list(@RequestParam(required = false) String destination, Pageable pageable) {
        return service.search(destination, pageable);
    }
}

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(TripNotFoundException.class)
    ProblemDetail notFound(TripNotFoundException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        pd.setTitle("Trip not found");
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid(MethodArgumentNotValidException e) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_ENTITY);
        pd.setTitle("Validation failed");
        pd.setProperty("errors", e.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a)));
        return pd;
    }
}
```
Try it (enable `spring.mvc.problemdetails.enabled=true` for built-in handling of framework errors):
```bash
curl -i -X POST localhost:8080/api/trips -H 'Content-Type: application/json' \
  -d '{"destination":"Lisbon","startDate":"2027-03-01","nights":4,"travellers":2}'
curl -i -X POST localhost:8080/api/trips -H 'Content-Type: application/json' \
  -d '{"destination":"","nights":0,"travellers":99}'      # expect 422 with an errors map
curl -i localhost:8080/api/trips/999                       # expect 404 problem+json
```
**Stretch**: add `Idempotency-Key` support to `POST` using a small table of key → response.

## DSA: BST
In-order traversal of a BST is sorted. Validate by passing bounds down, not by comparing only with children:
```java
boolean isValid(TreeNode n, long lo, long hi) {
    if (n == null) return true;
    if (n.val <= lo || n.val >= hi) return false;
    return isValid(n.left, lo, n.val) && isValid(n.right, n.val, hi);
}
// call: isValid(root, Long.MIN_VALUE, Long.MAX_VALUE)
```
Kth smallest: iterative in-order with an explicit stack; stop at k. Follow-up asked often: "what if the tree is modified frequently?" (augment nodes with subtree size).
