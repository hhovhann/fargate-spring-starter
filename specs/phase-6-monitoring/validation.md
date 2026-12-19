# Phase 6: Monitoring - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| Read the numbers without a key and with the key of every other caller | R1 | Everybody can see how the business runs |
| Send bookings, payments and a wrong key, and look for them in the numbers | R1, R2 | A number does not move, or holds private data |
| A failed payment, counted by an app that has just started | R3 | After a restart the problem looks solved |
| Each alarm with made-up numbers, good and bad | R7 | An alarm never rings, or always |
| Compare the names in the alarms and the page with those of the app | R8 | Somebody renames a number and the alarm goes silent |

Break the code on purpose for R1, R2, R3, R7 and R8, and check that a test fails.

## With the real images

`scripts/outage.sh`: Opera Cloud stops, the alarms ring, it comes back, and the alarms stop (R6).

## Done when

- All checks pass, on the laptop and on GitHub.
- A person has seen the page turn red and green.
- Phase 6 is ticked in the roadmap.
