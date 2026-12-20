# Phase 12: The whole circle - plan

1. **Database:** a booking gets a state and attempts, like a payment, in a new Flyway file. Old bookings count as sent.
2. **Core and application:** what it means to send a booking, and the rules for trying again, taken over from payments.
3. **Way out:** one sender to the payment system, with its key.
4. **Worker:** sends bookings on its own run, beside the payments.
5. **Simulated payment system:** sends a link, and the guest pays through the app's normal door.
6. **Demo and AWS:** the new settings in Docker Compose and Terraform, the end-to-end test and the README.
7. **Bad change:** somebody lets a cancellation overtake its booking.
