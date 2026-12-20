# Phase 10: The last four digits - validation

| Test | Requirement | Failure it catches |
|---|---|---|
| A payment with and without the digits, for both Operas, up to the bill | R1, R4, R5 | The hotel sees no digits, or the wrong ones |
| `0042` up to the bill | R2, R3 | The zeros at the start are lost |
| Three digits, five digits, a whole card number, letters | R2 | More of a card number gets in |
| The digits are read from the database before they are sent | R3 | After a crash they are gone |
| The same payment with other digits | R6 | A payment is silently changed |

Break the code on purpose for R2 to R6, and check that a test fails.

**Done when** all checks pass, on the laptop and on GitHub, and a person has approved the change.
