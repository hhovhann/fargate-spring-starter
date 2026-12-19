# fargate-spring-starter

A small service between hotel systems and a payment system, with its full delivery cycle:
specs, tests, security checks, a Docker image and infrastructure as code.

```
 Opera Cloud (OHIP) --events--> app --> console
 Opera 5.6 (OXI) -----XML-----> app --> console
```

Opera is simulated, and nothing has to run in a cloud. What comes next is in
[specs/roadmap.md](specs/roadmap.md).

## 1. Run the demo

Needs only Docker.

```bash
docker compose up --build
```

Bookings from the fake Opera Cloud appear on the console every few seconds. In a second terminal,
send one the way Opera 5.6 does:

```bash
curl -i -H 'Content-Type: text/xml' --data-binary @samples/booking-onprem.xml \
  http://localhost:8080/opera/onprem/bookings
```

```
IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001
IN   OXI   event=NEW_RESERVATION    hotel=DEMO2 reservation=R-2001
```

Stop it with `docker compose down -v`.

**Tests:** `mvn verify` needs Java 25, Maven and Docker. Format the code with `mvn spotless:apply`.

| Folder | What is in it |
|---|---|
| `specs/` | What we build and why. Start here |
| `app/` | The service: `core`, `application` and one adapter for each outside system |
| `fake-opera/` | The stand-in for Opera Cloud |
| `infra/` | Terraform for AWS |

> Sections 2 to 4 explain the steps on AWS. They cost money and are not part of the demo.
> They still describe the first version of the app and are updated in phase 6.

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

## 4. Cost and clean-up

Roughly $1.50-2 a day while running (ALB, small RDS, 2 small tasks, public IPs). No NAT gateway.
**After recording:** `terraform destroy -var github_repo=YOUR_USER/fargate-spring-starter`.

## Choices kept simple on purpose

| Choice | Why | In production instead |
|---|---|---|
| Public subnets, tasks with public IP | No NAT gateway (~$35/month) | Private subnets + NAT or VPC endpoints |
| HTTP on port 80 | No domain or certificate needed | HTTPS with ACM certificate, WAF |
| Local Terraform state | One person, one demo | S3 state with locking |
| Single RDS instance | Cheapest | Multi-AZ or Aurora |
