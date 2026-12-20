# Phase 12: The whole circle - requirements

**Goal:** one run shows the whole way of a booking: it comes from Opera, goes on to the payment system, the guest pays,
and the payment lands on the guest's bill in Opera.

Until now a booking ended in our database. The payment system is where the hotel's rules decide what the guest pays, and
where the guest gets a link. We pass each booking on to it, and nothing more: the rules, the fees and the messages to the
guest stay in the payment system.

## Rules

- **R1** Every booking that is saved goes on to the payment system, with its facts only: event id, source, event, hotel
  and reservation. No guest data.
- **R2** It is sent from the database, like a payment: taken by one copy of the app only, tried again with growing pauses,
  and given up after the configured attempts. A booking that was given up stays visible as FAILED.
- **R3** The same event twice is saved once, so it is sent once.
- **R4** A cancellation never overtakes its booking: the events of one reservation go out in the order they came.
- **R5** A payment system that is down never holds up the payments to Opera.
- **R6** We say who we are with a key. It comes from the environment or the secret store, is never printed, and is sent
  only over HTTPS. Without it the app does not start.
- **R7** Bookings that were saved before this version are not sent: the old system has taken care of them.
- **R8** The simulated payment system sends the guest a link for a new booking. A few seconds later the guest pays, and
  the payment comes back through our normal door. A booking that was cancelled before is not paid.

## Accepted for now

- Any answer of 200 to 299 means that the payment system has the booking. Its real answers are our assumption.
- Whether a booking sent again restarts its workflow in the payment system is not known. We send each one once, with its
  event id, so that it can tell.
- There is no alarm yet for bookings that cannot be sent. They are visible in the overview.
- The app grows from about 1,400 to about 1,580 lines, so the limit in the mission becomes 1,600.
