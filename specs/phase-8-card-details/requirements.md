# Phase 8: Card details - requirements

**Goal:** the hotel sees on the bill with which kind of card a guest has paid, and can find the payment again at the bank.

The payment system knows the card. It tells us two things about it, and we pass them on to Opera.

| Detail | Example | What it is for |
|---|---|---|
| `type` | `VISA` | The hotel sees how the guest has paid |
| `approvalCode` | `A12345` | The yes of the bank. With it the payment is found again |

## Rules

- **R1** A payment can have a `card` with exactly these two details. A payment without a card is still accepted.
- **R2** A card number never gets in: any other detail is refused, and an approval code has at most 10 characters.
- **R3** The details are saved together with the payment, so they are still there after a crash.
- **R4** Each Opera gets them in its own language. Opera Cloud: its code for the card, such as `Va`, and the approval code.
  Opera 5.6: a short remark, such as `VISA A12345`.
- **R5** The same payment again with other card details is another payment, and is refused.
- **R6** An id that looks like a card number is refused: 13 or more digits in a row, or groups of digits as on a card. This
  is for the id of the payment and for the reservation. A harmless id of that form is refused as well. So the payment
  system notices at its first payment, and not by chance.

## Accepted for now

- The last four digits and the mark for a virtual card are not part of this step. PCI DSS allows the last four to be shown.
- Three kinds of cards: Visa, Mastercard and American Express. Others are refused until somebody adds them.
- The remark for Opera 5.6 is our own choice. Its payment call takes a card only together with the number, which we do not have.
