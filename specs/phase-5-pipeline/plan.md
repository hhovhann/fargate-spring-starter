# Phase 5: Pipeline - plan

1. **Script:** `scripts/check.sh` with one function for each check, the summary at the end, and fixed versions in one place.
2. **Build rules:** Checkstyle for the size and number of parameters of a method.
3. **Scanners:** add them one at a time. Fix what they find, or write an exception with an end date.
   Tried already: Semgrep finds SQL injection through `JdbcClient`, and has no false alarm on our code.
4. **Bad changes:** `scripts/bad-change.sh` makes each one on a copy and runs the check that has to stop it.
5. **GitHub:** one workflow that calls the script, and the release, switched off. Remove Qodana.
6. **First push:** only after a person said yes. Then the rule for `main`, and the two pull requests.

Not touched: the app itself, unless a check finds a real problem. Terraform is only checked, its findings belong to phase 7.
