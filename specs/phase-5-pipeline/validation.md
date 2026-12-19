# Phase 5: Pipeline - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| Run the script on this version | R1, R2 | A good change is stopped |
| Each of the three bad changes | R2, R11 | The check is there but finds nothing |
| A method that is too long, an old library, invalid and unsafe Terraform, an image with an old base | R2 | Checks 1, 3, 4 and 5 find nothing |
| A wrong setting that no test sees | R2 | Check 6 finds nothing |
| A tool that cannot start | R3 | A broken check looks green |
| An exception with an end date in the past | R7 | An exception stays forever |
| A workflow with a version that is not fixed | R6, R9 | Somebody else's change gets into our pipeline |

Every check has to stop at least one bad change. A check that never stopped anything is not proven.

## By hand

1. Compare the digest of the scanned image with the one tested end to end (R5).
2. Open both pull requests on GitHub: the good one is green, the bad one is red and says why (R8, R12).
3. Try to merge the red one: refused.

## Done when

- All checks pass on this version, on a laptop and on GitHub.
- A person has seen the bad change being stopped.
- Phase 5 is ticked in the roadmap.
