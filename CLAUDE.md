# Working rules for Claude Code in this repo

Goal: a small, clean starter that shows the full delivery cycle, not business logic.

- Plan first: before any change, write the plan in 5-10 lines and wait for "go".
- One change per branch and pull request; CI must be green before merge.
- Every endpoint change comes with a test (Testcontainers, real MySQL).
- Database changes only as new Flyway files (V3__..., never edit old ones).
- Infrastructure only through `infra/` Terraform; run `terraform fmt` and `terraform plan` and show the plan before `apply`.
- Never log message bodies; log ids, sizes, status.
- No AWS keys in code or GitHub; deploys use the OIDC role.
- Keep it cheap: no NAT gateway, smallest sizes, remind me to `terraform destroy` after demos.
