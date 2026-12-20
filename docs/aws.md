# What the app would need on AWS

**Nothing on this page exists.** No cloud account is used and nothing is paid. The plan is written as code in
[`infra/`](../infra/main.tf), and the pipeline plans it against a simulated AWS on every change.
The result, 31 parts, can be read in [`aws-plan.txt`](aws-plan.txt).

## The way of a message

```mermaid
flowchart TB
  P[Payment system] -->|HTTPS + key| L
  O5[Opera 5.6] -->|HTTPS + key| L
  OC[Opera Cloud] <-->|one open connection| A1
  subgraph AWS
    L[Load balancer] --> A1[Copy 1 of the app<br>listens to Opera Cloud]
    L --> A2[Copy 2 of the app<br>ready to take over]
    A1 --> D[(Database)]
    A2 --> D
    S[Secret store] -.-> A1
    S -.-> A2
  end
  A1 -->|payments| OC
  A2 -->|payments| O5
```

**Why two copies?** A copy is the same app, started twice. They are like two people at one reception desk with one guest
book: if one is ill, the other one goes on, and when it is busy, they share the work.

| | Copy 1 | Copy 2 |
|---|---|---|
| Takes payments | Yes | Yes |
| Sends payments to Opera | Yes | Yes |
| Listens to Opera Cloud | **Yes** | No, it waits for its turn |

Both have the listener inside, but Oracle allows only one connection at a time. So they agree through a note in the
database: "copy 1 is listening". Copy 1 renews the note every few seconds. If it dies, the note runs out after 30 seconds,
and copy 2 takes over at the last saved booking. `scripts/crash.sh takeover` tries exactly that.

| Part | What it does | Name on AWS |
|---|---|---|
| Copies of the app | Run our Docker image. Nobody looks after a server | ECS Fargate |
| Load balancer | The one public door. Takes only HTTPS and shares the calls among the copies | ALB |
| Database | Holds bookings and payments. Only the app can reach it | RDS for MySQL |
| Secret store | Holds the passwords, the hotels and the fingerprints of the keys | Secrets Manager, Parameter Store |
| Image store | Holds every released version | ECR |
| Logs | What we see on the console in the demo | CloudWatch |

## From code to AWS

```mermaid
flowchart TB
  C[A change] --> K{Six checks}
  K -->|one is red| X[Stopped]
  K -->|all green| I[The tested image]
  I --> H{A person says yes}
  H --> R[New copies start<br>beside the old ones]
  R -->|healthy| N[Old copies stop]
  R -->|not healthy| B[The old version stays]
```

1. **Check:** the six checks run on every change. The last one uses the finished Docker image.
2. **Approve:** a person releases it on GitHub. No key for AWS is stored there: GitHub gets a login that ends after the run.
3. **Release:** exactly the tested image goes out, found by its fingerprint and not by its name.
4. **Go back:** if the new copies are not healthy, AWS keeps the old version, and the release turns red.

This release is written and switched off.

## More load

```mermaid
flowchart LR
  Q[2 copies] -->|processors busier than 50 %| W[up to 6 copies]
  W -->|quiet again| Q
```

- **Grows:** taking payments and sending them to Opera. Every copy can do both, and they never take the same payment.
- **Does not grow:** the connection to Opera Cloud. Oracle allows one at a time for an app and a hotel chain, so one copy listens
  and another takes over within a minute.
- **The limit is the database.** All copies share one. Each copy holds at most 5 connections, so six copies need 30, and
  60 for the minutes of a release, when old and new ones run together. The smallest database allows about 80.

**Tried on a laptop:** `scripts/load.sh` sends 2,000 payments to six copies, every fifth one twice at the same moment.
None was lost and none was on a bill twice. It shows that the copies work together. It says nothing about the speed on AWS.

## What it would cost

| For a month in Frankfurt, before tax | |
|---|---|
| Two copies of the app (Fargate) | $20.72 |
| Load balancer | $19.71 |
| Database with 20 GB | $16.61 |
| Four public addresses | $14.60 |
| One managed password | $0.40 |
| **Together, about $0.10 an hour** | **$72.04** |
| With six copies all the time | $128.09 |

Traffic, logs ($0.63 for each GB) and the image store ($0.10 for each GB) come on top and are small here.
Calculated from [AWS's public price list](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/index.json)
of 10 December 2026, with 730 hours.

## What a real system adds

| Here | In a real system | Why |
|---|---|---|
| The app has public addresses, closed by a firewall | A private network | One mistake in the firewall must not open the app |
| One database | A second one in another building | One broken database must not stop the hotel |
| The app uses the main user of the database | One user to change tables, one with fewer rights for the app | A hole in the app does less harm |
| Alarms turn a page red | Alarms reach the person on duty | Nobody looks at a page at night |
| Opera is simulated | A login to Opera Cloud, renewed every hour | The real one asks for it |
| Bookings end in our database | They go on to the payment system | That is where the guest pays |
| A firewall by address | A web firewall that also limits the calls | Somebody may try many keys |

## The same on Oracle's cloud (OCI)

| Job | AWS | OCI | Free on OCI |
|---|---|---|---|
| Copies of the app | ECS Fargate | Kubernetes or small servers | 2 Arm processors and 12 GB of memory |
| Database | RDS for MySQL | MySQL HeatWave | One, with 50 GB |
| Load balancer | ALB | Flexible Load Balancer | One, 10 Mbps |
| Secrets | Secrets Manager | Vault | 150 secrets |
| Logs | CloudWatch | Logging | 10 GB a month |

The app itself would not change: it is a Docker image with a MySQL database. The Terraform would be written again.
The catch of the free servers: Oracle may take them back when they are idle for 7 days.
Read on 19 December 2026 in [Oracle's list of free services](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm).

## How sure are we?

- **Proven:** the app, the image and two copies under load, on a laptop. The plan is valid, and a scanner looks for open doors.
- **Not proven:** that the real AWS accepts the plan. A simulated AWS finds our mistakes, not all of its own rules.

## If somebody creates it one day

It costs money from the first hour. In short, from the folder `infra`:

1. Write the hotels and callers into the Parameter Store as `/starter/settings`, as a `SecureString`.
   The form is the one of `SPRING_APPLICATION_JSON` in [`docker-compose.yml`](../docker-compose.yml).
   Write the login for Opera 5.6 as `/starter/ows-user` and `/starter/ows-password`, in the same way.
2. Create the image store first (`-target=aws_ecr_repository.app`) and push the first image, built for `linux/amd64`.
3. Read `terraform plan`, then create the rest, and add the two records it prints to the domain.
4. Switch on the release, as the comment in [`pipeline.yml`](../.github/workflows/pipeline.yml) says.
5. Afterwards: `terraform destroy`.
