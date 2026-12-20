# Phase 10: The last four digits - plan

1. **Core:** a card may have its last four digits, and one way to show them.
2. **Database:** one new column in a new Flyway file. It may be empty, so the old version still works during a release.
3. **Way out:** one more field for Opera Cloud, and the remark for Opera 5.6.
4. **Console, samples and the end-to-end test** show them.
5. **Bad change:** somebody lets more than four digits in.
6. **Clean up:** README, `docs/` and samples say what the app does today.
