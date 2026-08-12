# PayFlow — MVP Product & Engineering Specification

## 1. Purpose

Build a portfolio-grade payment collection SaaS called **PayFlow**.

PayFlow allows merchants to:

- Create payment requests
- Generate shareable payment links
- Allow customers to make simulated payments
- Track payment/transaction status
- Receive payment callbacks/webhooks
- View transaction history
- View basic payment statistics

The application must be implemented as a **proper full-stack application**, not as a toy/demo CRUD application.

The infrastructure/deployment portion will be handled separately after the application is complete. The coding agent must focus primarily on delivering a clean, functional, production-quality application.

---

# 2. Technology Stack

## Frontend

- React
- TypeScript
- Vite
- React Router
- Axios
- Modern responsive UI
- Prefer a clean component architecture

## Backend

- Java 17+
- Spring Boot 3.x
- Spring Web
- Spring Security
- Spring Data JPA
- Bean Validation
- Lombok if useful
- JWT authentication
- REST APIs

## Database

- PostgreSQL preferred
- Flyway for database migrations

## Supporting services

- Redis for caching/session-related use cases where appropriate
- Mock Payment Gateway as a separate backend module/service

## Testing

- JUnit 5
- Mockito
- Spring Boot integration tests
- Frontend tests where practical

---

# 3. Architecture

Use a clean separation:

```text
payflow/
├── frontend/
├── backend/
├── mock-payment-gateway/
├── database/
└── docs/
```

Logical architecture:

```text
React Frontend
      |
      | REST API
      v
Spring Boot Backend
      |
      +------ PostgreSQL
      |
      +------ Redis
      |
      +------ Mock Payment Gateway
```

The backend must not depend on frontend-specific behavior.

The Mock Payment Gateway must behave like an external service.

---

# 4. Core User Roles

Implement two roles:

## MERCHANT

Can:

- Register
- Login
- View dashboard
- Create payment requests
- Generate payment links
- View transactions
- View individual transaction details

## ADMIN

Can:

- Login
- View merchants
- View transactions
- View system-level payment statistics

Admin functionality can remain basic for MVP.

---

# 5. Authentication

Implement:

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
GET  /api/v1/auth/me
```

Use JWT authentication.

Registration fields:

- name
- email
- mobile
- password
- businessName

Login:

- email
- password

Passwords must never be stored in plain text.

Use BCrypt or an equivalent secure password hashing mechanism.

JWT should contain:

- user/merchant ID
- role
- expiry

Protected endpoints must reject unauthenticated requests.

---

# 6. Merchant Model

Create a merchant/user model containing at minimum:

```text
id
businessName
name
email
mobile
passwordHash
role
status
createdAt
updatedAt
```

Possible statuses:

```text
ACTIVE
INACTIVE
```

Email must be unique.

Mobile should have reasonable validation.

---

# 7. Payment Request

A merchant can create a payment request.

Example:

```text
Amount: ₹1500
Customer Name: Rajesh
Customer Email: rajesh@example.com
Customer Mobile: 9876543210
Description: Laptop Repair
```

API:

```http
POST /api/v1/payments
```

Request:

```json
{
  "amount": 1500.00,
  "currency": "INR",
  "customerName": "Rajesh",
  "customerEmail": "rajesh@example.com",
  "customerMobile": "9876543210",
  "description": "Laptop Repair"
}
```

Response:

```json
{
  "paymentId": "PF...",
  "status": "CREATED",
  "amount": 1500.00,
  "currency": "INR",
  "paymentUrl": "http://localhost:5173/pay/PF..."
}
```

---

# 8. Payment State Machine

Payment states:

```text
CREATED
   |
   v
INITIATED
   |
   +---------> FAILED
   |
   v
PENDING
   |
   +---------> SUCCESS
   |
   +---------> FAILED
```

Do not allow arbitrary status transitions.

The backend must validate state transitions.

For example:

```text
SUCCESS → CREATED
```

must not be allowed.

---

# 9. Payment Link

Every payment request should generate a unique public payment reference.

Example:

```text
PF8A91X72
```

Public URL:

```text
/pay/PF8A91X72
```

API:

```http
GET /api/v1/public/payments/{paymentReference}
```

This endpoint must not require merchant authentication.

It should return only information safe for the customer to see.

Example:

```json
{
  "paymentReference": "PF8A91X72",
  "businessName": "ABC Services",
  "amount": 1500.00,
  "currency": "INR",
  "description": "Laptop Repair",
  "status": "CREATED"
}
```

Never expose:

- password hashes
- internal IDs unnecessarily
- JWTs
- sensitive merchant information

---

# 10. Customer Payment Page

Frontend route:

```text
/pay/:paymentReference
```

Display:

- Merchant/business name
- Amount
- Currency
- Description
- Payment reference
- Payment status

Button:

```text
Pay Now
```

When clicked, initiate the payment with the Mock Payment Gateway.

---

# 11. Mock Payment Gateway

Build a separate service/module that behaves like an external payment provider.

Suggested port:

```text
8081
```

PayFlow backend:

```text
8080
```

Mock gateway:

```text
8081
```

Flow:

```text
Customer
   |
   v
