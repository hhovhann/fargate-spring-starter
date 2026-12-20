# Phase 8: Card details - validation

| Test | Requirement | Failure it catches |
|---|---|---|
| A payment with and without a card, for both Operas, up to the bill | R1, R4 | The hotel sees no card, or the wrong one |
| A card number as a detail, and as an approval code | R2 | A card number gets in |
| The details are read from the database before they are sent | R3 | After a crash they are gone |
| The same payment with another approval code | R5 | A payment is silently changed |
| A card number as an id, in one piece and in groups | R6 | A card number is saved and printed as an id |
| A UUID of digits only, and other long ids | R6 | A good payment is refused by chance |

Break the code on purpose for R2, R3, R4 and R6, and check that a test fails.

**Done when** all checks pass, on the laptop and on GitHub, and a person has approved the change.
