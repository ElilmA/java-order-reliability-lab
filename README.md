# Java Order Reliability Lab

A clean-room Spring Boot case study for order concurrency, idempotency,
timeout cancellation, complaint deduplication, and invoice transaction
consistency. It uses only synthetic business data and does not copy company
source, schemas, or customer information.

> GitHub is the canonical source. Any Gitee repository with the same name is a
> read-only mirror.

## Reliability evidence

- 24 concurrent create requests produce one order and one `created=true` result
- 16 concurrent timeout cancellations produce one state transition
- 20 duplicate complaint submissions produce one complaint
- sequential retries return the existing order rather than creating another
- invoice and order state commit together
- a synthetic failure after both invoice/order persistence proves full rollback
- keyed lock timeout and interrupt-safe release are covered by a unit test

Current suite: 7 tests, including multithreaded Spring/JPA integration tests.

## Architecture

```mermaid
flowchart LR
  API[Spring REST API] --> OS[Order service]
  API --> CS[Complaint service]
  API --> IS[Invoice service]
  OS --> L[Keyed lock boundary]
  CS --> L
  IS --> L
  OS --> TX[TransactionTemplate]
  CS --> TX
  IS --> TX
  TX --> DB[(JPA database)]
  DB --> U[Unique constraints + optimistic version]
```

The lock improves contention behaviour and error clarity. Database constraints
remain the final correctness boundary. The service catches a multi-writer
unique-key race in a new transaction and returns the already-created resource.

## API

All data is synthetic. Tenant context is supplied with `X-Tenant-Id`.

```text
POST /api/orders
POST /api/orders/{orderId}/timeout-cancel
POST /api/orders/{orderId}/complaints
POST /api/orders/{orderId}/invoice
```

Example order body:

```json
{
  "customerId": "customer-1",
  "clientRequestId": "checkout-001",
  "amount": 199.00
}
```

## Run

Requirements: Java 17 and Maven 3.9.

```bash
mvn -B -ntp verify
mvn spring-boot:run
```

The demo uses an in-memory H2 database. Replace both H2 and `LocalKeyLock` for
a real multi-instance deployment.

## Design choices

- `TransactionTemplate` makes retry boundaries explicit and avoids querying
  from a transaction already marked rollback-only after a unique-key race.
- Lock keys include tenant and business identity, so unrelated requests do not
  serialize globally.
- Invoice failure injection occurs after both entities are flushed; the test
  proves the transaction still removes the invoice and restores the order.
- External side effects would require an outbox; they are intentionally absent
  from this database-consistency lab.

Read the [threat model](docs/threat-model.md) and [security policy](SECURITY.md).

## License

MIT © 2026 Le Li
