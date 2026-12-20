# From an empty service to a real migration

How an existing system would move onto this platform, one piece at a time.

| Step | What | Done when |
|---|---|---|
| 1. Platform | This repo: pipeline, and the plan for Fargate, database, autoscaling and rollback | A push reaches production safely |
| 2. Router | Load balancer in front of the old system; everything still goes to the old one | No added errors for 2 weeks |
| 3. First slice | One read-only endpoint in the new service; route only that path | Same answers as the old system |
| 4. Shadow | Next slice runs silently next to the old one; outputs compared automatically | No unexplained differences |
| 5. Switch | Route the slice to the new service; old code stays, switched off | Rollback rehearsed, one rule away |
| 6. Repeat | Slice by slice, writes and background jobs last | Old system receives no traffic |

**Already here for that:** only one copy listens to Opera Cloud, held by a lock in the database. Payments are saved before
they are sent. A fake Opera stands in for the real one in the tests, and an end-to-end test runs on every change.

**Still missing:** the router, the comparison with the old system, and an AWS account. Nothing of it runs in a cloud today.
