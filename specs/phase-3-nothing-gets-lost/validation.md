# Phase 3: Nothing gets lost - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| Saving the position fails | R1 | The booking is saved without its position, or the other way round |
| Stop, send events, start again | R2 | Bookings missed while we were down |
| The database is down when 5.6 sends a booking | R3 | We say "OK" and lose it |
| The same event twice, also at the same moment | R4 | One booking becomes two |
| Two listeners, then the active one stops | R5 | Both listen, or nobody does |
| Opera is down, then back | R6, R7 | A payment never arrives |
| Opera stays down | R7 | We try forever, or give up silently |
| The same payment twice, also at the same moment, and with another amount | R8 | A payment is doubled or silently changed |
| Two workers at once | R9 | Both send the same payment |
| Search every table for the guest name and card number | R10 | Private data is stored |

Break the code on purpose for R1, R2, R4, R5, R8 and R9, and check that a test fails.

## End to end, with the real images

1. Kill the app while Opera keeps sending, start it, and count: none missing, none twice.
2. The same with the version of phase 2: bookings are missing.
3. Run two copies and kill the one that listens: the other takes over.

## Done when

- All tests pass, the old ones included.
- A person has seen the crash before and after.
- Phase 3 is ticked in the roadmap.
