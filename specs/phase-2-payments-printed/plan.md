# Phase 2: Payments printed - plan

1. **Core:** the payment with its rules, the three results, and the port through which a payment leaves.
2. **Hotels:** the setting that says which Opera a hotel uses. No hotel names in the code.
3. **Payment in:** the endpoint, strict about unknown fields.
4. **Fake Operas:** both payment calls added to the fake, each remembering its references.
5. **Payment out:** one sender for OHIP (JSON) and one for OWS (SOAP), with time limits.
6. **Demo:** settings in Docker Compose, two sample payments, README.
7. **End to end:** one script that starts the real images, sends every sample and checks the console. Later phases add their own scenes.

Not touched: the database, Terraform and the GitHub workflows.
