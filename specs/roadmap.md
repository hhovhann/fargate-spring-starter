# Roadmap

One phase at a time, each on its own branch. Each one can be shown when it is done.

- [x] **0. Starter:** the app starts, 5 tests pass on real MySQL, the image runs.
- [x] **1. Bookings printed:** a booking from each Opera version appears on the console. [Spec](phase-1-bookings-printed/requirements.md)
- [x] **2. Payments printed:** a payment result comes in and goes to the right fake Opera. Both are printed. [Spec](phase-2-payments-printed/requirements.md)
- [x] **3. Nothing gets lost:** messages are saved first. We crash the app before and after the fix, and compare. [Spec](phase-3-nothing-gets-lost/requirements.md)
- [x] **4. Protected API:** API keys and Swagger. [Spec](phase-4-protected-api/requirements.md)
- [x] **5. Pipeline:** all checks in one script and on GitHub, and one bad change that gets stopped. The deploy step is written but switched off. [Spec](phase-5-pipeline/requirements.md)
- [x] **6. Monitoring:** one page shows whether bookings and payments flow, and turns red when they don't. [Spec](phase-6-monitoring/requirements.md)
- [x] **7. Infrastructure to show:** Terraform for AWS checked, the steps to deploy explained, how to scale and secure the real system, OCI compared beside it. Nothing is created. [Spec](phase-7-infrastructure/requirements.md)
- [x] **8. Card details:** the bill shows with which card a guest has paid, without the number. [Spec](phase-8-card-details/requirements.md)
- [x] **9. Kiosk login:** Opera 5.6 takes our payments only with the name of a kiosk, a user and a password. [Spec](phase-9-kiosk-login/requirements.md)
- [x] **10. The last four digits:** the hotel sees which card it was, as `**** 1234`. [Spec](phase-10-last-four-digits/requirements.md)
- [x] **11. Demo:** one command, a page to share, and a recorded video. [Spec](phase-11-demo/requirements.md)
- [x] **12. The whole circle:** each booking goes on to the payment system, the guest pays, and the payment is on the bill. [Spec](phase-12-the-whole-circle/requirements.md)
- [x] **13. Demo of the whole circle:** the video and the page show the circle and the kiosk. [Spec](phase-13-demo/requirements.md)

## Explained in the demo, not built

- Bookings that arrive as files. [Notes](backlog/booking-files.md)
- Reports by email, a data hub, and messages to the guest. [Notes](backlog/more-ways-in.md)
- Moving one hotel at a time from an old system. [Steps](../docs/next-steps.md)

## Later, only if needed

- Create it for real on AWS or OCI. This needs a change to the mission, because it can cost money.
- Connect a real Opera.
