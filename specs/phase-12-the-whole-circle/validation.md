# Phase 12: The whole circle - validation

| Test | Requirement | Failure it catches |
|---|---|---|
| A booking from each Opera, saved twice and sent twice | R1, R3 | A booking is lost, doubled, or carries more than its facts |
| The payment system refuses once, and then always | R2 | A booking is lost, or tried forever without anybody seeing it |
| Two copies send at the same time | R2 | Two pay links for one guest |
| A booking and its cancellation, while the booking fails once | R4 | The guest gets a link for a booking that is already cancelled |
| A cancellation after its booking was given up | R4 | It goes out alone, and the booking could follow it later |
| A booking for a hotel we do not know | R9 | The guest pays, and the payment reaches no bill |
| The payment system hangs while a payment waits | R5 | No payment reaches Opera while the payment system is away |
| A wrong key, an address without HTTPS, no key at all | R6 | Anybody can send us bookings, or the key is printed |
| The guest pays, and the payment is on the bill. A cancelled booking is not paid | R8 | The circle is broken |
| The real images, end to end | R1 to R8 | It works in the tests, but not with the real settings |

Break the code on purpose for R2, R4, R5, R6 and R9, and check that a test fails.

**Done when** all checks pass, on the laptop and on GitHub, and a person has approved the change.
