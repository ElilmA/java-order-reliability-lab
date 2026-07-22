# Security policy

Use GitHub private vulnerability reporting. Do not submit production order,
complaint, invoice, identity, or credential data.

This repository is a clean-room reliability lab. Every tenant, customer,
request, tax identity, and business event in tests is synthetic. The local lock
implementation demonstrates ownership and timeout semantics; a multi-instance
deployment must replace it with a distributed lock or a database-native
coordination strategy while retaining the unique constraints.

See [docs/threat-model.md](docs/threat-model.md).

