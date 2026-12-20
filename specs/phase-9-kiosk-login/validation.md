# Phase 9: Kiosk login - validation

| Test | Requirement | Failure it catches |
|---|---|---|
| The header of a payment, at a full minute | R1 | Opera cannot read who is calling, or the time |
| Start without a kiosk, a user or a password | R2 | The app runs, and every payment for Opera 5.6 is refused |
| Print the settings, and send a payment with the detailed log | R3 | The password is in the log |
| A password with special characters reaches the fake Opera | R4 | The message is broken, or the login is wrong |
| A wrong kiosk, a wrong user and a wrong password | R5 | Opera takes payments from anybody |
| Read the Terraform | R6 | The app does not start on AWS, or the password is in the code |

Break the code on purpose for R2 to R5, and check that a test fails.

**Done when** all checks pass, on the laptop and on GitHub, and a person has approved the change.
