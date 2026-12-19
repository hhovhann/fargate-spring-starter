# Phase 4: Protected API - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| Every endpoint with no key, a wrong key, and the key of each other caller | R1, R2 | An endpoint is open, or a caller can do too much |
| An address that does not exist, and an endpoint without a rule | R3 | A forgotten endpoint is open to everybody |
| Use a fingerprint as the key | R4 | Reading the settings is enough to get in |
| Start without keys, with a short fingerprint, without permissions | R5 | The app runs unprotected by mistake |
| Read the audit log after each refusal | R6 | An attack leaves no trace, or the key is in the log |
| Read it after an accepted payment, and start with it switched off | R6 | Nobody can say who sent a payment |
| Open the page, then call from it without a key | R7 | The page is closed, or the calls are open |
| Start with the normal settings and open the page | R8 | The API description is public in production |
| Cause an error on purpose | R9 | Details of the inside are shown |

Break the code on purpose for R2, R3, R4, R6 and R8, and check that a test fails.

## By hand

Open the page, press **Authorize**, enter the payment key and send a payment. Then try to read the messages with the same key: refused.

## Done when

- All tests pass, the old ones included.
- A person has sent a payment from the page.
- Phase 4 is ticked in the roadmap.
