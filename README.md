# fargate-spring-starter

An empty Spring Boot service on AWS, built the way a real migration would start:
Java 25, Spring Boot 4, MySQL with Flyway, Docker, Terraform, ECS Fargate behind a load balancer,
autoscaling, and GitHub Actions with no stored AWS keys.

```
 Internet ──> ALB (port 80) ──> ECS Fargate: 2-4 tasks ──> RDS MySQL 8.4
                                    ^                          (password in Secrets Manager)
 GitHub push ──> CI: build + test ──> Deploy: image -> ECR -> new task definition -> rolling update
```

| Endpoint | Shows |
|---|---|
| `POST /api/inbound/json` | A partner sends a JSON message: saved first, 202 back, forwarded to the next system |
| `POST /api/inbound/xml` | Same for a SOAP/XML envelope, with a SOAP acknowledgement back |
| `GET /api/hello` | Which task answered: refresh and the task name changes |
| `POST /api/notes`, `GET /api/notes` | The app writes to and reads from the database |
| `GET /api/work?ms=300` | Burns CPU, so autoscaling adds tasks under load |
| `GET /actuator/health/readiness` | What the load balancer checks |

## 1. Run locally (10 min)

Needs Java 25, Maven, Docker.

```bash
docker compose up -d
OUTBOUND_URL=http://localhost:8089/partner/ack mvn spring-boot:run   # WireMock stub = "next system"
curl localhost:8080/api/hello
curl -X POST localhost:8080/api/inbound/json -H 'Content-Type: application/json' -d @samples/event.json
curl -X POST localhost:8080/api/inbound/xml  -H 'Content-Type: text/xml' -d @samples/event.xml
curl -X POST localhost:8080/api/notes -H 'Content-Type: application/json' -d '{"text":"hi"}'
curl localhost:8080/api/notes
mvn verify            # tests on a real MySQL in Docker
```

## 2. Deploy to AWS (30-40 min, first time)

Needs Terraform, AWS CLI logged in (`aws sts get-caller-identity`).

```bash
cd infra
# a) Registry first, so there is somewhere to push the first image
terraform init
terraform apply -target=aws_ecr_repository.app -var github_repo=YOUR_USER/fargate-spring-starter

# b) First image by hand (on an M-series Mac, build for x86)
REPO=$(terraform output -raw ecr_repository)
aws ecr get-login-password | docker login --username AWS --password-stdin ${REPO%/*}
docker build --platform linux/amd64 -t $REPO:v1 ..
docker push $REPO:v1

# c) Everything else (RDS takes ~10 min)
terraform apply -var github_repo=YOUR_USER/fargate-spring-starter -var image_tag=v1
curl $(terraform output -raw url)/api/hello
```

## 3. Connect GitHub (5 min)

Push the repo (private is fine). In the repo settings, under Variables, add:
`AWS_REGION` = `eu-central-1` and `AWS_DEPLOY_ROLE_ARN` = `terraform output -raw deploy_role_arn`.

Now every push to `main` runs **ci** (tests, Terraform checks) and, if green, **deploy**
(builds the image, pushes it, rolls it out, waits until healthy; a bad release rolls back by itself).

## 4. Video script (5-7 min)

1. The diagram above, 20 seconds.
2. `mvn verify` locally: tests pass on real MySQL.
3. Change the message in `/hello`, push, show the two GitHub Actions running.
4. Refresh `/api/hello`: the new version answers, and the task name alternates between 2 tasks.
5. Send `samples/event.json` and `samples/event.xml`: saved, acknowledged, logged in CloudWatch.
6. `./scripts/watch.sh` in one terminal, `./scripts/load.sh <url>` in another: tasks go 2 -> 3 -> 4,
   then back to 2 a few minutes after the load stops.
7. One slide from `docs/next-steps.md`: how a real system would move onto this, slice by slice.

## 5. Cost and clean-up

Roughly $1.50-2 a day while running (ALB, small RDS, 2 small tasks, public IPs). No NAT gateway.
**After recording:** `terraform destroy -var github_repo=YOUR_USER/fargate-spring-starter`.

## Choices kept simple on purpose

| Choice | Why | In production instead |
|---|---|---|
| Public subnets, tasks with public IP | No NAT gateway (~$35/month) | Private subnets + NAT or VPC endpoints |
| HTTP on port 80 | No domain or certificate needed | HTTPS with ACM certificate, WAF |
| Local Terraform state | One person, one demo | S3 state with locking |
| Single RDS instance | Cheapest | Multi-AZ or Aurora |

## Not checked yet

The files were written and syntax-checked, but not built: first `mvn verify` on your machine is the
check. Most likely fixes if something fails: the Spring Boot version in `pom.xml` (use the latest 4.0.x),
or the Testcontainers MySQL import (`org.testcontainers.mysql.MySQLContainer` is the 2.x name).
