# Phase 10: The last four digits - requirements

**Goal:** a guest asks "which of my cards was that?", and the hotel sees the answer on the bill: `VISA **** 1234`.

The payment system may tell us one more thing about the card, its last four digits. PCI DSS allows to show and to keep
them, because nobody can pay with them.

## Rules

- **R1** A card can have `lastFour`. A card without it is still accepted, so the payment system can add it when it is ready.
- **R2** It has exactly four digits, as text, because `0042` is not `42`. Anything else is refused, so more of a card
  number never gets in this way.
- **R3** It is saved together with the payment, so it is still there after a crash.
- **R4** Each Opera gets it in its own way. Opera Cloud has a field for it. Opera 5.6 gets it in the short remark:
  `VISA **** 1234 A12345`.
- **R5** The console shows `**** 1234`.
- **R6** The same payment again with other digits is another payment, and is refused.

## Accepted for now

- No card token goes to Opera. It belongs to the payment system and the bank, and Opera does not need it for a payment
  that is already made.
- How long the short remark of Opera 5.6 may be is not in Oracle's document. Ours has at most 31 characters.
