# Phase 1: Bookings printed - validation

## Automatic

| Test | Requirement | Failure it catches |
|---|---|---|
| An event on the fake stream is printed | R1, R6 | The listener does not work |
| Drop the connection between two events | R2 | An event is missed or printed twice |
| Start without Opera Cloud | R3 | One broken partner stops everything |
| Send a valid XML booking | R4, R6 | 5.6 bookings are not read |
| Send broken XML, XML pointing to a file, and a huge message | R5 | Server files can be read, or memory runs out |
| Send a value with a line break | R7 | Fake console lines |
| Send a guest name and a card number, then search the console | R6 | Private data is printed |

Break the code on purpose for R2, R5 and R7, and check that the test fails.

## By hand

1. Start everything with Docker Compose.
2. See the `IN   OHIP` line appear without doing anything.
3. Post the sample XML and see the `IN   OXI` line.

## Done when

- All tests pass, the old ones included.
- A person has seen both lines and agrees they match the requirements.
- Phase 1 is ticked in the roadmap.
