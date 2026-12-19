# Phase 5: Pipeline - requirements

**Goal:** every change passes the same checks, a bad one is stopped, and everyone can see by which check.

| # | Check | Tools | Stops when |
|---|---|---|---|
| 1 | Build | Maven, Spotless, Checkstyle, ArchUnit | Format, size or structure rules are broken |
| 2 | Tests | JUnit, Testcontainers | A test fails, also one on real MySQL |
| 3 | Security | Semgrep, Gitleaks, OSV-Scanner, zizmor | The code has a known kind of hole, a secret, a library with a known problem, or an unsafe workflow |
| 4 | Infrastructure | Terraform, Trivy, promtool | Terraform is invalid or unsafe, or an alarm does not ring |
| 5 | Image | Trivy | The image has a high or critical problem that can be fixed |
| 6 | End to end | `scripts/e2e.sh` | The real image fails a scenario |

## The checks

- **R1** One script runs all of them, the same on a laptop and on GitHub. It needs only Docker.
- **R2** At the end it shows one line for each check: passed, stopped or not run. If one is stopped, the script fails.
- **R3** A check that cannot run counts as stopped, never as passed.
- **R4** Checks that only read files run at the same time. Those that start MySQL run alone, or they disturb each other.
- **R5** The image that is scanned is the one tested end to end. The result names its digest.
- **R6** Every tool and every GitHub action has a fixed version.
- **R7** An exception names the finding, the reason and an end date. After that date the check stops again.
  The keys of the demo are no exception: they are public on purpose, and listed by name.

## On GitHub

- **R8** Every push and pull request runs the script. `main` takes only a change that passed.
- **R9** No keys are stored there, and a run may only read the code.
- **R10** The release is written but switched off: it needs an approval, takes the tested image by its digest, and gets a
  login for AWS that ends after the run.

## The bad changes

- **R11** A second script makes a bad change on a copy and shows which check stops it:
  SQL injection, a key in the code, and an endpoint that nobody protected.
- **R12** One pull request on GitHub with the SQL injection stays open and red, for everybody to see.

## Accepted for now

- The scanners load the newest rules and known problems on each run. So a change that passed today can be stopped tomorrow.
- The release is not shown live, because nothing runs in a cloud. Phase 7 explains it, with the way back to the old version.
- No scan of the running app from outside (OWASP ZAP). The API has three endpoints, and our own tests attack each one.
- No SonarQube and no Qodana: both need an account. The two Qodana files are removed.
- `scripts/crash.sh` stays outside. It also builds an old version, and takes longer than it helps on every change.
