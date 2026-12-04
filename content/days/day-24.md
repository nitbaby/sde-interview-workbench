---
{
  "day": 24,
  "week": 4,
  "title": "AWS essentials for backend engineers",
  "summary": "The services interviewers expect you to design with, and the security/cost/availability reasoning behind them.",
  "quiz": "aws",
  "deeper": [
    {"label": "AWS Well-Architected Framework", "url": "https://aws.amazon.com/architecture/well-architected/", "kind": "docs"},
    {"label": "IAM security best practices", "url": "https://docs.aws.amazon.com/IAM/latest/UserGuide/best-practices.html", "kind": "docs"},
    {"label": "Amazon VPC: what is Amazon VPC?", "url": "https://docs.aws.amazon.com/vpc/latest/userguide/what-is-amazon-vpc.html", "kind": "docs"},
    {"label": "Amazon SQS developer guide", "url": "https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/welcome.html", "kind": "docs"},
    {"label": "LocalStack documentation", "url": "https://docs.localstack.cloud/", "kind": "tool"}
  ],
  "tasks": [
    { "title": "Core: IAM (roles, policies), VPC (subnets, SG vs NACL, NAT), EC2, ELB/ALB, Route 53, Auto Scaling", "track": "aws", "type": "learn", "minutes": 50 },
    { "title": "Data & integration: S3, RDS/Aurora, DynamoDB, ElastiCache, SQS/SNS/EventBridge, Lambda, API Gateway", "track": "aws", "type": "learn", "minutes": 45 },
    { "title": "Lab: LocalStack or free-tier: S3 + SQS + Lambda wired to the TripDesk 'booking created' event", "track": "aws", "type": "hands-on", "minutes": 50, "links": [{ "label": "LocalStack", "url": "https://docs.localstack.cloud/" }] },
    { "title": "Draw the reference architecture for TripDesk on AWS (EKS or ECS Fargate) with Well-Architected trade-offs", "track": "aws", "type": "hands-on", "minutes": 30 }
  ]
}
---
## Know these cold
| Area | Key ideas |
|---|---|
| **IAM** | least privilege; **roles** (assumed, temporary creds) over long-lived keys; identity vs resource policies; explicit deny wins; IRSA / Pod Identity for pods |
| **VPC** | public vs private subnets across ≥2 AZs; IGW for public; **NAT** for private egress; **Security groups** = stateful, instance-level allow-only; **NACLs** = stateless, subnet-level |
| **Compute** | EC2 (control), ECS/Fargate (containers, less ops), EKS (Kubernetes), Lambda (event-driven, cold starts, 15-min max) |
| **Load balancing** | ALB (L7, path/host routing), NLB (L4, static IP, extreme perf) |
| **Storage** | S3 classes + lifecycle, versioning, presigned URLs, 11 nines durability; EBS (block), EFS (shared FS) |
| **Databases** | RDS/Aurora (Multi-AZ = HA; read replicas = scale reads), DynamoDB (partition key design, GSIs, on-demand vs provisioned), ElastiCache (Redis) |
| **Messaging** | SQS (queue; standard vs FIFO; visibility timeout; DLQ), SNS (pub/sub fan-out), EventBridge (event bus, rules), Kinesis/MSK (streams) |
| **Observability** | CloudWatch metrics/logs/alarms, X-Ray/OTel, CloudTrail (audit API calls) |
| **Secrets/Keys** | Secrets Manager, Parameter Store, KMS envelope encryption |

## HA and DR vocabulary
- **High availability**: Multi-AZ, no single point of failure, health-checked auto scaling.
- **DR** strategies by RTO/RPO: backup & restore → pilot light → warm standby → multi-site active/active.
- **Well-Architected pillars**: operational excellence, security, reliability, performance efficiency, cost optimisation, sustainability.

## Lab: event-driven plumbing with LocalStack
```bash
docker run -d --name localstack -p 4566:4566 localstack/localstack
alias awsl='aws --endpoint-url=http://localhost:4566 --region us-east-1'
awsl s3 mb s3://tripdesk-exports
awsl sqs create-queue --queue-name bookings-dlq
awsl sqs create-queue --queue-name bookings \
  --attributes '{"RedrivePolicy":"{\"deadLetterTargetArn\":\"arn:aws:sqs:us-east-1:000000000000:bookings-dlq\",\"maxReceiveCount\":\"3\"}","VisibilityTimeout":"30"}'
awsl sqs send-message --queue-url http://localhost:4566/000000000000/bookings --message-body '{"bookingId":42}'
awsl sqs receive-message --queue-url http://localhost:4566/000000000000/bookings
```
1. Receive a message and **don't delete it**; wait for the visibility timeout; see it return. After 3 receives it moves to the DLQ. Confirm.
2. Add Spring Cloud AWS (`@SqsListener`) to TripDesk and consume the queue.
3. Upload a booking export to S3 and generate a **presigned URL**. Why is that better than proxying the file through your service?

## Senior-level questions
- "Lambda or containers for this?" → traffic shape, duration, cold starts, cost at steady load, ops burden, VPC/DB connection limits (use RDS Proxy).
- "How do you give a pod access to S3?" → IAM role via IRSA/Pod Identity, never keys in env vars.
- "S3 event → process images; how to make it reliable?" → S3 → SQS (with DLQ) → workers; idempotent processing; at-least-once.
- "Cut the bill 30%?" → right-size, Savings Plans/Spot for stateless, S3 lifecycle, delete idle resources, NAT gateway traffic (VPC endpoints), tagging + Cost Explorer.
- "Multi-AZ vs read replica?" → HA failover vs read scaling.
