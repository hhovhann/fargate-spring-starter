# What we know about the real Opera

> Read on 2026-12-19 in Oracle's public documentation. The demo says only what stands here.

## Confirmed

| What our demo does | What Oracle says | Source |
|---|---|---|
| Opera Cloud sends bookings over an open connection, for one hotel chain | The subscription needs a `chainCode` | [Subscribing](https://docs.oracle.com/en/industries/hospitality/integration-platform/stmig/c_subscribing_and_consuming_events.htm) |
| Only one copy of the app listens | A stream takes a connection from only one source, to keep the order | [Streaming APIs](https://docs.oracle.com/en/industries/hospitality/integration-platform/ohipu/c_streaming.htm) |
| After a crash we continue from the last saved position | Events can be replayed from an `offset`. They are typically kept for 7 days | [Replaying](https://docs.oracle.com/en/industries/hospitality/integration-platform/stmig/c_replaying_events.htm), [Key terms](https://docs.oracle.com/en/industries/hospitality/integration-platform/stmig/c_key_terminology.htm) |
| A payment goes to `/csh/v1/hotels/{hotel}/reservations/{reservation}/payments`, and 201 means posted | `postBillingPayment`, with `postingAmount` and `postingReference` | [API description](https://github.com/oracle/hospitality-api-docs/blob/main/rest-api-specs/property/v1/csh.json) |
| Opera 5.6 takes a payment through its web service | `MakePayment` in Reservation Advanced, OWS 5.1 | [OWS](https://docs.oracle.com/cd/E90572_01/docs/Reservation%20Advanced%20Web%20Service%20Specifications.htm) |
| Opera 5.6 sends us its bookings as messages | It "pushes messages to external system when messages are available", as an HTTP POST with XML. Between two runs it rests for a time that can be set. It can also wait until we ask | [OXI vendor specification](https://docs.oracle.com/cd/E91116_01/docs/Communication%20Vendor%20Specification.pdf), [5.6 help](https://docs.oracle.com/cd/E98457_01/opera_5_6_core_help/communication_method_setup_oxi.htm) |
| We say yes only after saving, and answer with an error otherwise | 200 means accepted. After an error "OXI will resend the message after a delay" | [OXI vendor specification](https://docs.oracle.com/cd/E91116_01/docs/Communication%20Vendor%20Specification.pdf) |
| The payment for Opera 5.6 names a kiosk, a user and a password | The header `OGHeader` with `Origin`, `UserName` and `UserPassword`. The cashier of the kiosk is taken when the user is no cashier | [OWS](https://docs.oracle.com/cd/E90572_01/docs/Reservation%20Advanced%20Web%20Service%20Specifications.htm) |
| The card of a payment, without its number | `cardType`, `cardNumberLast4Digits` and `approvalCode` in `paymentCard` | [API description](https://github.com/oracle/hospitality-api-docs/blob/main/rest-api-specs/property/v1/csh.json) |
| Opera 5.6 takes a payment without a card number | It has examples of `MakePayment` "without Credit Card Details" | [OWS](https://docs.oracle.com/cd/E90572_01/docs/Reservation%20Advanced%20Web%20Service%20Specifications.htm) |

## Our own assumption

- How Opera answers a payment it already has. Oracle's list of answers has none for that. Our fake refuses it.
- How Opera 5.6 answers a wrong login. Our fake answers with a failure, and takes nothing.
- The remark about the card for Opera 5.6, such as `VISA **** 1234 A12345`. Oracle does not say how long it may be.
- The exact XML of a booking from Opera 5.6. Our message is a short one of our own.

## Different in a real system

- **A message we can never read:** we answer 400, so Opera 5.6 would send it again and again. To be solved before a real one.
- **Card numbers inside bookings:** a booking can carry a card, also a virtual one. We take only the booking facts, so a
  number is neither saved nor printed. A system that has to charge such a card needs it, and is then in the scope of PCI DSS.
- **Login:** Opera Cloud wants an access token and an app key on every call. The token of the stream ends after an hour,
  and then the connection has to be opened again. Our fake Opera Cloud asks for neither.
- **Payment details:** a real payment for Opera Cloud also names the cashier, and both name the payment method.
- **The fake sends to every listener.** The real one looks at the hotel chain.
- **The position:** Oracle advises to send it only to replay. We always send ours, because Opera does not know what we
  have saved. To be tried with a real one.
