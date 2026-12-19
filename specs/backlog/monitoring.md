# Monitoring

> Backlog note: a proposal. Not agreed yet, and not on the [roadmap](../roadmap.md).

**Goal:** one look shows whether bookings and payments flow, and somebody is told when they don't.

## There today

- The console with every message, the audit log, the health check, and `GET /api/messages`.
- In the Terraform: logs kept for 7 days, and more copies when the CPU is busy.

## Missing

| Question | What to show | Alarm when |
|---|---|---|
| Do bookings arrive? | Bookings per minute from each Opera, time since the last one | None for too long |
| Do we listen to Opera Cloud? | Connected or not, and which copy | Nobody has been connected for a minute |
| Do payments get through? | Waiting, posted, failed | One failed, or one waits too long |
| Does somebody try to get in? | Refused calls per minute | Suddenly many |

## Proposal

- On the laptop: Prometheus collects the numbers and Grafana shows them. Both are free and start with the demo.
- In the demo: we stop the fake Opera, the page turns red, and it recovers by itself.
- On AWS: CloudWatch does the same job. Explained, not created.

## To decide

- The mission says "no screens, Swagger is the only page". A Grafana page needs a change there.
- The app has 56 lines left of its 1,300.
