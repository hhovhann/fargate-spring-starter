# Phase 7: Infrastructure to show - plan

1. **Terraform:** HTTPS with a domain as a setting, today's settings of the app, the secrets, and the trust for the approved release.
2. **Database connection:** the app checks the certificate when a setting says so. On AWS it does, in the demo it does not.
3. **Exceptions:** take out those that are solved. The rest get a new reason and a new end date.
4. **Check:** the settings the app cannot start without are compared with the Terraform.
5. **Plan:** run `terraform plan` with the owner's login. It only reads. Keep the result without account numbers.
6. **Load:** `scripts/load.sh` with two copies of the app.
7. **Page:** `docs/aws.md` with the drawings, the cost and OCI. Sections 2 to 4 of the README move there.

Never: `terraform apply`.
