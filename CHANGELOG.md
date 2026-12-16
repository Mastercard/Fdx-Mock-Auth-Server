# Changelog

## [Unreleased]
### Licensing
- Corrected the README license statement: the project is licensed under the Apache License, Version 2.0 (previously stated "does not have any specific licensing").
- Added the project copyright notice to `NOTICE.md`, Apache-2.0 `<licenses>`/`<organization>` metadata to `pom.xml`, the Apache-2.0 license to the OpenAPI (Swagger) info, and `"license": "Apache-2.0"` to the consent UI `package.json`.
- Scoped the JaCoCo runtime agent (EPL-2.0) to `test` so it is no longer packaged into the application jar or Docker image.

### Login and consent experience
- Consent decisions are submitted as soon as the user selects Approve or Deny and the browser returns to the recipient straight away (previously a confirmation screen waited for a click or a 5-second timer, and the decision was not recorded until then). Removed the "Step 1/2/3" labels above the consent card headings.
- Redesigned the login and consent screens to the Mastercard Open Finance branded UI (React/Vite).
- Added a local-only, on-screen OTP login demo for the new `fdxotpuser` user: after the password step a six-digit code is shown and must be verified to complete sign-in. Codes expire after two minutes and are single-use, five wrong attempts require a fresh password login, and resend is available after 30 seconds. This is a local two-step UI simulation enabled only under the `local` profile, not real two-factor authentication; existing users and non-local profiles are unaffected.

### Consent API aligned to FDX v6.5
- Error responses on `/fdx/v6/consents` use FDX numeric codes: `401` (Invalid Input), `603` (Authentication failed), `403` (Forbidden), `1107` (Data not found) and `409` (Conflict), replacing `INVALID_INPUT`, `UNAUTHORIZED`, `NOT_FOUND` and `CONFLICT`.
- Revoking another recipient's or customer's consent now returns 403; reads keep returning 404.
- Consent `status` is limited to `ACTIVE`, `EXPIRED` and `REVOKED`; any other stored state is reported as `REVOKED`.
- Revoking an expired consent returns 409; `reason: OTHER` now requires `otherReason`.
- Revocation history is stored as lifecycle events (new `consent_revocation_event` table), each with its own timestamp; the status change and its event are written atomically and only from ACTIVE, so concurrent revocations record one event and the other request gets 409.
- Consent grants include HATEOAS `links`.

### Build and license review follow-ups (MR !8)
- JaCoCo now uses the on-the-fly `prepare-agent` for tests instead of offline instrumentation, so `mvn spring-boot:run` works again and no JaCoCo runtime is needed by the application (the `org.jacoco.agent` dependency is removed).
- Forked Spring Authorization Server files now carry a "Modified by Mastercard" notice (Apache License 2.0, section 4(b)); `NOTICE.md` upstream copyright aligned to 2020-2024.

## [1.2.0] - October 2026
### FDX v6.5 alignment
- Dynamic Client Registration (`POST`/`GET`/`PUT /register`) now requires an authenticated registrar `client_credentials` token.
- Consent duration support (`TIME_BOUND` / `PERSISTENT` / `ONE_TIME`) supplied via the RAR `authorization_details`, with validation of duration and lookback periods.
- Consent revocation and revocation-history endpoints with owner authorization; ISO-8601 timestamps on consent-grant and consent-revocation responses.
- FAPI request validation, including a mandatory UUID `x-fapi-interaction-id`.
- Hardened consent persistence and authorization lookups with additional null-safety guards.

## [1.1.0] - May 2025
### FDX 6.4
- Updated Dynamic Client Registration (client register/update) endpoints for FDX 6.4.

## [1.0.0] - July 2024
- Launched the FDX Mock Authorization Server API with OAuth 2.0 and OpenID Connect (OIDC) industry-standard protocol for authorization.
