# Mission

Show, in one small working project, how a service can sit between hotel systems and a payment system, and how it is built, tested and released safely.

## Who it is for

- **The customer:** sees bookings come in, payments go out, and a bad change being stopped.
- **The team:** sees the structure and the way of working to use for the real system.

## What it shows

```
 Opera Cloud (OHIP) ──┐                          ┌──> Opera Cloud (OHIP)
                      ├── bookings ──> app ──────┤
 Opera 5.6 (on-prem) ─┘      payment result ─┘   └──> Opera 5.6 (on-prem)
```

1. **Messages:** what arrives from both Opera versions and what goes back, printed on the console.
2. **Quality:** every change passes the same checks, and a bad one is stopped.
3. **Infrastructure:** the cloud set-up is written as code, checked, and explained step by step.
4. **The real system:** how the same design would scale out and stay secure in production.

## What it does not do

- No business rules, no real payments, no screens. Swagger is the only page.
- No connection to a real Opera. Both versions are simulated, and we say so in the demo.
- Nothing is created in a cloud, so nothing is paid. The demo says which steps are explained and not run.

## It is a success when

- One command starts the demo on a laptop.
- Someone who has never seen the project can follow a message from Opera to the console.
- A change with a security hole is stopped, and everyone can see by which check.
- A recorded video shows all of this.
- It costs $0.
