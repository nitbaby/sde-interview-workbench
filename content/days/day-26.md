---
{
  "day": 26, "week": 4,
  "title": "Full stack integration: auth, CORS, state, deployment & performance",
  "summary": "Connect React to the secured Spring API, handle auth properly, and reason about web performance and security end to end.",
  "quiz": "react",
  "labs": [
    {"label": "CORS two ways, nginx proxy, bundle analysis", "path": "labs/tripdesk-ui"}
  ],
  "deeper": [
    {"label": "MDN: CORS", "url": "https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS", "kind": "docs"},
    {"label": "OAuth 2.0 for browser-based apps (IETF BCP)", "url": "https://datatracker.ietf.org/doc/html/draft-ietf-oauth-browser-based-apps", "kind": "docs"},
    {"label": "web.dev: Core Web Vitals", "url": "https://web.dev/articles/vitals", "kind": "article"},
    {"label": "OWASP XSS prevention cheat sheet", "url": "https://cheatsheetseries.owasp.org/cheatsheets/Cross_Site_Scripting_Prevention_Cheat_Sheet.html", "kind": "article"}
  ],
  "tasks": [
    { "title": "Lab: OIDC login in the SPA (Authorization Code + PKCE), call TripDesk with a bearer token", "track": "react", "type": "hands-on", "minutes": 60 },
    { "title": "CORS, cookies vs tokens, XSS/CSRF, CSP: configure and verify on both sides", "track": "react", "type": "learn", "minutes": 35 },
    { "title": "Web performance: Core Web Vitals, code splitting, caching headers, image strategy; run Lighthouse", "track": "react", "type": "hands-on", "minutes": 40 },
    { "title": "Serve the UI from S3+CloudFront (or nginx container) and proxy /api to TripDesk", "track": "devops", "type": "hands-on", "minutes": 40 }
  ]
}
---
## Auth in a SPA: the safe default
- Use **Authorization Code + PKCE** with an IdP (Keycloak, Auth0, Cognito). Never embed client secrets in a SPA; the implicit flow is deprecated.
- Where to keep tokens? Trade-off: memory (safest from XSS persistence, lost on refresh → silent re-auth), `localStorage` (XSS-readable), **HttpOnly Secure SameSite cookie** (not readable by JS; needs CSRF protection). A BFF (backend-for-frontend) that holds tokens server-side is the most robust answer for sensitive apps.
- Short-lived access tokens + refresh rotation; log out = clear client state + revoke at IdP.

## CORS demystified
Browser enforces the same-origin policy; the **server** opts specific origins in. Preflight (`OPTIONS`) happens for non-simple requests (custom headers like `Authorization`, JSON content type).
```java
@Bean
CorsConfigurationSource cors() {
    var c = new CorsConfiguration();
    c.setAllowedOrigins(List.of("https://app.tripdesk.example"));      // never "*" with credentials
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
    c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    c.setMaxAge(Duration.ofHours(1));
    var s = new UrlBasedCorsConfigurationSource(); s.registerCorsConfiguration("/api/**", c); return s;
}
// then: http.cors(Customizer.withDefaults())
```
Experiment: run the UI on :5173 and the API on :8080 without CORS and read the browser console error; fix it two ways: (a) CORS config, (b) Vite dev proxy (`server.proxy['/api']`). Which is closer to production behind one domain?

## Threats to name
| Threat | Mitigation |
|---|---|
| **XSS** | React escapes by default; avoid `dangerouslySetInnerHTML`; CSP; sanitise rich text |
| **CSRF** | SameSite cookies + CSRF tokens (cookie auth); not needed for bearer headers |
| **Clickjacking** | `frame-ancestors` CSP / `X-Frame-Options` |
| **Token theft** | short TTL, HttpOnly cookies, BFF |
| **Dependency vulns** | `npm audit`, Dependabot, lockfile, review new deps |

## Performance checklist
- Measure first: Lighthouse, Web Vitals (**LCP**, **INP**, **CLS**), React Profiler.
- Ship less JS: route-level `React.lazy` + `Suspense`, tree-shaking, analyse bundle (`vite-bundle-visualizer`).
- Cache: hashed filenames + `Cache-Control: public, max-age=31536000, immutable`; `index.html` is `no-cache`.
- Compress (brotli), serve via CDN, use modern image formats, lazy-load below the fold.
- Lists: virtualise long lists; avoid re-render storms with proper state placement.

## Lab: serve the UI + proxy the API
```nginx
# nginx.conf
server {
  listen 80;
  root /usr/share/nginx/html;
  location / { try_files $uri /index.html; }                # SPA fallback
  location /api/ { proxy_pass http://tripdesk:80; }          # in k8s: the Service name
  location /assets/ { add_header Cache-Control "public, max-age=31536000, immutable"; }
}
```
```dockerfile
FROM node:22-alpine AS build
WORKDIR /ui
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:1.27-alpine
COPY --from=build /ui/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
```
Add it to compose/Kubernetes, hit `/` and `/api/trips` through one origin (no CORS needed!), and confirm cache headers with `curl -I`.

## Be able to say (2 minutes)
"Walk me through what happens from clicking *Book* in the UI to a row in the database and a confirmation email." Include: validation, auth header, gateway/LB, controller, transaction, outbox, Kafka, consumer, email provider, UI update (optimistic vs confirmed), error paths and idempotency.
