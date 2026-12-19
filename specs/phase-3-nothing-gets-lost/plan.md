# Phase 3: Nothing gets lost - plan

1. **Tables:** bookings, stream position, payments and the listener's lock, in one new Flyway file. It also removes the two old tables, one of which held whole messages.
2. **Bookings:** save first, then print. The event id makes a repeat harmless.
3. **Listener:** start from the saved position, and only while this copy holds the lock.
4. **Payments:** save and answer, then a worker sends what is due.
5. **Overview:** `GET /api/messages`. `/api/notes`, `/api/hello` and `/api/work` go away: they were for a load test in a cloud.
6. **The crash, before and after:** one script that kills the version of phase 2 and then this one, and compares.

Not touched: Terraform and the GitHub workflows.
