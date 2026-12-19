# Phase 7: Infrastructure to show - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| Compare the settings the app needs with those in the Terraform | R1 | The app would not start on AWS |
| Plan with a simulated AWS, and look at the result | R2, R3, R5, R6 | The plan does not do what the page says |
| The check `infrastructure` with fewer exceptions | R2, R3 | Something is open that should be closed |
| Connect to a database with an unknown certificate | R3 | Somebody could pretend to be the database |
| Search the Terraform and the kept plan for passwords and account numbers | R4, R6 | A secret is public |
| Two copies, many payments at once, some of them twice | R7 | Under load a payment is lost or doubled |

A bad change for R1 and R3 has to be stopped by the pipeline.

## By hand

1. Read the page without knowing AWS. Every word is explained or not needed.
2. Compare each price with its source.

## Done when

- All checks pass, on the laptop and on GitHub.
- A person has read the page and seen the load test.
- Phase 7 is ticked in the roadmap.
