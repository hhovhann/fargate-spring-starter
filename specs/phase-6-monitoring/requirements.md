# Phase 6: Monitoring - requirements

**Goal:** one look shows whether bookings and payments flow, and it turns red when they don't.

| Question | The page shows | Alarm when |
|---|---|---|
| Is the app there? | Running or not | It gives no numbers for 30 seconds |
| Do we listen to Opera Cloud? | Connected or not | Nobody has been connected for 30 seconds |
| Do bookings arrive? | Bookings per minute from each Opera | None from Opera Cloud for a minute |
| Do payments get through? | Waiting, posted, failed | One failed, or some have been waiting for 2 minutes |
| Does somebody try to get in? | Refused calls per minute | More than 20 in a minute |

## The numbers

- **R1** The app gives its numbers at `GET /actuator/prometheus`, only to a caller with the permission `metrics:read`.
- **R2** They hold counts only. No hotel, reservation, transaction, caller or key.
- **R3** Waiting and failed payments are counted in the database, so they are right after a restart and with several copies.

## The page

- **R4** Prometheus collects the numbers and Grafana shows them. Both are free, run on the laptop and start with one command.
- **R5** Without that command the demo stays as small as before.
- **R6** When Opera Cloud stops, the page turns red. When it is back, the page turns green by itself.

## The alarms

- **R7** The pipeline tests every alarm: it rings when it should, and is quiet when all is well.
- **R8** A number that an alarm or the page uses must exist in the app. Otherwise the alarm never rings and nobody notices.

## Accepted for now

- An alarm turns the page red. It calls nobody: in a real system it reaches the person on duty.
- The times fit the demo, where a booking comes every 5 seconds. A real hotel needs longer ones.
- On AWS, CloudWatch does the same job. Phase 7 explains it.
- The page has no login. Only the laptop itself can open it.
