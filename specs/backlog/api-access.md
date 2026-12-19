# API access and Swagger

> Backlog note: input for phase 4 of the [roadmap](../roadmap.md). Not agreed yet.

**Goal:** show and try the API in the browser, with every call protected. Swagger replaces a separate UI.

| Endpoint | Permission |
|---|---|
| `POST /opera/onprem/bookings` | `bookings:write` |
| `POST /api/payments` | `payments:write` |
| `GET /api/messages` (last 50 in and out, with status) | `messages:read` |
| `PUT /api/hotels/{code}/mode` | `hotels:admin` |
| `GET /api/work` (load test) | `load:run` |
| `GET /api/hello` (shows AWS or OCI, and which copy answered) | `messages:read` |
| `GET /actuator/health/readiness` | Open, for the load balancer |

## Requirements

- **A-1** Each caller has its own key with only the permissions it needs.
- **A-2** No key or a wrong key: 401. A valid key without the permission: 403. Both are audited, without the key.
- **A-3** Keys come from the cloud's secret store. The app does not start when one is missing.
- **A-4** The Swagger page opens without a key, but every call from it needs one (**Authorize** button).
- **A-5** A setting turns Swagger off.
- **A-6** Errors never contain stack traces, SQL or the content of the request.

## Tests that matter most

| Test | Failure it catches |
|---|---|
| Every endpoint without a key, and with each wrong permission | An endpoint left open |
| A new endpoint without a permission fails the build | Forgetting to protect it |
| Start without a key configured | Running unprotected by mistake |

`/api/notes` is removed. It proved the database works, which saved messages will do.
