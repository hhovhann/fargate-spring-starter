# Phase 2: Payments printed - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| One payment for a Cloud hotel, one for a 5.6 hotel | R1, R5 | A payment goes to the wrong Opera |
| Send a card number, a CVV and an unknown field | R2 | Card data enters, or is repeated in the answer or on the console |
| Zero, negative, too many decimals, a currency without decimals, an unknown currency | R3 | A wrong amount is posted |
| A hotel without a setting | R4 | A payment disappears without an error |
| The same payment twice, to each Opera | R6, R7 | A guest's bill is credited twice |
| Opera refuses, is down, or answers too slowly | R8 | A failed payment looks like a success, or a slow Opera blocks us |
| Text with special characters in every field | R1 | A value changes the meaning of the message we send |
| The end-to-end script, with the real images | all | It works in a test but not in the image |

Break the code on purpose for R2, R5, R7 and R8, and check that a test fails.

## By hand

1. Start the demo and send both sample payments. See four lines.
2. Send the first one again. See `result=ALREADY_POSTED`.

## Done when

- All tests pass, the old ones included.
- A person has seen the lines and agrees they match the requirements.
- Phase 2 is ticked in the roadmap.
