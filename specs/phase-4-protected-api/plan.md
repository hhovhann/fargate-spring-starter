# Phase 4: Protected API - plan

1. **Keys:** the setting with name, fingerprint and permissions of each caller. The app refuses to start with bad ones.
2. **Check:** Spring Security reads the header and decides by the table in the requirements. Everything else is closed.
3. **Audit:** one line for each refused call and each accepted change, on its own logger.
4. **Swagger:** the page with an **Authorize** button, switched on in the demo only.
5. **Demo:** keys in Docker Compose, README and both scripts.

Not touched: the database, Terraform and the GitHub workflows.
