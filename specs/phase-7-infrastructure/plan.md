# Phase 7: Infrastructure to show - plan

1. **Terraform:** HTTPS with a domain as a setting, today's settings of the app, the secrets, and the trust for the approved release.
2. **Database connection:** a setting without a default says how strictly the app checks the certificate. On AWS fully.
3. **Exceptions:** take out those that are solved. The rest get a new reason and a new end date.
4. **Check:** the settings the app cannot start without are compared with the Terraform.
5. **Plan:** Terraform tests itself with a simulated AWS, without a login. Keep the plan as a text.
6. **Load:** `scripts/load.sh` with two copies of the app.
7. **Page:** `docs/aws.md` with the drawings, the cost and OCI. Sections 2 to 4 of the README move there.

Never: `terraform apply`, or a login to AWS.
