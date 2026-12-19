# fargate-spring-starter

A small service between hotel systems and a payment system, with its full delivery cycle:
specs, tests, security checks, a Docker image and infrastructure as code.

```
 Opera Cloud (OHIP) --events--> app                app --payment--> Opera Cloud (OHIP)
 Opera 5.6 (OXI) -----XML-----> app                app --payment--> Opera 5.6 (OWS)
                                 ^
 payment system ----payment------+                 every step is printed on the console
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
curl -i -H 'X-Api-Key: demo-key-opera' -H 'Content-Type: text/xml' \
  --data-binary @samples/booking-onprem.xml http://localhost:8080/opera/onprem/bookings
```

Then send a payment for a hotel on Opera Cloud and one for a hotel on Opera 5.6. Send one of them
twice: the guest's bill still gets it once.

```bash
for f in payment-cloud payment-onprem payment-cloud; do
  curl -i -H 'X-Api-Key: demo-key-payments' -H 'Content-Type: application/json' \
    --data-binary @samples/$f.json http://localhost:8080/api/payments
done
```

```
IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001
IN   OXI   event=NEW_RESERVATION    hotel=DEMO2 reservation=R-2001
IN   PAY   payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR
OUT  OHIP  payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR result=POSTED attempt=1
```

Everything is saved before it is confirmed. This shows it:

```bash
curl -H 'X-Api-Key: demo-key-support' http://localhost:8080/api/messages
```

**In the browser:** open <http://localhost:8080/swagger-ui.html>, press **Authorize** and enter a key.

**Who may do what:** each caller has its own key and only the permission it needs. Anything else is
refused and written to the audit log (`AUDIT` on the console).

| Key in the demo | Can |
|---|---|
| `demo-key-opera` | send bookings |
| `demo-key-payments` | send payments |
| `demo-key-support` | read the saved messages |
| `demo-key-monitoring` | read the numbers for the monitoring |

The app knows only the SHA-256 of a key. To make a real one:

```bash
KEY=$(openssl rand -hex 32)                  # for the caller, through a secrets manager
printf %s "$KEY" | openssl dgst -sha256 -r   # for our settings: app.callers.<name>.fingerprint
```

Stop it with `docker compose down -v`.

**Monitoring:** one page shows whether bookings and payments flow. It starts together with the demo:

```bash
docker compose --profile monitoring up --build
```

Open <http://localhost:3000>. Then stop Opera Cloud in a second terminal, watch the page turn red, and start it again:

```bash
docker compose stop fake-opera
docker compose start fake-opera
```

`scripts/outage.sh` does the same by itself and checks that the alarms ring and stop.
Stop everything with `docker compose --profile monitoring down -v`.

**The crash, before and after:** `scripts/crash.sh` kills the app while Opera keeps sending, starts it
again and counts the missing bookings. It does this with the version before the fix (git tag
`before-crash-fix`), with this version, and with two copies where the second one takes over.

**Tests:** `mvn verify` needs Java 25, Maven and Docker. Format the code with `mvn spotless:apply`.
`scripts/e2e.sh` needs only Docker: it starts the real images, sends every sample and checks the console.

## Checks

Every change passes the same six checks, on a laptop and on GitHub. The script needs only Docker, and the
demo has to be stopped first, because the last check uses the same ports.

```bash
scripts/check.sh              # all of them
scripts/check.sh security     # only one
```

| Check | Stops a change when |
|---|---|
| `build` | format, size or structure rules are broken |
| `tests` | a test fails, also one on a real MySQL |
| `security` | there is a known kind of hole, a key in the code, an old library with a known problem, or an unsafe workflow |
| `infrastructure` | Terraform is invalid or unsafe, or an alarm does not ring when it should |
| `image` | the Docker image has a serious problem that can be fixed |
| `e2e` | the real image fails a scenario |

**Do they really stop something?** `scripts/bad-change.sh` makes three bad changes on a copy, SQL injection, a key in
the code and an open endpoint, and shows which check stops each one. `scripts/bad-change.sh all` tries all thirteen.

| Folder | What is in it |
|---|---|
| `specs/` | What we build and why. Start here |
| `app/` | The service: `core`, `application` and one adapter for each outside system |
| `fake-opera/` | The stand-in for both Operas |
| `monitoring/` | The alarms with their tests, and the page |
| `infra/` | Terraform for AWS |

> Sections 2 to 4 explain the steps on AWS. They cost money and are not part of the demo.
> They still describe the first version of the app and are updated in phase 7.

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

Every push to `main` and every pull request runs the checks. The release behind them is switched off. The comment in
`.github/workflows/pipeline.yml` says how to switch it on: it then waits for an approval, releases the tested image,
and AWS goes back to the old version by itself if the new one is unhealthy.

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
