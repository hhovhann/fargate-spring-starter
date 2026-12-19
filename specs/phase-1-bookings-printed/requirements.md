# Phase 1: Bookings printed - requirements

**Goal:** a booking from each Opera version appears on the console as one clear line.

```
IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001
IN   OXI   event=RESERVATION        hotel=DEMO2 reservation=R-2001
```

## Opera Cloud (OHIP)

- **R1** Our app connects to Opera Cloud and listens. Opera Cloud never calls us.
- **R2** If the connection drops, the app connects again and continues after the last event it saw.
- **R3** The app starts and stays healthy even when Opera Cloud cannot be reached.

## Opera 5.6 (on-premises)

- **R4** Opera sends XML to `POST /opera/onprem/bookings`. The app prints the booking and answers 200.
- **R5** XML that is broken, incomplete or refers to outside files is refused with 400. A message over the size limit is refused with 413.

## Both

- **R6** Both become the same simple booking: source, event, hotel, reservation. Only these four are printed.
- **R7** A value with a line break or other control character is refused, so a message cannot write fake lines to the console.

## Accepted for now

- Nothing is saved, so a restart can miss bookings. Phase 3 fixes this.
- Run one copy only. Phase 3 makes sure one copy listens when several run.
- No API key yet. Phase 4 adds it, and until then the app stays on the laptop.
- The messages are our own simplified samples, not Oracle's full formats.
