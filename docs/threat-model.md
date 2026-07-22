# Threat model

## Protected invariants

- One order for one `(tenant, customer, client request)` idempotency key
- One complaint for one `(tenant, order, complaint type)` key
- One invoice per order
- Order and invoice state commit or roll back together
- Timeout cancellation changes an order at most once

## Threats and controls

| Threat | Control |
|---|---|
| Duplicate requests | Database unique constraints plus keyed critical sections |
| Lost lock ownership | Bounded wait, `finally` unlock, interrupt preservation, and lock cleanup |
| Concurrent stale updates | JPA optimistic version on orders and state-transition guards |
| Cross-tenant access | Tenant is part of repository lookups and deduplication keys |
| Partial invoice write | One database transaction and an injected failure regression test |
| Duplicate complaint submission | Complaint-specific keyed lock and unique constraint |
| Unknown timeout outcome | Idempotent cancellation result reports whether state changed |

## Explicit limits

- `LocalKeyLock` coordinates one JVM only. Production replicas need Redis,
  database advisory locks, or another fencing-capable distributed mechanism.
- The H2 demo is not a substitute for concurrency testing against the target
  production database.
- Authentication, payment processing, tax validation, and PII storage are out
  of scope; the API is intentionally a reliability laboratory.

