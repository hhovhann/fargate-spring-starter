# Pipeline

> Backlog note: input for phase 5 of the [roadmap](../roadmap.md). Not agreed yet.

**Goal:** no change reaches a cloud unless it passes every gate, and everyone can see which gate stopped it.

| # | Gate | Tools | Stops when |
|---|---|---|---|
| 1 | Build | Maven, Spotless, Checkstyle, ArchUnit | Format, size or architecture rules are broken |
| 2 | Tests | JUnit, Testcontainers | Any unit test or any test on real MySQL fails |
| 3 | Code security | Semgrep, SpotBugs + FindSecBugs, Gitleaks, OSV-Scanner | Injection, a secret or a vulnerable library is found |
| 4 | Infrastructure | Terraform, Trivy | Terraform is invalid or unsafe |
| 5 | Image | Docker, Trivy | The image has a fixable high or critical problem |
| 6 | End to end | Fake Operas, OWASP ZAP | The real image fails a scenario, or ZAP finds a high risk |
| 7 | Release | Approval, health check | Nobody approves, or the new version is unhealthy |

## Requirements

- **L-1** One script runs gates 1-6, the same on a laptop and in the pipeline.
- **L-2** Gates that don't depend on each other run at the same time.
- **L-3** The image is built once. The image tested in gate 6 is the one released, checked by its digest.
- **L-4** A release waits for a person. An unhealthy version is rolled back automatically.
- **L-5** No cloud keys are stored. The pipeline gets a short-lived login for each run.
- **L-6** Tool versions are pinned. An exception needs a reason and an end date in the repo.

Scanners miss things, so injection, XML and access attacks also have our own tests (bookings, payments, API access).

## Demo

1. A good change goes through every gate.
2. A change with SQL injection is stopped by gate 3.
3. An unhealthy version is rolled back by gate 7.

## Open

- **Where it runs:** decided, GitHub Actions in a public repository. Gate 7 is written but switched off.
- **SonarQube Cloud** is optional, because it uploads the code.
- The Qodana files were generated with Java 21 and need a token. Proposal: remove them.
