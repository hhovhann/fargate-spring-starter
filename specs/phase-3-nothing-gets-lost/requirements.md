# Phase 3: Nothing gets lost - requirements

**Goal:** we kill the app at the worst moment, start it again, and nothing is missing or doubled.

## Bookings

- **R1** A booking from Opera Cloud and our position in its stream are saved together, or not at all.
- **R2** After a restart the app continues after the saved position, and so receives what it missed.
- **R3** A booking from Opera 5.6 is saved before we answer 200. If it cannot be saved, the answer is 503.
- **R4** The same event twice is saved and printed once. Both versions send an event id for this.
- **R5** When several copies of the app run, only one listens to Opera Cloud. If it dies, another takes over within a minute.

## Payments

- **R6** A payment is saved before we answer 202. Sending it to Opera happens afterwards.
- **R7** If Opera fails, the payment is sent again, with growing pauses. After the configured number of attempts it is `FAILED` and stays visible.
- **R8** The same `transactionId` again changes nothing and gets 202. With another hotel, reservation or amount it is refused with 409.
- **R9** Two copies never send the same payment at the same time.

## Both

- **R10** Only the fields we print are saved. No whole messages, guest names or card data.
- **R11** `GET /api/messages` shows the last bookings and payments with their state.

## What we cannot promise

- Until the very first booking is saved there is no position to continue from. If saving that one fails, it is not sent again.
- Opera Cloud keeps events for 7 days. If we are down longer, older ones are gone.
- After an error Opera 5.6 sends a booking again, according to [Oracle](../backlog/opera-facts.md). Not tried with a real one.
- If the app dies after Opera took a payment and before we saved that, the payment is sent again. Opera has to refuse the second one, as the fake does.
