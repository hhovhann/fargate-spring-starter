# Infrastructure on AWS and OCI

> Backlog note: input for phase 7 of the [roadmap](../roadmap.md). Not agreed yet.

**Goal:** the same image runs on both clouds, created and removed with one command each.

| Job | AWS (`infra/aws`) | OCI (`infra/oci`) |
|---|---|---|
| Run 2-4 copies | ECS Fargate | Kubernetes (OKE) on 2 free Arm VMs |
| Database | RDS MySQL 8.4 | MySQL HeatWave, newest version only |
| Load balancer | ALB | Flexible Load Balancer |
| Images | ECR | Container Registry |
| Secrets | Secrets Manager | Vault |
| Logs, CPU metric | CloudWatch | Logging, Monitoring |

## Requirements

- **I-1** HTTPS only. Plain HTTP is redirected.
- **I-2** The database is reachable only from the app, over verified TLS, with a user that has only the rights it needs.
- **I-3** The app scales from 2 to 4 copies under load, and back.
- **I-4** Only one copy listens to Opera Cloud, however many are running (B-1).
- **I-5** One Arm image runs on both clouds.
- **I-6** The plan and the cost are shown and approved before anything is created.
- **I-7** `terraform destroy` removes everything that costs money. A check afterwards proves it.
- **I-8** Fake Operas run next to the app and are not reachable from the internet.

## Load, shown on the laptop

- One script sends many payments at once to two copies of the app, and counts: none lost, none doubled, and how many a second.
- It proves that the design works with several copies. It says nothing about the speed on AWS, and the demo says that.
- For AWS we explain how it grows from 2 to 4 copies, and what does not grow with it: one listener and one database.

## Cost (December 2026, before tax)

| | Per hour | 4-hour session | Left on for a month |
|---|---|---|---|
| AWS, Frankfurt | about $0.10 | about $0.40 | about $72 |
| OCI, free limits | $0 | $0 | $0 |

AWS is calculated from its public price list for the current design. The fake Operas, CloudFront and WAF are not included yet. OCI stays free only inside its limits and on an account that is not upgraded.

## To confirm before building

- The release waits for an approval in the GitHub environment `production`. AWS then sees another name for it, so the
  deploy role has to trust `repo:OWNER/REPO:environment:production` and not the branch.
- The app now needs `OHIP_URL` and `OHIP_CHAIN` to start. The Terraform task definition does not set them yet.
- OCI's free Arm VMs work as Kubernetes nodes.
- The app passes its tests on the newest MySQL version as well as 8.4.
- How to get HTTPS on OCI without buying a domain. On AWS, CloudFront provides it.

## Different in production

Private subnets, a standby database, shared Terraform state, separate accounts for test and production, and alarms that reach a person.
