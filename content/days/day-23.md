---
{
  "day": 23,
  "week": 4,
  "title": "Deploy TripDesk to Kubernetes: config, scaling, Helm & CI/CD",
  "summary": "Ship the capstone on your local cluster with real config, autoscaling and a pipeline that builds and deploys it.",
  "quiz": "devops",
  "labs": [
    {"label": "Deployment, HPA, kustomize, CI example", "path": "labs/tripdesk/k8s"},
    {"label": "CI pipeline example", "path": "labs/tripdesk/ci-example"}
  ],
  "deeper": [
    {"label": "Kubernetes: Deployments", "url": "https://kubernetes.io/docs/concepts/workloads/controllers/deployment/", "kind": "docs"},
    {"label": "HPA walkthrough", "url": "https://kubernetes.io/docs/tasks/run-application/horizontal-pod-autoscale-walkthrough/", "kind": "docs"},
    {"label": "Helm documentation", "url": "https://helm.sh/docs/", "kind": "docs"},
    {"label": "Argo CD documentation", "url": "https://argo-cd.readthedocs.io/en/stable/", "kind": "docs"},
    {"label": "GitHub Actions documentation", "url": "https://docs.github.com/en/actions", "kind": "docs"}
  ],
  "tasks": [
    { "title": "Lab: write Deployment, Service, ConfigMap, Secret, Ingress manifests for TripDesk; load the image into kind", "track": "devops", "type": "hands-on", "minutes": 60 },
    { "title": "Lab: HPA + load test; do a rolling update and rollback with zero failed requests", "track": "devops", "type": "hands-on", "minutes": 45 },
    { "title": "Helm basics and Kustomize overlays; GitOps with Argo CD concepts", "track": "devops", "type": "learn", "minutes": 30 },
    { "title": "CI/CD: write a GitHub Actions pipeline (test, build image, scan, push); discuss deployment strategies", "track": "devops", "type": "hands-on", "minutes": 40 }
  ]
}
---
## Lab: manifests
```yaml
# k8s/tripdesk.yaml
apiVersion: v1
kind: ConfigMap
metadata: { name: tripdesk-config }
data:
  TRIPDESK_REGION: eu-west-1
---
apiVersion: v1
kind: Secret
metadata: { name: tripdesk-secret }
stringData:
  SPRING_DATASOURCE_PASSWORD: pw          # demo only; use External Secrets/Vault/AWS Secrets Manager for real
---
apiVersion: apps/v1
kind: Deployment
metadata: { name: tripdesk }
spec:
  replicas: 3
  selector: { matchLabels: { app: tripdesk } }
  strategy: { rollingUpdate: { maxSurge: 1, maxUnavailable: 0 } }
  template:
    metadata: { labels: { app: tripdesk } }
    spec:
      terminationGracePeriodSeconds: 30
      containers:
        - name: api
          image: tripdesk:0.2
          imagePullPolicy: IfNotPresent
          ports: [{ containerPort: 8080 }]
          envFrom:
            - configMapRef: { name: tripdesk-config }
            - secretRef: { name: tripdesk-secret }
          resources: { requests: { cpu: 250m, memory: 512Mi }, limits: { memory: 512Mi } }
          readinessProbe: { httpGet: { path: /actuator/health/readiness, port: 8080 }, periodSeconds: 5 }
          livenessProbe:  { httpGet: { path: /actuator/health/liveness,  port: 8080 }, periodSeconds: 10 }
          lifecycle: { preStop: { exec: { command: ["sleep", "5"] } } }     # let the endpoint removal propagate
---
apiVersion: v1
kind: Service
metadata: { name: tripdesk }
spec:
  selector: { app: tripdesk }
  ports: [{ port: 80, targetPort: 8080 }]
---
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata: { name: tripdesk }
spec:
  scaleTargetRef: { apiVersion: apps/v1, kind: Deployment, name: tripdesk }
  minReplicas: 3
  maxReplicas: 8
  metrics: [{ type: Resource, resource: { name: cpu, target: { type: Utilization, averageUtilization: 60 } } }]
```
```bash
kind load docker-image tripdesk:0.2 --name tripdesk
kubectl apply -f k8s/tripdesk.yaml
kubectl port-forward svc/tripdesk 8080:80
```
**Zero-downtime check**: run `hey -z 60s -c 20 http://localhost:8080/api/trips` (via an ingress or NodePort so it spans pods) while you `kubectl set image deployment/tripdesk api=tripdesk:0.3`. Count non-2xx. If any: add `preStop`, check readiness and graceful shutdown (`server.shutdown=graceful`).

**HPA**: install metrics-server (kind needs `--kubelet-insecure-tls`), generate load, `kubectl get hpa -w`. Explain why HPA needs CPU **requests**.

## Helm and GitOps in 5 lines
- **Helm** = templated, versioned packages (`helm create tripdesk`; `values.yaml` per env; `helm upgrade --install`, `helm rollback`).
- **Kustomize** = patch overlays without templates (`base/`, `overlays/prod`).
- **GitOps (Argo CD/Flux)**: Git is the source of truth; an in-cluster controller syncs and self-heals drift; deploy = merge a PR. Great audit trail and rollback.

## CI/CD pipeline
```yaml
# .github/workflows/ci.yml (in the TripDesk repo)
name: ci
on: { push: { branches: [main] }, pull_request: {} }
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: 21, cache: maven }
      - run: ./mvnw -B verify                       # unit + Testcontainers tests
      - uses: docker/build-push-action@v6
        with: { context: ., push: false, tags: tripdesk:${{ github.sha }} }
      - uses: aquasecurity/trivy-action@0.28.0
        with: { image-ref: "tripdesk:${{ github.sha }}", severity: "CRITICAL,HIGH", exit-code: "1" }
```
**Deployment strategies**: rolling (default, simple) · blue/green (instant switch + rollback, double capacity) · canary (1% → 10% → 100% with automated metric analysis) · feature flags decouple deploy from release. Be ready to say which you'd use for a payments change vs a UI tweak, and what signal triggers a rollback.
