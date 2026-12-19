# Phase 9: Card details - validation

| Test | Requirement | Failure it catches |
|---|---|---|
| A payment with and without a card, for both Operas, up to the bill | R1, R4 | The hotel sees no card, or the wrong one |
| A card number as a detail, and as an approval code | R2 | A card number gets in |
| The details are read from the database before they are sent | R3 | After a crash they are gone |
| The same payment with another approval code | R5 | A payment is silently changed |

Break the code on purpose for R2, R3 and R4, and check that a test fails.

**Done when** all checks pass, on the laptop and on GitHub, and a person has approved the change.
