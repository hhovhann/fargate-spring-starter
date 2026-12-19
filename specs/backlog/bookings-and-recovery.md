# Bookings and crash recovery

> Backlog note: input for phase 3. Phase 1 has its own [spec](../phase-1-bookings-printed/requirements.md) of the [roadmap](../roadmap.md). Not agreed yet.

**Goal:** every booking event is saved once and printed, from either Opera version, even if the app crashes.

| | Opera Cloud | Opera 5.6 |
|---|---|---|
| Who connects | We connect to OHIP and listen | Opera (OXI) posts XML to us |
| Entry point | Streaming client, no endpoint | `POST /opera/onprem/bookings` |

```
IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001
IN   OXI   event=RESERVATION        hotel=DEMO2 reservation=R-2001
```

## Requirements

**Opera Cloud**
- **B-1** Only one copy of the app listens per hotel chain. If it stops, another copy takes over.
- **B-2** The event and our position in the stream are saved in one transaction. The position is text, not a number.
- **B-3** After a restart we continue from the last saved position.
- **B-4** When Oracle refuses the connection because another listener is active (4409), we wait and retry. The app stays up.
- **B-5** We keep the connection alive with a ping every 15 seconds.

**Opera 5.6**
- **B-6** The booking is saved before we answer 200. If it cannot be saved, we answer 503.
- **B-7** XML with a document type or external entity is refused with 400. A message over the size limit is refused with 413.

**Both**
- **B-8** The same event twice is saved, passed on and printed once.
- **B-9** Both versions become the same simple booking: source, event id, event type, hotel, reservation.
- **B-10** A booking for an unknown hotel is saved as `HELD` and not passed on.
- **B-11** A saved booking is passed to the payment system. A failure is retried and never blocks other hotels.

## Tests that matter most

| Test | Failure it catches |
|---|---|
| Stop the listener between two events, start another | A lost booking after a crash |
| Send the same event twice | Two pay links for one guest |
| Start two copies | Both listen, and Oracle refuses one |
| Post XML with an external entity | Files on our server can be read from outside |
| Search the database and log for the sample guest name and card number | Personal or card data kept |

## Demo: the crash, before and after

"Before" is the version of phase 1, which keeps its position only in memory. "After" is this phase.

1. Bookings arrive and are printed.
2. We kill the app while Opera keeps sending.
3. We show the saved position in the database, and the bookings that are missing.
4. We start the app. It continues after the saved position and prints the missed bookings, each one once.

Then the same with two copies: kill the one that listens, and the other takes over.

## Not included

Booking policies, fees, messages to guests.

## Sources

[One listener per key and chain, 7 days of events](https://docs.oracle.com/en/industries/hospitality/integration-platform/stmig/c_faqs.htm) ·
[Position, duplicates, 4409](https://docs.oracle.com/en/industries/hospitality/integration-platform/stmig/c_limitations_and_constraints.htm) ·
[Replay](https://docs.oracle.com/en/industries/hospitality/integration-platform/stmig/c_overview_replaying_events.htm) ·
[OXI over HTTP](https://docs.oracle.com/cd/E98457_01/opera_5_6_core_help/communication_method_setup_oxi.htm)
