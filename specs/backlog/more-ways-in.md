# More ways in and out

> Written down only. Not built, and not agreed yet.

| What | Which way | What it would need |
|---|---|---|
| **Reports from an older hotel system** | Bookings in, as files | Reading files safely, see [booking files](booking-files.md), and one real example |
| **The same reports by email** | Bookings in | A mailbox of our own, and only known senders. Then the same way as a file |
| **A data hub between hotel systems** | Bookings in | A contract with its owner, the description of its messages, and one more small adapter |
| **A kiosk in the hotel** | Payments | First: does it concern us at all? |
| **Messages to the guest** | Out, by email or WhatsApp | The yes of the guest, approved texts, and an account with a provider |

Each way in ends at the same place as today: `BookingIntake`. It saves a booking once, whoever brings it.
