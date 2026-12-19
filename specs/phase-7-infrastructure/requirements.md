# Phase 7: Infrastructure to show - requirements

**Goal:** somebody who has never used AWS understands what the app would need there, what it costs and how it grows.
Nothing is created, and nothing is paid.

## The Terraform

- **R1** It is valid and describes the app as it is today: every setting the app needs to start is there.
- **R2** Only HTTPS from outside. Plain HTTP is sent on to HTTPS. The domain is a setting.
- **R3** The database is reachable only from the app, and the app checks the certificate of the database.
- **R4** Passwords and the fingerprints of the keys come from the secret store, not from the code.
- **R5** A release waits for an approval and goes back by itself when the new version is unhealthy.
- **R6** `terraform plan` shows what would be created. Its result is kept as a text, without account numbers.

## Load

- **R7** One script sends many payments at once to two copies of the app: none is lost, none is on a bill twice.
  It shows how many a second this laptop takes, and says that AWS will differ.

## The explanation

- **R8** One page with drawings: the way of a message, the steps from code to AWS, how it grows from 2 to 4 copies, and what
  does not grow with it.
- **R9** The page names the cost of each part, with the date and the source of the price.
- **R10** OCI stands beside AWS: which part does the same job there, and what differs.
- **R11** It says what a real system adds: a private network, a second database, alarms that reach a person, the login to Opera,
  and the link to the payment app.

## Accepted for now

- The cheap set-up stays: no NAT gateway, the smallest sizes. What a real system needs instead is explained.
- Without creating it, we cannot prove that it works on AWS. The page says so.
