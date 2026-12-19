# Phase 4: Protected API - requirements

**Goal:** nobody can call the app without a key, and the API can be seen and tried in the browser.

| Endpoint | Permission | Who has it in the demo |
|---|---|---|
| `POST /opera/onprem/bookings` | `bookings:write` | Opera 5.6 |
| `POST /api/payments` | `payments:write` | The payment system |
| `GET /api/messages` | `messages:read` | Support |
| `GET /actuator/health/**` | None, open | The load balancer |

## Keys

- **R1** Each caller sends its own key in the header `X-Api-Key`, and has only the permissions it needs.
- **R2** No key or a wrong key: 401. A key without the permission: 403.
- **R3** Everything that is not in the table is refused, so a new endpoint is closed until somebody opens it.
- **R4** The app knows only a fingerprint of each key (SHA-256). Someone who reads its settings cannot call it.
- **R5** The app does not start without keys, or with a fingerprint that cannot be one.
- **R6** Every refused call is written to the audit log: which caller if known, which endpoint, why. Never the key.
  So is every accepted call that changes something, and at the start who may call what. The app does not start
  with the audit log switched off.

## Swagger

- **R7** The page shows every endpoint with its fields. It opens without a key, but calls from it need one.
- **R8** It is off unless a setting turns it on. The demo turns it on.

## Both

- **R9** An error answer never shows a stack trace, SQL or what was sent.

## Accepted for now

- Keys do not expire. Changing one means changing a setting and restarting.
- There is no limit on the number of calls. In a cloud, the firewall in front does that.
- A real Opera 5.6 may not be able to send a header of our choice. Then it needs another check, for example a network rule.