PayFlow
   |
   | initiate payment
   v
Mock Payment Gateway
   |
   | simulated payment page
   v
Customer
   |
   | Pay
   v
Mock Gateway
   |
   | callback/webhook
   v
PayFlow
```

---

# 12. Mock Gateway APIs

Initiate:

```http
POST /api/v1/gateway/payments
```

Request:

```json
{
  "paymentReference": "PF8A91X72",
  "amount": 1500.00,
  "currency": "INR",
  "callbackUrl": "http://localhost:8080/api/v1/webhooks/payment"
}
```

Response:

```json
{
  "gatewayTransactionId": "GW...",
  "status": "INITIATED",
  "paymentUrl": "http://localhost:8081/pay/GW..."
}
```

Customer opens:

```text
http://localhost:8081/pay/GW...
```

Mock payment page should provide:

```text
[ Simulate Success ]

[ Simulate Failure ]
```

---

# 13. Payment Callback/Webhook

Mock Gateway sends:

```http
POST /api/v1/webhooks/payment
```

Example:

```json
{
  "gatewayTransactionId": "GW123456",
  "paymentReference": "PF8A91X72",
  "amount": 1500.00,
  "currency": "INR",
  "status": "SUCCESS",
  "timestamp": "2026-08-09T18:30:00Z"
}
```

Backend must:

1. Validate the request
2. Identify the payment
3. Validate amount/currency
4. Validate current payment state
5. Update transaction status
6. Store gateway transaction ID
7. Return a successful HTTP response

---

# 14. Webhook Security

Implement basic webhook security.

Mock Gateway should send a signature header:

```text
X-PayFlow-Signature
```

Generate the signature using HMAC-SHA256.

The backend must verify it.

The secret must come from configuration/environment variables.

Do NOT hardcode secrets.

Example configuration:

```text
PAYFLOW_WEBHOOK_SECRET
```

---

# 15. Idempotency

Webhook processing must be idempotent.

If the same successful callback is received twice:

```text
Callback #1 → SUCCESS
Callback #2 → SUCCESS
```

the second callback must not create another transaction or corrupt the existing transaction.

Store a unique gateway transaction/reference where appropriate.

---

# 16. Transaction Model

Create a transaction table/model containing at minimum:

```text
id
paymentReference
merchantId
amount
currency
customerName
customerEmail
customerMobile
description
status
gatewayTransactionId
paymentMethod
createdAt
updatedAt
completedAt
```

Use appropriate indexes.

Recommended indexes:

```text
paymentReference
merchantId
gatewayTransactionId
status
createdAt
```

---

# 17. Transaction APIs

Merchant transaction list:

```http
GET /api/v1/transactions
```

Support:

- pagination
- status filtering
- date filtering if practical
- sorting

Individual transaction:

```http
GET /api/v1/transactions/{id}
```

Merchant must only be able to access their own transactions.

---

# 18. Dashboard

Merchant dashboard should display:

```text
Total Transactions
Successful Payments
Pending Payments
Failed Payments
Total Successful Amount
```

Include a recent transactions table.

Example:

```text
Today's Collections
₹48,250

Successful     Pending     Failed
42             3           2
```

---

# 19. Frontend Routes

Implement:

```text
/login
/register
/dashboard
/payments
/payments/create
/payments/:id
/pay/:paymentReference
/profile
/admin
```

Protected merchant routes must require authentication.

Public payment routes must remain accessible without login.

---

# 20. UI Requirements

Create a professional SaaS-style interface.

Requirements:

- Responsive design
- Desktop-first dashboard
- Mobile-friendly public payment page
- Navigation sidebar/header
- Loading states
- Empty states
- Error states
- Success notifications
- Form validation
- Confirmation dialogs where appropriate

Do not make it look like a generic tutorial application.

---

# 21. Backend Structure

Use a clean layered structure:

```text
controller
service
repository
entity
dto
mapper
security
exception
config
integration
```

Example:

```text
PaymentController
PaymentService
PaymentRepository
PaymentEntity
PaymentRequest
PaymentResponse
PaymentGatewayClient
```

Do not put business logic directly in controllers.

---

# 22. Error Handling

Implement global exception handling.

Return consistent API errors.

Example:

```json
{
  "timestamp": "2026-08-09T18:30:00Z",
  "status": 400,
  "code": "INVALID_PAYMENT_STATE",
  "message": "Payment cannot be completed from the current state.",
  "path": "/api/v1/payments/PF123"
}
```

Handle:

- Validation errors
- Authentication errors
- Authorization errors
- Resource not found
- Invalid state transitions
- Duplicate resources
- Gateway failures
- Unexpected server errors

Do not expose stack traces to API consumers.

---

# 23. Configuration

Use environment-based configuration.

Never hardcode:

- Database passwords
- JWT secret
- Webhook secret
- API credentials

Use:

```text
application.yml
application-dev.yml
application-test.yml
```

Environment variables should override sensitive configuration.

Example:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
JWT_SECRET
PAYFLOW_WEBHOOK_SECRET
MOCK_GATEWAY_URL
```

---

# 24. Database Migrations

Use Flyway.

Create migrations such as:

