# Tech stack

| Area | Choice | Why |
|---|---|---|
| Language, framework | Java 25, Spring Boot 4 | Current versions, and already working here |
| Database | MySQL 8.4 with Flyway | Runs the same on a laptop, AWS and OCI |
| Opera | Simulated by a small program of our own, following Oracle's public field names | No Oracle access needed |
| Run | Docker Compose | One command |
| Tests | JUnit, Testcontainers with real MySQL | Tests the real thing, not a copy |
| Monitoring | Micrometer, Prometheus, Grafana | Free, runs on a laptop, and the alarms can be tested |
| API page | Swagger UI | Replaces a separate screen |
| Checks | See [pipeline](phase-5-pipeline/requirements.md) | All free |
| Pipeline | One script, called by GitHub Actions in a public repository | Free, easy to record, and the same checks on a laptop. AWS CodeBuild could call the same script |
| Infrastructure | Terraform: AWS first, OCI later | Written and checked, not created |

## Shape of the code

```
core        what a booking and a payment are, and what happens to them
adapters    Opera Cloud, Opera 5.6, web, database
```

Adapters know the core. The core knows no adapter, no Spring and no Opera. A check in the build enforces this.

## Limits

- **$0:** no cloud resources. `terraform plan` is allowed, `terraform apply` is not, unless the mission changes.
- **Private data:** no guest names, contact details, card numbers, keys or whole messages, neither printed nor stored.
  The last four digits of a card may be: PCI DSS allows that.
- **Public repository:** no company, product or customer names, and nothing from internal documents.
- **Coding rules:** `CLAUDE.md`.
