# Payments out

> Backlog note: input for phase 3. Phase 2 has its own [spec](../phase-2-payments-printed/requirements.md) of the [roadmap](../roadmap.md). Not agreed yet.

**Goal:** when a guest has paid, the payment is posted to that hotel's Opera.

The guest pays through a link from the payment system. The payment system then calls us. Only successful payments arrive here.

`POST /api/payments` answers `202 {"id": "..."}` after saving:

```json
{"transactionId": "T-1", "hotel": "DEMO1", "reservation": "R-1001",
 "amount": 120.00, "currency": "EUR", "cardType": "VISA", "lastFour": "1111"}
```

```
OUT  OHIP  payment hotel=DEMO1 reservation=R-1001 amount=120.00 status=201
OUT  OWS   payment hotel=DEMO2 reservation=R-2001 amount=80.00  status=200
```

## Requirements

- **P-1** The payment is saved before we answer. Posting to Opera happens afterwards.
- **P-2** The hotel decides where it goes: Cloud uses OHIP `postBillingPayments`, 5.6 uses OWS `MakePayment`.
- **P-3** The same `transactionId` again returns the same id and is not posted again. With a different amount, hotel or reservation it is refused with 409.
- **P-4** If Opera fails, we retry with growing pauses. After the configured number of attempts the payment is `FAILED`, stays visible and is audited.
- **P-5** Every attempt carries the `transactionId` as its reference.
- **P-6** Only the fields above are accepted. Any other field is refused with 400, naming the field but never its value. `lastFour` is exactly 4 digits.
- **P-7** An unknown hotel, or an amount that is zero or negative, is refused with 400.

## Known limit

If the app crashes after Opera accepted a payment but before we saved the answer, we send it again. We cannot rule out a double posting alone: Opera must refuse a reference it already has. The fake Opera does. The real one is open.

## Tests that matter most

| Test | Failure it catches |
|---|---|
| Send the same payment twice, and twice at the same moment | A guest's bill credited twice |
| Crash after Opera answered, then restart | A double posting the fake Opera should refuse |
| Opera down, then back | A payment that never reaches the hotel |
| One Cloud hotel and one 5.6 hotel | Payment sent to the wrong Opera |
| Send a `cardNumber` field | Card data enters the system |

## Not included

Taking payments, refunds, OPERA deposits and folio windows.

## Sources

[OHIP payments](https://docs.oracle.com/en/industries/hospitality/integration-platform/pcpig/c_business_context.htm) ·
[OWS MakePayment](https://docs.oracle.com/cd/E90572_01/docs/Reservation%20Advanced%20Web%20Service%20Specifications.htm)
