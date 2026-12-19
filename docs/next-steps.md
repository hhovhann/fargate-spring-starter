# From an empty service to a real migration

How an existing system would move onto this platform, one piece at a time.

| Step | What | Done when |
|---|---|---|
| 1. Platform | This repo: pipeline, Fargate, database, autoscaling, rollback | A push reaches production safely |
| 2. Router | Load balancer in front of the old system; everything still goes to the old one | No added errors for 2 weeks |
| 3. First slice | One read-only endpoint in the new service; route only that path | Same answers as the old system |
| 4. Shadow | Next slice runs silently next to the old one; outputs compared automatically | No unexplained differences |
| 5. Switch | Route the slice to the new service; old code stays, switched off | Rollback rehearsed, one rule away |
| 6. Repeat | Slice by slice, writes and background jobs last | Old system receives no traffic |

What this repo would add next for that: a second service role for background jobs (one active copy
via a database lock), an outbox table for reliable outgoing calls, simulators (WireMock) for
external systems in CI, and an end-to-end test suite as its own pipeline stage.
