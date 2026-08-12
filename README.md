# PayFlow — Payment Collection SaaS (MVP)

A portfolio-grade, full-stack payment collection platform. Merchants create payment
requests, generate shareable payment links, and receive **simulated** payments through a
standalone mock payment gateway that reports results back via signed webhooks.

```
React Frontend  :5173  ──►  Spring Boot Backend :8080  ──►  PostgreSQL host :5433
                                        │                    Redis :6379 (cache)
                                        └──►  Mock Payment Gateway :8081
```

## Tech stack

| Layer     | Technology |
|-----------|------------|
| Frontend  | React 18, TypeScript, Vite, React Router, Axios |
| Backend   | Java 17, Spring Boot 3.3, Spring Security, Spring Data JPA, Bean Validation |
| Auth      | JWT (jjwt), BCrypt password hashing |
| Database   | PostgreSQL 16 (host port 5433), Flyway migrations |
| Cache     | Redis (dashboard stats, fail-open) |
| Gateway   | Standalone Spring Boot app simulating an external payment provider |
| APIs      | OpenAPI/Swagger at `/swagger-ui.html`, actuator health at `/actuator/health` |
| Tests     | JUnit 5, Mockito, MockMvc + Testcontainers |

## Repository layout

```
payflow/
├── backend/                  Spring Boot API (port 8080)
├── mock-payment-gateway/     Simulated payment provider (port 8081)
├── frontend/                 React + Vite SPA (port 5173)
├── database/                 docker-compose for PostgreSQL + Redis
├── docs/
├── .env.example              All environment variables
└── README.md
```

## Prerequisites

- **Java 17+**
- **Maven 3.8+**
- **Node 18+** and npm
- **Docker** (for local PostgreSQL/Redis and the integration tests)

## Quick start (local)

### 1. Start infrastructure

```bash
docker compose -f database/docker-compose.yml up -d
```

This starts PostgreSQL (`payflow`/`payflow`) on host port **5433** (mapped from the
container's 5432, to avoid clashing with any existing local Postgres) and Redis on
`:6379`.

### 2. Start the Mock Payment Gateway (terminal 1)

```bash
cd mock-payment-gateway
mvn spring-boot:run
```

Runs on **http://localhost:8081**.

### 3. Start the backend (terminal 2)

```bash
cd backend
mvn spring-boot:run
```

- Runs on **http://localhost:8080**
- Flyway applies migrations automatically; demo users are seeded on first boot.
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health check: http://localhost:8080/actuator/health

### 4. Start the frontend (terminal 3)

```bash
cd frontend
npm install
npm run dev
```

Runs on **http://localhost:5173**.

### Demo accounts (dev seed)

| Role     | Email                | Password     |
|----------|----------------------|--------------|
| Merchant | merchant@payflow.dev | Password@123 |
| Admin    | admin@payflow.dev    | Admin@123    |

## End-to-end flow

1. Sign in as the demo merchant (or register a new account).
2. **Create Payment** (amount, customer, description) → a payment link is generated, e.g. `http://localhost:5173/pay/PF8A91X72`.
3. Open the link (or copy it to an incognito window) → the customer sees the merchant, amount and description.
4. Click **Pay Now** → the backend initiates the payment with the Mock Gateway.
5. An inline dialog lets you **Simulate Success** or **Simulate Failure**.
6. The gateway delivers a signed webhook to the backend, which validates the signature,
   amount/currency, and the state machine, then updates the transaction.
7. Back on the merchant dashboard the transaction shows **Success** (or **Failed**),
   and the dashboard stats/today’s collections refresh.

## API overview

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST   | `/api/v1/auth/register` | public | Register a merchant |
| POST   | `/api/v1/auth/login` | public | Login → JWT |
| GET    | `/api/v1/auth/me` | bearer | Current user |
| POST   | `/api/v1/payments` | merchant | Create a payment request + link |
| GET    | `/api/v1/payments/{id}` | merchant | One payment |
| GET    | `/api/v1/transactions` | merchant | Transactions (paged, filterable by status/date) |
| GET    | `/api/v1/transactions/{id}` | merchant | Transaction detail (owner-scoped) |
| GET    | `/api/v1/dashboard` | merchant | Dashboard stats + recent transactions |
| GET    | `/api/v1/public/payments/{ref}` | public | Customer-safe payment view |
| POST   | `/api/v1/public/payments/{ref}/initiate` | public | Start gateway payment |
| POST   | `/api/v1/public/payments/{ref}/simulate` | public | Simulate SUCCESS/FAILURE |
| POST   | `/api/v1/webhooks/payment` | signature | Gateway callback (HMAC-SHA256) |
| GET    | `/api/v1/admin/merchants` | admin | List merchants |
| GET    | `/api/v1/admin/transactions` | admin | All transactions |
| GET    | `/api/v1/admin/stats` | admin | System stats |
| GET    | `/actuator/health` | public | Health check |

Errors are returned consistently as:

```json
{
  "timestamp": "2026-08-09T18:30:00Z",
  "status": 409,
  "code": "INVALID_PAYMENT_STATE",
  "message": "Payment cannot transition from SUCCESS to CREATED.",
  "path": "/api/v1/webhooks/payment"
}
```

## Payment state machine

```
CREATED → INITIATED → PENDING → SUCCESS
                    │    │
                    └─► FAILED
              INITIATED → SUCCESS  (gateway final result, no PENDING step)
```

The backend rejects any transition outside this machine (e.g. `SUCCESS → CREATED`).

## Webhook security & idempotency

- The mock gateway signs each callback body with **HMAC-SHA256** using the shared
  `PAYFLOW_WEBHOOK_SECRET` and sends it in the `X-PayFlow-Signature` header.
- The backend verifies the signature (constant-time) before processing.
- Processing is **idempotent**: a repeated callback for an already-final payment with the
  same outcome is acknowledged without mutating anything. Amount/currency mismatches and
  invalid state transitions are rejected.

## Testing

Backend (unit + integration via Testcontainers; Docker must be running):

```bash
cd backend
mvn test
```

Integration tests cover: authentication, payment creation → SUCCESS and → FAILURE,
duplicate webhooks, invalid signatures, wrong amount, invalid state, and cross-merchant
access. Frontend type-checks via `npm run build` (includes `tsc`).

## Configuration

All secrets come from environment variables (see `.env.example`). Dev defaults live in
`application-dev.yml` (active by default). Production would override via:

```
DB_URL  DB_USERNAME  DB_PASSWORD  JWT_SECRET
PAYFLOW_WEBHOOK_SECRET  MOCK_GATEWAY_URL  FRONTEND_BASE_URL  BACKEND_BASE_URL
```

Sensitive values are never hardcoded in the repository.

## Production notes

- `/actuator/health` is exposed for load balancers and monitoring.
- A correlation id (`X-Correlation-Id`) is attached to every request and appears in logs.
- The backend, gateway, database and Redis run as independent processes, so they can later
  be split across servers/VMs (web server, app servers, DB) behind Apache + HTTPS as part
  of the infrastructure phase.
