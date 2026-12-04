---
{
  "day": 22, "week": 4,
  "title": "Kubernetes fundamentals",
  "summary": "Understand the control plane, core objects and what happens on kubectl apply. Deploy something real on a local cluster.",
  "quiz": "devops",
  "labs": [
    {"label": "Kubernetes manifests (k8s/)", "path": "labs/tripdesk/k8s"}
  ],
  "deeper": [
    {"label": "Kubernetes components", "url": "https://kubernetes.io/docs/concepts/overview/components/", "kind": "docs"},
    {"label": "Kubernetes Basics tutorial", "url": "https://kubernetes.io/docs/tutorials/kubernetes-basics/", "kind": "course"},
    {"label": "Liveness, readiness and startup probes", "url": "https://kubernetes.io/docs/tasks/configure-pod-container/configure-liveness-readiness-startup-probes/", "kind": "docs"},
    {"label": "kind: Kubernetes in Docker", "url": "https://kind.sigs.k8s.io/", "kind": "tool"}
  ],
  "tasks": [
    { "title": "Architecture: API server, etcd, scheduler, controllers, kubelet, kube-proxy; reconciliation loop", "track": "devops", "type": "learn", "minutes": 40 },
    { "title": "Core objects: Pod, ReplicaSet, Deployment, Service, Ingress, ConfigMap, Secret, probes, resources", "track": "devops", "type": "learn", "minutes": 35 },
    { "title": "Lab: create a kind cluster, deploy a sample app, expose it, break it and watch self-healing", "track": "devops", "type": "hands-on", "minutes": 55, "links": [{ "label": "kind", "url": "https://kind.sigs.k8s.io/" }] },
    { "title": "DSA maintenance: 2 problems of your choice (one weak pattern)", "track": "dsa", "type": "practice", "minutes": 45 }
  ]
}
---
## Mental model
Kubernetes is a **declarative reconciliation system**: you describe desired state in the API server (stored in **etcd**); controllers continuously compare actual vs desired and act. `kubectl apply` → API server (authN/authZ/admission) → etcd → scheduler assigns a node → kubelet runs containers via the runtime.

| Object | Purpose | Interview note |
|---|---|---|
| Pod | one or more co-scheduled containers sharing network/volumes | ephemeral; never rely on its IP |
| Deployment | manages ReplicaSets, rolling updates, rollback | stateless workloads |
| StatefulSet | stable identity + storage | databases, Kafka |
| DaemonSet | one pod per node | log/metrics agents |
| Job/CronJob | run to completion | batch |
| Service (ClusterIP/NodePort/LoadBalancer) | stable virtual IP + load balancing over pod selectors | kube-proxy/iptables/IPVS |
| Ingress / Gateway API | HTTP routing into the cluster | needs a controller (nginx, ALB) |
| ConfigMap/Secret | config; Secrets are base64, not encrypted by default | enable encryption at rest / external secrets |
| HPA | scale on CPU/metrics | needs resource requests |

## Lab: first cluster
```bash
brew install kind kubectl           # or see kind.sigs.k8s.io
kind create cluster --name tripdesk
kubectl get nodes

kubectl create deployment web --image=nginx:1.27 --replicas=3
kubectl expose deployment web --port=80 --type=ClusterIP
kubectl get pods -o wide
kubectl port-forward svc/web 8081:80 &  curl -I localhost:8081
```
**Self-healing experiment**
```bash
kubectl delete pod -l app=web --wait=false && kubectl get pods -w     # replacements appear
kubectl scale deployment web --replicas=5
kubectl set image deployment/web nginx=nginx:does-not-exist           # bad rollout
kubectl rollout status deployment/web                                  # stuck, but old pods keep serving
kubectl rollout undo deployment/web
```
Questions: why did traffic keep flowing during the failed rollout? (`maxUnavailable`/`maxSurge`, readiness gating.) What does `kubectl describe pod` show for `ImagePullBackOff`?

## Resource requests, limits and probes
```yaml
resources:
  requests: { cpu: 250m, memory: 512Mi }     # used for scheduling and HPA %
  limits:   { memory: 512Mi }                # exceed memory => OOMKilled; CPU limit => throttling
livenessProbe:  { httpGet: { path: /actuator/health/liveness,  port: 8080 }, periodSeconds: 10 }
readinessProbe: { httpGet: { path: /actuator/health/readiness, port: 8080 }, periodSeconds: 5 }
startupProbe:   { httpGet: { path: /actuator/health/liveness,  port: 8080 }, failureThreshold: 30, periodSeconds: 2 }
```
- **Liveness** restarts a stuck container; **readiness** removes it from Service endpoints; **startup** protects slow starters from liveness.
- A DB outage must **not** fail liveness (you'd restart every pod and make it worse).

## Debugging playbook (memorise)
`kubectl get pods` → status? → `describe pod` (events: scheduling, image pull, probe failures) → `logs [--previous]` → `exec`/`debug` → `get events --sort-by=.lastTimestamp` → node pressure (`top`, `describe node`).
| Symptom | Likely cause |
|---|---|
| Pending | insufficient resources, taints, unbound PVC |
| CrashLoopBackOff | app exits; check `logs --previous` |
| ImagePullBackOff | wrong tag, auth |
| OOMKilled (137) | memory limit too low / leak |
| Running but 503 | readiness failing, wrong selector, target port |
