# Phase 1: Bookings printed - plan

Each group ends with passing tests and can be reviewed alone.

1. **Core:** the simple booking and the step that prints it. Add the build check that keeps the core free of Spring and Opera.
2. **Opera 5.6:** the XML entry point, with a sample message.
3. **Fake Opera Cloud:** a small event stream that can send events, drop the connection and continue from a position. Used by the tests and the demo.
4. **Opera Cloud listener:** connect, listen, reconnect. The address is a setting.
5. **Clean up:** remove `/api/inbound/json` and `/api/inbound/xml`, which this replaces. Update the README, samples and Docker Compose.

Not touched: the database tables, Terraform and the GitHub workflows.
