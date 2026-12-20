# All ways in and out

The app has two doors, whoever stands outside: bookings come in and are saved once, and payments go out to the Opera of
the hotel. A new way is one more small adapter at one of these doors. The rest of the app does not change.

```mermaid
flowchart LR
  subgraph IN[Who sends us something]
    C1[Opera Cloud<br>OHIP]
    X1[Opera 5.6<br>OXI]
    F1[Opera 5.6<br>report files]
    H1[Data hub]
    P1[Payment system]
  end
  subgraph APP[Our app]
    B[Bookings<br>each one is saved once]
    P[Payments<br>saved first, then sent]
  end
  subgraph OUT[Who gets a payment from us]
    C2[Opera Cloud<br>OHIP]
    X2[Opera 5.6<br>OWS, as a kiosk]
    H2[Data hub]
  end
  C1 -->|we connect and listen| B
  X1 -->|it posts to us| B
  F1 -.->|we fetch a file| B
  H1 -.->|not known yet| B
  P1 -->|it posts to us| P
  P -->|we call| C2
  P -->|we call, with a login| X2
  P -.->|not known yet| H2
```

**A full line is built. A dotted line is only explained.**

| Way | Who starts | Address of ours | State | What it would still need |
|---|---|---|---|---|
| Bookings from Opera Cloud (OHIP) | We connect and listen | none | Built | A login |
| Bookings from Opera 5.6 (OXI) | Opera posts to us | `POST /opera/onprem/bookings` | Built | An answer for a message that can never be read |
| Bookings as report files | Opera sends a report on a schedule, and we fetch it | none | Explained | One real example. See [booking files](../specs/backlog/booking-files.md) |
| Bookings from a data hub | Not known | not known | Explained | A contract, and the description of its messages |
| Payments from the payment system | It posts to us | `POST /api/payments` | Built | Nothing |
| Payments to Opera Cloud (OHIP) | We call | none | Built | A login |
| Payments to Opera 5.6 (OWS) | We call, as a kiosk with a login | none | Built | A user and a kiosk that the hotel has set up |
| Payments to a data hub | Not known | none | Explained | The description of its messages |

Both Operas are simulated. What Oracle's documents say about them is in [our notes](../specs/backlog/opera-facts.md).
