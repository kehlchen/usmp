---
name: web-api-security
description: Use when implementing the optional dashboard API, public/private endpoints, authentication, or admin UI integration.
---


# Web API security rules

- Keep the dashboard optional; the plugin must work without it.
- API layer is the only web-facing interface; never expose direct database access.
- Public routes are read-only by default.
- Admin actions require authenticated, least-privilege authorization.
- Validate all inputs and IDs; rate-limit writes.
- Use request IDs, audit logs, replay/idempotency protection, and clear error responses.
- Do not leak secrets, file paths, SQL, stack traces, or undiscovered Secret Goal details.
- Define API versioning and compatibility policy.
- Use TLS in production; do not store plaintext tokens in repository files.
