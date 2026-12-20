# Phase 9: Kiosk login - requirements

**Goal:** Opera 5.6 takes a payment only from somebody it knows. Our call says who we are, the way Oracle describes it.

Opera 5.6 knows callers such as a kiosk in the lobby. To Opera we are one of them: each payment names the kiosk that
sends it, with a user and a password. Opera finds the cashier of the payment by the user or, if that one is no cashier,
by the kiosk.

## Rules

- **R1** Each payment for Opera 5.6 starts with Oracle's header: the kiosk as the sender, the time, a user and a password.
- **R2** Kiosk, user and password are settings without a default. The app does not start when one is missing or empty.
- **R3** The password is never printed: not with our settings, not with a payment, and not when somebody switches on
  the detailed log.
- **R4** Any password works, also one with `<`, `&` or `ä`.
- **R5** The fake Opera refuses a payment when the kiosk, the user or the password is wrong. The app then tries again
  and gives up in the end, as with every refused payment.
- **R6** On AWS the user and the password come from the secret store.

## Accepted for now

- How Opera 5.6 answers a wrong login is our own assumption. Oracle's document does not say it.
- Oracle's examples call the receiver `TI`. We do the same. A hotel may need another name.
- One login for all hotels on Opera 5.6.
- Opera Cloud has another login, a token that ends after an hour. It is not part of this step.
