# Phase 6: Monitoring - plan

1. **Numbers:** count where a booking is printed, where a call is refused, and whether the listener is connected. Count payments in the database.
2. **Access:** one more permission and one more caller, for Prometheus.
3. **Alarms:** one file with the rules, and their tests beside it.
4. **Page:** one Grafana page, loaded from a file.
5. **Pipeline:** the alarm tests run in the check `infrastructure`.
6. **Demo:** `scripts/outage.sh` stops Opera Cloud, waits for red, starts it and waits for green.

Not touched: how bookings and payments are handled, the database and Terraform.