```text
V1__create_users.sql
V2__create_payments.sql
V3__create_indexes.sql
```

Database schema must be reproducible from migrations.

Do not rely on manually created tables.

---

# 25. API Documentation

Add OpenAPI/Swagger.

Document:

- Authentication
- Payment APIs
- Transaction APIs
- Public payment APIs
- Webhook API
- Admin APIs

---

# 26. Health Endpoint

Expose:

```http
GET /actuator/health
```

The application should return a useful health response.

This endpoint will later be used during the infrastructure phase for:

- Apache testing
- Load balancer health checks
- Monitoring
- Deployment validation

---

# 27. Logging

Implement structured and useful application logging.

Log:

- Request correlation ID
- Payment reference
- Gateway transaction ID
- Important state transitions
- Webhook receipt
- Webhook processing result
- Gateway communication errors

Do NOT log:

- passwords
- JWT secrets
- webhook secrets
- sensitive credentials

---

# 28. Testing

Implement meaningful tests.

At minimum:

### Unit tests

- Payment state transitions
- Payment creation
- Webhook processing
- Signature validation
- Idempotency

### Integration tests

- Authentication
- Payment creation
- Public payment retrieval
- Webhook processing
- Database persistence

### Important scenarios

Test:

```text
Payment creation → SUCCESS
Payment creation → FAILURE
Duplicate webhook
Invalid webhook signature
Wrong amount
Invalid payment state
Unauthorized transaction access
```

---

# 29. Local Development

The application must be runnable locally with clear instructions.

Expected local architecture:

```text
Frontend             :5173
Backend              :8080
Mock Gateway         :8081
PostgreSQL            :5432
Redis                 :6379
```

Provide:

```text
README.md
.env.example
database setup instructions
frontend setup instructions
backend setup instructions
mock gateway setup instructions
```

---

# 30. Initial Data

Provide a development seed mechanism.

Create:

```text
Demo Merchant
Demo Admin
```

with clearly documented development credentials.

Never use real credentials.

---

# 31. Definition of Done

The coding phase is complete only when the following flow works end-to-end:

```text
Merchant
   ↓
Register/Login
   ↓
Dashboard
   ↓
Create Payment
   ↓
Payment Link Generated
   ↓
Customer Opens Link
   ↓
Customer Clicks Pay
   ↓
Mock Payment Gateway
   ↓
Simulate Success
   ↓
Webhook → PayFlow
   ↓
Transaction Updated
   ↓
Merchant Dashboard Shows SUCCESS
```

The failure flow must also work:

```text
Customer
   ↓
Mock Gateway
   ↓
Simulate Failure
   ↓
Webhook
   ↓
PayFlow
   ↓
Transaction = FAILED
```

---

# 32. Coding Agent Instructions

The coding agent should:

1. Inspect the existing repository before making changes.
2. Create the project structure cleanly.
3. Implement the backend and frontend.
4. Implement the Mock Payment Gateway.
5. Implement database migrations.
6. Implement authentication and authorization.
7. Implement tests.
8. Run builds and tests.
9. Fix compilation/test failures.
10. Provide clear local setup instructions.
11. Ensure the complete payment flow works locally.

Prefer working, simple, maintainable implementations over unnecessary complexity.

Do not introduce microservices unless required by this specification.

Keep the architecture modular so infrastructure can later separate components into different Linux VMs/servers.

---

# 33. IMPORTANT — Infrastructure Scope

The coding agent must **NOT** spend significant time implementing the infrastructure phase.

Do NOT prematurely implement:

- Cloud infrastructure
- Kubernetes
- Terraform
- Production load balancers
- DMZ configuration
- Production firewall configuration
- Production Apache configuration
- Production DNS
- Production TLS
- Complex CI/CD infrastructure

Those will be implemented **manually as a separate infrastructure learning phase**.

The application should, however, be designed so that these components can be introduced later.

The future target architecture is:

```text
                         INTERNET
                            |
                           DNS
                            |
                         FIREWALL
                            |
                           DMZ
                            |
                    REVERSE PROXY
                       (Apache)
                       /      \
                      /        \
               Web Server     Load Balancer
                                |
                         +------+------+
                         |             |
                     App Server 1  App Server 2
                         |             |
                         +------+------+
                                |
                             Database
```

The infrastructure phase will be performed manually on Linux VMs.

---

# 34. Final Principle

The application must be **good enough to be a legitimate portfolio project**.

Do not intentionally make the software poor simply because the primary learning objective after this phase is infrastructure.

The coding phase should produce a clean, functional, testable payment SaaS.

After the Definition of Done is reached:

**STOP FEATURE DEVELOPMENT.**

The next phase will be:

```text
Linux VM
   ↓
Linux administration
   ↓
Networking
   ↓
Web/App server separation
   ↓
Apache reverse proxy
   ↓
HTTPS
   ↓
Firewall
   ↓
DMZ
   ↓
Load balancing
   ↓
Docker
   ↓
CI/CD
   ↓
Monitoring
   ↓
Cloud deployment
```

The goal of the project is to demonstrate both:

**Strong Software Engineering + Strong Production Infrastructure Understanding.**