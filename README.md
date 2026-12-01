# payments

Owned by the **Booking** team (`tripforge-booking` namespace). Java 17, Spring Boot 3.3.5.

payments charges and refunds the customer's card through the payment provider, and publishes
`payment.refunded`. The provider is outside TripForge; payments reaches it over HTTP at `PROVIDER_URL`.

## API

| Endpoint | |
|---|---|
| `POST /charges` | `{bookingId, customerId, amount, currency, cardToken}` → **201** with the charge; `status` is `APPROVED` or `DECLINED` (with `declineCode`). **502** when the provider fails (the charge is kept as `FAILED`). |
| `GET /charges/{id}` | the charge: status, amount, refunded amount |
| `POST /refunds` | `{chargeId, amount?, reason}` → **201** with the refund (no amount = the rest of the charge); publishes `payment.refunded`. 409 if the charge is not refundable or the amount exceeds what is left; 502 when the provider fails. |

A charge is stored as `PENDING` before the provider is called, then `APPROVED`, `DECLINED` or `FAILED`;
refunds move it to `PARTIALLY_REFUNDED` or `REFUNDED`.

## provider-sim (test environments)

In test environments the provider is simulated by `provider-sim`, served by this same application under
`/sim` and called through `PROVIDER_URL` (perf: `http://localhost:8080/sim`) exactly like the real provider.

| Endpoint | |
|---|---|
| `POST /sim/charges` | `{reference, amount, currency, cardToken}` → `{id, outcome: APPROVED\|DECLINED, declineCode}` |
| `POST /sim/refunds` | `{chargeRef, amount, currency, reference}` → `{id, outcome: SUCCEEDED}` |

Behaviour from config (`provider-sim.*`): `decline-rate` (share of charges declined, default 0.05),
`slow-rate` and `slow-delay` (share of answers that are slow and by how much, default 0.02 / 3s),
`latency` (every answer, default 20ms). Card token `tok_decline` is always declined. When `api-key` is set,
calls must send `Authorization: Bearer <key>`. `provider-sim.enabled: false` removes the endpoints.

## Events (Kafka)

Publishes `payment.refunded`, keyed by booking id:
`{eventId, refundId, chargeId, bookingId, customerId, amount, currency, reason, refundedAt}`.

## Configuration

| Env / property | |
|---|---|
| `PROVIDER_URL` | the payment provider's base URL (`payments.provider.url`) |
| `payments.provider.connect-timeout`, `.read-timeout`, `.max-attempts` | calls to the provider: 1s / 2s; a call that times out or loses its connection is made again, 3 attempts in all |
| `PROVIDER_API_KEY` | secret (`tripforge/perf/payments/provider`, property `api-key`): sent to the provider, and checked by provider-sim |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL; secret `DB_USERNAME`, `DB_PASSWORD` (`tripforge/perf/payments/db`) |
| `KAFKA_BOOTSTRAP` | set by the platform |
| `provider-sim.enabled`, `.decline-rate`, `.slow-rate`, `.slow-delay`, `.latency` | provider-sim behaviour |

Actuator on port 8080 (`health` with probes, `info`, `env`, `prometheus`); JSON logs with the trace id.

## Build

```
mvn -B -ntp verify   # with a JDK 17 as JAVA_HOME; target/app.jar
```
