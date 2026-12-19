# Roadmap

One phase at a time, each on its own branch. Each one can be shown when it is done.

- [x] **0. Starter:** the app starts, 5 tests pass on real MySQL, the image runs.
- [ ] **1. Bookings printed:** a booking from each Opera version appears on the console. [Spec](phase-1-bookings-printed/requirements.md)
- [ ] **2. Payments printed:** a payment result comes in and goes to the right fake Opera. Both are printed. [Spec](phase-2-payments-printed/requirements.md)
- [ ] **3. Nothing gets lost:** messages are saved first. We crash the app before and after the fix, and compare. [Bookings](backlog/bookings-and-recovery.md), [payments](backlog/payments-out.md)
- [ ] **4. Protected API:** API keys and Swagger. [Notes](backlog/api-access.md)
- [ ] **5. Pipeline:** all checks in one script and on GitHub, and one bad change that gets stopped. The deploy step is written but switched off. [Notes](backlog/pipeline.md)
- [ ] **6. Infrastructure to show:** Terraform for AWS checked, the steps to deploy explained, how to scale and secure the real system, OCI compared beside it. Nothing is created. [Notes](backlog/infrastructure.md)
- [ ] **7. Demo:** one command, a page to share, and a recorded video.

## Explained in the demo, not built

- Bookings that arrive as files. [Notes](backlog/booking-files.md)
- Moving one hotel at a time from an old system.

## Later, only if needed

- Create it for real on AWS or OCI. This needs a change to the mission, because it can cost money.
- Connect a real Opera.
