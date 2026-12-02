# ADR 0003: Keycloak with Spring BFF

Status: Accepted
Date: 2026-11-24

## Context

Custom JWT authentication in the current application has hardcoded secrets, default credentials, stale sessions, and browser token storage. Building MFA, password reset, lockout, and future SSO would be risky and expensive.

## Decision

Use Keycloak for identity and Spring Boot as a Backend for Frontend:

- OIDC authorization code flow with PKCE.
- BFF session cookie, HttpOnly/Secure/SameSite.
- CSRF protection.
- No access or refresh tokens in browser storage.
- Keycloak handles MFA, password policy, lockout, recovery.
- App handles fine-grained permissions and data scopes.

## Consequences

- Additional Keycloak service and configuration.
- Stronger security and future SSO/SAML/SCIM path.
- BFF simplifies frontend token handling.
- Keycloak must be backed up and monitored.

## Alternatives Rejected

- Custom JWT: security risk and reinvented identity.
- SPA tokens in localStorage: XSS exposure.
- External identity SaaS: conflicts with self-hosted/no-purchase constraint.
