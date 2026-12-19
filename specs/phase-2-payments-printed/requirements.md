# Phase 2: Payments printed - requirements

**Goal:** the result of a payment comes in, goes to the Opera of that hotel, and both steps are printed.

The guest pays through the payment system. It calls us only when the payment succeeded.

```
IN   PAY   payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR
OUT  OHIP  payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR result=POSTED
IN   PAY   payment hotel=DEMO2 reservation=R-2001 amount=80.00 EUR
OUT  OWS   payment hotel=DEMO2 reservation=R-2001 amount=80.00 EUR result=POSTED
```

## Payment in

- **R1** The payment system sends a payment to `POST /api/payments`:
  `transactionId`, `hotel`, `reservation`, `amount` and `currency`.
- **R2** Any other field is refused with 400. The app takes no card data at all, not even the last four digits. The answer and the console name the field, never its value.
- **R3** The amount is above zero and has no more decimals than its currency allows.
- **R4** A payment for a hotel we don't know is refused with 400.

## Payment out

- **R5** A setting per hotel decides where the payment goes: Opera Cloud through OHIP, Opera 5.6 through OWS.
- **R6** The `transactionId` is the idempotency key: it goes to Opera as the reference of the payment.
- **R7** When Opera already has that reference, the result is `ALREADY_POSTED`. This counts as success, so sending a payment again is safe.
- **R8** When Opera refuses or cannot be reached, the result is `FAILED` and the payment system gets 502, so it can send the payment again.

## Accepted for now

- Nothing is saved and nothing is retried. Phase 3 adds both.
- The fake Operas refuse a reference they already have. Whether the real ones do is not confirmed.
- A real Opera also needs a login and a cashier number. The fakes don't ask for them.
- The call to Opera 5.6 has no field for the currency, so the hotel's own currency is assumed.
- No API key yet. Phase 4 adds it.
