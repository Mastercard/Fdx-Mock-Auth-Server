
# FDX Authorization Server

#### Mastercard Developer Hub for FDX APIs documentation: https://developer.mastercard.com/fdx-dev-hub/documentation

## Description
This is a **mock FDX Authorization Server** for development, integration testing and reference. It implements OAuth 2.0 and OpenID Connect (OIDC) flows to issue, validate and manage the tokens used by FDX recipient applications. API responses are **aligned to the Financial Data Exchange (FDX) v6.5 standard for the flows implemented here**. It is **not** a certified or production-grade implementation and does not cover every v6.5 endpoint or optional field.

> ### ⚠️ Disclaimer / Scope
> This project is a **reference / sandbox mock — not a production service** — and must not be deployed as-is. It intentionally makes simplifications that are unsafe for production:
> - The JWT **signing key material is committed in this repository** (`src/main/resources/dh`, `src/main/resources/dr`), so issued tokens can be trivially forged. There is no secure key management.
> - **CSRF protection is disabled** to simplify API testing, except for the local demo OTP actions.
> - The default profile uses an **in-memory H2 database**; data is not persisted across restarts.
> - It demonstrates FDX-aligned flows; it is not hardened for security, scale or regulatory compliance.

### Consent authorization and token lifecycle

Public consent GET, revocation PUT and revocation-history GET authorize the stored recipient owner before returning or changing data. Customer tokens must bind the requested `fdxConsentId`, recipient `client_id` (with legacy single-audience fallback) and customer subject. An actual active `client_credentials` authorization may manage only its recipient's own consents; a registrar has no global consent privileges. Cross-owner reads return 404 (code `1107`), cross-owner revocation returns 403 (code `403`, as listed by the FDX v6.5 Consent API), and customer tokens without consent binding return 401 (code `603`). Revoked/expired consent metadata and history remain readable by their authorized owner until token expiry.

Token issuance and refresh require an unexpired, non-revoked persisted consent. Revocation removes the OAuth authorization, invalidating refresh/introspection; the resource server also checks the authoritative consent on every public data request, so already-issued JWTs cannot keep reading after consent revocation/expiry. Both servers must be reachable, and `mock.auth.server.url` in the resource server must identify this trusted auth server.

Registration validates array types/string entries for `redirect_uris`, `grant_types` and `response_types`. This mock supports `authorization_code`, `client_credentials`, `refresh_token` and response type `code`; redirect URI fragments are rejected as invalid client metadata (400).

**Dynamic Client Registration now requires authentication.** `POST /register`, `GET /register/{clientId}` and `PUT /register/{clientId}` require a valid `Authorization: Bearer <token>` header (a registrar `client_credentials` access token, e.g. from default client `dh-fdx-client-registrar-2`). Requests without a valid token are rejected with `401`. In the Postman collection, obtain this token first and set it as `dataholderDcrAccessToken` before running the registration requests.

### Requesting consent duration (PAR or ordinary OAuth URL)

Supply FDX consent metadata in the existing RAR shape, not as a standalone `durationType` query parameter:

```json
[{
  "type": "fdx_v1.0",
  "consentRequest": {
    "durationType": "TIME_BOUND",
    "durationPeriod": 30,
    "lookbackPeriod": 60,
    "resources": [{"resourceType": "ACCOUNT", "dataClusters": ["ACCOUNT_DETAILED"]}]
  }
}]
```

For `POST /oauth2/par`, put this array in the URL-encoded `authorization_details` form field, in the signed request object's `authorization_details` array claim, or both. For an ordinary `GET /oauth2/authorize`, URL-encode the same `authorization_details` JSON array alongside the existing `client_id`, `response_type=code`, registered `redirect_uri`, `scope`, `state`, `code_challenge` and `code_challenge_method=S256` parameters; alternatively include it in the existing signed `request` object. Keep the existing authorization URL parameters for request-object/PAR journeys, as in the collection.

The original OAuth authorization request is persisted and bound to the generated server consent state, recipient and logged-in customer. Consent submission and code-response persistence read that request, not a mutable UI duration-type field. Registration's `duration_type` recipient preference is **not** the actual grant's `durationType`.

| Requested type | Granted lifetime |
| --- | --- |
| `TIME_BOUND` | Positive `durationPeriod` in days caps the existing bounded sharing duration (maximum 365 days); a shorter consent selection remains shorter. The grant reports its actual day period and expiration. Amendment periods are measured from the original grant date. |
| `PERSISTENT` | No consent expiration or day period. Active until revoked; access/refresh tokens retain their normal, independent token TTLs. The resource mirror returns no bounded expiration either. |
| `ONE_TIME` | Reuses this mock's existing five-minute one-time authorization window and suppresses refresh-token issuance. **It does not enforce a single account-data API call or consumption-on-read policy.** No new consumption policy is introduced. |

If consent duration metadata/type is absent, the backward-compatible default is `TIME_BOUND` with the existing bounded sharing expiry. `durationPeriod` and `lookbackPeriod`, when present, must be positive integer day counts, not strings/fractions. This mock rejects `durationPeriod` for `ONE_TIME`/`PERSISTENT`. Enum spelling/case is exact. Invalid/unreadable RAR, duplicate fields, and conflicting consent-duration metadata across outer parameters, signed claims or multiple FDX entries are rejected rather than silently defaulted. Matching outer/signed consent metadata is allowed; an explicit FDX consent request controls one-time refresh behavior over legacy `sharing_duration` hints.

Existing databases must allow `customer_consent.end_date` to be nullable before persistent grants are used. The fresh schema does so. For H2 run `ALTER TABLE customer_consent ALTER COLUMN end_date DROP NOT NULL`; for MySQL run `ALTER TABLE customer_consent MODIFY end_date TIMESTAMP NULL`. Existing rows need no duration/expiry rewrite. Resource deployments using an existing schema also need a nullable `consent_accounts.duration_type` column; the local JPA-created schema includes it.

The opt-in loopback integration check `python3 src/test/scripts/verify_consent_duration.py` exercises real PS256 PAR/RAR, signed and ordinary URLs, login, PKCE, consent submission, grant retrieval, persistent refresh/revocation and resource denial after expiry/revocation. Run against disposable local auth/resource instances on ports 18080/19090 (or set `FDX_AUTH_BASE_URL` / `FDX_RESOURCE_BASE_URL`); configure both servers to trust/reference those local URLs. It uses the existing Python `requests`/`cryptography` environment and writes only sanitized assertion results to `target/duration-live-evidence.json`.

#### FDX Resource Server - https://github.com/Mastercard/Fdx-Mock-Resource-Server

## Migrating from FDX 6.4 to v6.5

If you are updating a recipient integration from the 6.4 mock, these are the changes to make:

1. **Mandatory header** — send a UUID `x-fapi-interaction-id` on every `/fdx/v6/**` request (DCR and consent APIs). Invalid/missing → `400 INVALID_INTERACTION_ID`; it is echoed back in the response.
2. **Dynamic Client Registration** — `POST/GET/PUT/DELETE /fdx/v6/register` now require a Bearer token from the registrar `client_credentials` grant (previously permit-all). The body is plain JSON; `grant_types`/`response_types` are validated and `redirect_uris` must be absolute without fragments.
3. **Consent duration** — request a sharing duration via the RAR `authorization_details` (PAR or the ordinary authorize URL): `TIME_BOUND`, `PERSISTENT` or `ONE_TIME`. Duration and lookback periods are validated.
4. **Consent lifecycle** — new/updated FDX consent endpoints: `GET /fdx/v6/consents/{id}`, `PUT /fdx/v6/consents/{id}/revocation` (JSON body `{reason, initiator}`, returns `204`), and `GET /fdx/v6/consents/{id}/revocation` for history.
   - `status` is always one of `ACTIVE`, `EXPIRED` or `REVOKED` (`ConsentGrantStatus`); the grant carries HATEOAS `links` (self, revocation history, and revoke while active).
   - Revocation history is a list of lifecycle events, each with its own `updatedTime`. `reason: OTHER` requires `otherReason`. Revoking an already revoked or expired consent returns `409`.
   - Errors use FDX numeric codes: `401` (400 Invalid Input, including a missing/invalid `x-fapi-interaction-id`), `603` (401 Authentication failed), `403` (403 Forbidden), `1107` (404 Data not found) and `409` (409 Conflict).
5. **Consent-bound token** — the access token (PS256, `typ=at+jwt`) now carries `fdxConsentId`, `account_id[]` and `sharing_expires_at`. A token is only minted while the consent is `ACTIVE`; a revoked/expired consent fails token issuance with `invalid_grant`.
6. **PAR / FAPI** — `POST /oauth2/par` accepts a PS256-signed request object (verified against the client JWKS) and returns a `request_uri`; `private_key_jwt` client authentication is supported.
7. **Stricter validation** — bearer tokens are verified for issuer and required claims; raw/opaque tokens are rejected.

See the `postman/` collection + environment for ready-to-run v6.5 flows (DCR → authorize → consent → token → introspection → revocation), covering both happy-path and negative scenarios.

## Prerequisites
1. An IDE that supports Java 17 or above (e.g., Eclipse, IntelliJ IDEA, Spring Tool Suite).
2. Java installed on your local system.
3. [Postman](https://www.postman.com/downloads/) installed on your local system.
4. Docker: [Install Docker](https://www.docker.com/products/docker-desktop/) (Required only for running in docker)

## Installation Instructions
1. Download the project from GitHub.
2. Import the project into your preferred IDE as an existing Maven project.
3. Run the application as a Java Application. **Add VM options while running application --add-opens=java.base/java.io=ALL-UNNAMED** 
4. Once the project is running, download the Postman collection and environment from the resource/postman folder. 
5. Import the downloaded Postman collection and environment into Postman. 
6. We need to update drJwtSecret in postman environment from project resource folders src/main/resources/dr/drpk.txt
7. We need to add pmlib_code(A crypto utility library for Postman) to global variable, refer this [url](https://joolfe.github.io/postman-util-lib/#installation) to get variable value.
8. You can now use the imported collection to send requests to the API endpoints and observe the responses.

## Usage

### Local on-screen OTP login demo

The `local` profile includes **`fdxotpuser`** alongside the existing
password-only `fdxuser`. Both use the fixed local demo password `password`;
no environment variable or password configuration is required:

```bash
mvn clean package
java -jar target/fdx-mock-auth-server-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

Open `/login` and sign in as `fdxotpuser` with password `password`.
The next screen displays a random six-digit OTP; enter it to finish signing in.
An OAuth login resumes its saved authorization request after verification.
A direct login goes to `/`. Password verification alone does not grant access
to protected pages, consent, or OAuth authorization.

- Codes expire after two minutes and can be used once.
- Five wrong submissions require a fresh password login.
- Resend is available after 30 seconds; it invalidates the previous code without
  resetting the remaining attempts. An expired code can be replaced.
- Back to login cancels the challenge. OTP actions require a session CSRF token.
- Non-local profiles do not create these local demo users or load the OTP demo components.

**This is a local two-step UI simulation, not real 2FA:** the code is deliberately
shown in the same browser, not delivered through an independent factor.
Do not use it as a production authentication mechanism. Codes are session-bound,
are not placed in URLs or logs, and challenge responses disable caching.
No Resource Server user/accounts are created: a full account-consent journey
for this new identity separately requires matching Resource Server fixtures.

OTP verification: run backend tests with `mvn clean test`, and frontend checks
with `npm --prefix src/main/frontend test` and
`npm --prefix src/main/frontend run build`.

**Note:** To run through consent journey and resource APIs skipping DCR, follow below steps with default client id: dh-fdx-client-registrar-2

[<img src="https://run.pstmn.io/button.svg" alt="Run In Postman" style="width: 128px; height: 32px;">](https://god.gw.postman.com/run-collection/36464997-129883a9-586a-47a5-88da-a1d79cc5012d?action=collection%2Ffork&source=rip_markdown&collection-url=entityId%3D36464997-129883a9-586a-47a5-88da-a1d79cc5012d%26entityType%3Dcollection%26workspaceId%3Dcbf69e43-cf25-4270-87c9-167dacb32122#?env%5BBank%20API%20Nexus%5D=W3sia2V5IjoiaG9zdCIsInZhbHVlIjoibG9jYWxob3N0OjgwODAiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6ImxvY2FsaG9zdDo4MDgwIiwic2Vzc2lvbkluZGV4IjowfSx7ImtleSI6ImRhdGFob2xkZXJEY3JBY2Nlc3NUb2tlbiIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiIiLCJzZXNzaW9uSW5kZXgiOjF9LHsia2V5IjoiY2xpZW50SWQiLCJ2YWx1ZSI6ImRoLWZkeC1jbGllbnQtcmVnaXN0cmFyLTIiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6ImRoLWZkeC1jbGllbnQtcmVnaXN0cmFyLTIiLCJzZXNzaW9uSW5kZXgiOjJ9LHsia2V5IjoiY2xpZW50U2VjcmV0IiwidmFsdWUiOiJzZWNyZXQiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6InNlY3JldCIsInNlc3Npb25JbmRleCI6M30seyJrZXkiOiJvYXV0aDJfcmVzcG9uc2VfdHlwZSIsInZhbHVlIjoiY29kZSIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoiY29kZSIsInNlc3Npb25JbmRleCI6NH0seyJrZXkiOiJyZWRpcmVjdFVybCIsInZhbHVlIjoiaHR0cHM6Ly9vYXV0aC5wc3Rtbi5pby92MS9icm93c2VyLWNhbGxiYWNrIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiJodHRwczovL29hdXRoLnBzdG1uLmlvL3YxL2Jyb3dzZXItY2FsbGJhY2siLCJzZXNzaW9uSW5kZXgiOjV9LHsia2V5IjoiZHJKd3RTZWNyZXQiLCJ2YWx1ZSI6IkNPUFkgRlJPTSBHSVRIVUIiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6IkNPUFkgRlJPTSBHSVRIVUIiLCJzZXNzaW9uSW5kZXgiOjZ9LHsia2V5IjoiZGF0YWhvbGRlcklzc3VlciIsInZhbHVlIjoiaHR0cHM6Ly9mZHgtbW9jay1hdXRob3JpemF0aW9uLXNlcnZlci5kZXYuZmluaS5jaXR5IiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiJodHRwczovL2ZkeC1tb2NrLWF1dGhvcml6YXRpb24tc2VydmVyLmRldi5maW5pLmNpdHkiLCJzZXNzaW9uSW5kZXgiOjd9LHsia2V5IjoiZGF0YWhvbGRlckFjY2Vzc1NoYXJpbmdEdXJhdGlvbiIsInZhbHVlIjoiMzE1MzYwMDAiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6IjMxNTM2MDAwIiwic2Vzc2lvbkluZGV4Ijo4fSx7ImtleSI6ImRhdGFob2xkZXJBY2Nlc3NEdXJhdGlvbiIsInZhbHVlIjoiMzAwIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiIzMDAiLCJzZXNzaW9uSW5kZXgiOjl9LHsia2V5Ijoib2F1dGgyX3Jlc3BvbnNlX21vZGUiLCJ2YWx1ZSI6InF1ZXJ5IiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiJxdWVyeSIsInNlc3Npb25JbmRleCI6MTB9LHsia2V5IjoicGtjZV9jb2RlX2NoYWxsZW5nZSIsInZhbHVlIjoiblpZWi1VT2ZRYzJOc1dWN05ra2xsMTlBTE02bXJjQzdlWFZXVU1QWXBRUSIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoiblpZWi1VT2ZRYzJOc1dWN05ra2xsMTlBTE02bXJjQzdlWFZXVU1QWXBRUSIsInNlc3Npb25JbmRleCI6MTF9LHsia2V5IjoiZGF0YWhvbGRlckF1dGhvcmlzYXRpb25SZXF1ZXN0Snd0IiwidmFsdWUiOiIiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiYW55Iiwic2Vzc2lvblZhbHVlIjoiIiwic2Vzc2lvbkluZGV4IjoxMn0seyJrZXkiOiJhZHJBdXRoU3RhdGUiLCJ2YWx1ZSI6InRlc3RzdGF0ZSIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoidGVzdHN0YXRlIiwic2Vzc2lvbkluZGV4IjoxM30seyJrZXkiOiJwa2NlX2NvZGVfdmVyaWZpZXIiLCJ2YWx1ZSI6ImZhNTg5MzZmZjljMTNhODIzNzVmNGM0Y2JkOWM3Y2IxNTJiMDgyYjExMTJiNTUyNDJjNDBiYWI5IiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiJmYTU4OTM2ZmY5YzEzYTgyMzc1ZjRjNGNiZDljN2NiMTUyYjA4MmIxMTEyYjU1MjQyYzQwYmFiOSIsInNlc3Npb25JbmRleCI6MTR9LHsia2V5IjoiZGF0YWhvbGRlclBBUkp3dCIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImFueSIsInNlc3Npb25WYWx1ZSI6IiIsInNlc3Npb25JbmRleCI6MTV9LHsia2V5IjoiZGF0YWhvbGRlclBBUkFzc2VydGlvbkp3dCIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImFueSIsInNlc3Npb25WYWx1ZSI6IiIsInNlc3Npb25JbmRleCI6MTZ9LHsia2V5IjoiZGhQQVJJbml0aWF0ZVJlc3BSZXF1ZXN0VXJpIiwidmFsdWUiOiJ1cm46aWV0ZjpwYXJhbXM6b2F1dGgyOjYxZmE0Yzk2LTNmNzYtNDIyZS04M2I0LTAwZTRiYWQ5ODU0OSIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJhbnkiLCJzZXNzaW9uVmFsdWUiOiJ1cm46aWV0ZjpwYXJhbXM6b2F1dGgyOjYxZmE0Yzk2LTNmNzYtNDIyZS04M2I0LTAwZTRiYWQ5ODU0OSIsInNlc3Npb25JbmRleCI6MTd9LHsia2V5IjoiZGhQQVJJbml0aWF0ZVJlc3BFeHBpcmVzSW4iLCJ2YWx1ZSI6OTAsImVuYWJsZWQiOnRydWUsInR5cGUiOiJhbnkiLCJzZXNzaW9uVmFsdWUiOiI5MCIsInNlc3Npb25JbmRleCI6MTh9LHsia2V5IjoiZGF0YWhvbGRlckF1dGhvcml6ZVVSbCIsInZhbHVlIjoibG9jYWxob3N0OjgwODAvb2F1dGgyL2F1dGhvcml6ZSIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoibG9jYWxob3N0OjgwODAvb2F1dGgyL2F1dGhvcml6ZSIsInNlc3Npb25JbmRleCI6MTl9LHsia2V5Ijoic2NvcGUiLCJ2YWx1ZSI6ImZkeDp0cmFuc2FjdGlvbnM6cmVhZCUyMGZkeDphY2NvdW50YmFzaWM6cmVhZCUyMG9wZW5pZCUyMGZkeDpjdXN0b21lcnBlcnNvbmFsOnJlYWQlMjBmZHg6YWNjb3VudGRldGFpbGVkOnJlYWQlMjBmZHg6aW52ZXN0bWVudHM6cmVhZCUyMGZkeDpwYXltZW50c3VwcG9ydDpyZWFkJTIwZmR4OmFjY291bnRwYXltZW50czpyZWFkJTIwZmR4OmJpbGxzOnJlYWQlMjBmZHg6aW1hZ2VzOnJlYWQlMjBmZHg6cmV3YXJkczpyZWFkJTIwZmR4OnRheDpyZWFkJTIwZmR4OnN0YXRlbWVudHM6cmVhZCUyMGZkeDpjdXN0b21lcmNvbnRhY3Q6cmVhZCIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoiZmR4OnRyYW5zYWN0aW9uczpyZWFkJTIwZmR4OmFjY291bnRiYXNpYzpyZWFkJTIwb3BlbmlkJTIwZmR4OmN1c3RvbWVycGVyc29uYWw6cmVhZCUyMGZkeDphY2NvdW50ZGV0YWlsZWQ6cmVhZCUyMGZkeDppbnZlc3RtZW50czpyZWFkJTIwZmQuLi4iLCJzZXNzaW9uSW5kZXgiOjIwfSx7ImtleSI6InJlZnJlc2hUb2tlbiIsInZhbHVlIjoiT2tpNEozNnBVaHJyUXZkTE95OF9JcVhTZEVMc3ptcDJWYlowYk5KcUFvTFNGWEluNjMzU2psdFZneFFvVFo4NGJXWG5vbTY2QWtSRmR0VnI4SE9xaTN5YVl4Q1otNkN3dGRwYW5pUk5lMDB5Z0NGX285MVdPVzBLeTZ1cG9aV0oiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6Ik9raTRKMzZwVWhyclF2ZExPeThfSXFYU2RFTHN6bXAyVmJaMGJOSnFBb0xTRlhJbjYzM1NqbHRWZ3hRb1RaODRiV1hub202NkFrUkZkdFZyOEhPcWkzeWFZeENaLTZDd3RkcGFuaVJOZTAweWdDRl9vOTFXT1cwS3k2dXBvWldKIiwic2Vzc2lvbkluZGV4IjoyMX0seyJrZXkiOiJhY2Nlc3NUb2tlbiIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiIiLCJzZXNzaW9uSW5kZXgiOjIyfSx7ImtleSI6ImRhdGFob2xkZXJBVEFzc2VydGlvbkp3dCIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImFueSIsInNlc3Npb25WYWx1ZSI6IiIsInNlc3Npb25JbmRleCI6MjN9LHsia2V5IjoiZGF0YWhvbGRlclJBVEFzc2VydGlvbkp3dCIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImFueSIsInNlc3Npb25WYWx1ZSI6IiIsInNlc3Npb25JbmRleCI6MjR9LHsia2V5IjoicmVnaXN0cmF0aW9uX2FjY2Vzc190b2tlbiIsInZhbHVlIjoiIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImFueSIsInNlc3Npb25WYWx1ZSI6IiIsInNlc3Npb25JbmRleCI6MjV9LHsia2V5IjoicmVzb3VyY2VfaG9zdCIsInZhbHVlIjoibG9jYWxob3N0OjkwOTAiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6ImxvY2FsaG9zdDo5MDkwIiwic2Vzc2lvbkluZGV4IjoyNn0seyJrZXkiOiJhdXRob3JpemVfdG9rZW4iLCJ2YWx1ZSI6IiIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoiIiwic2Vzc2lvbkluZGV4IjoyN30seyJrZXkiOiJkZXBvc2l0X2FjY18xIiwidmFsdWUiOiIxMDAwMSIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoiMTAwMDEiLCJzZXNzaW9uSW5kZXgiOjI4fSx7ImtleSI6ImxvYW5fYWNjXzEiLCJ2YWx1ZSI6IjIwMDAxIiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiIyMDAwMSIsInNlc3Npb25JbmRleCI6Mjl9LHsia2V5IjoiaW52ZXN0bWVudF9hY2NfMSIsInZhbHVlIjoiMzc0NjI3MiIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJkZWZhdWx0Iiwic2Vzc2lvblZhbHVlIjoiMzc0NjI3MiIsInNlc3Npb25JbmRleCI6MzB9LHsia2V5IjoibG9jX2FjY18xIiwidmFsdWUiOiI1MzI2ODg0IiwiZW5hYmxlZCI6dHJ1ZSwidHlwZSI6ImRlZmF1bHQiLCJzZXNzaW9uVmFsdWUiOiI1MzI2ODg0Iiwic2Vzc2lvbkluZGV4IjozMX0seyJrZXkiOiJ1c2VyXzEiLCJ2YWx1ZSI6ImZkeHVzZXIiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6ImZkeHVzZXIiLCJzZXNzaW9uSW5kZXgiOjMyfSx7ImtleSI6ImNvbnNlbnRfYXV0aF90b2tlbiIsInZhbHVlIjoidGVzdF9hdXRoX2NvZGUiLCJlbmFibGVkIjp0cnVlLCJ0eXBlIjoiZGVmYXVsdCIsInNlc3Npb25WYWx1ZSI6InRlc3RfYXV0aF9jb2RlIiwic2Vzc2lvbkluZGV4IjozM30seyJrZXkiOiJjb25zZW50SWQiLCJ2YWx1ZSI6IiIsImVuYWJsZWQiOnRydWUsInR5cGUiOiJhbnkiLCJzZXNzaW9uVmFsdWUiOiIiLCJzZXNzaW9uSW5kZXgiOjM0fV0=)

1. Run the request from Postman: `Authorize (via PAR+RAR)`.
2. Copy the login URL from the `PAR Authorize` request curl section.
3. Paste the login URL in your browser to start the consent journey.
4. Log in with a valid [user](https://developer.mastercard.com/fdx-dev-hub/documentation/implementation-checklist/#test-user-profiles) (fdxuser, fdxuser1, fdxuser2). After a successful login, you can select the accounts for which you want to give consent.
5. Once the account is selected, hit the submit button.
6. Upon successful consent, you'll receive a success message. Copy the authorization code (the "code" field) from the URL in the browser into the `authorizationCode` environment variable. Codes are single-use; keep the matching `pkce_code_verifier` and exchange a fresh code rather than reusing an exported fixture.

For the v6.5 collection, set `dataholderDcrAccessToken` to a fresh registrar token before registration. Token responses populate `accessToken`, `authorize_token`, and `consentId`. Run resource requests before revocation or client deletion. Internal consent creation populates `internalConsentId` for subsequent update/read requests. User and upload examples create disposable IDs instead of overwriting seeded login users. Public FDX requests assert response status, payload shape, and the echoed interaction ID.
7. Paste the authorization code into the body of the Get Access Token request, under the "code" key.
8. Hit the `Get Access Token` request endpoint. You will get the authorization token.
9. Now you can access the resource API using this authorization token.

## Instructions for Building a Docker Image
1. Uncomment the following properties from [application.properties](https://github.com/Mastercard/Fdx-Mock-Auth-Server/blob/main/src/main/resources/application.properties) so that the authorization server can interact with the [resource server](https://github.com/Mastercard/Fdx-Mock-Resource-Server) running on the docker container.
   1. mock.res.server.baseurl=http://fdx.mock.resource.server:9090
   2. mock.res.server.userurl=http://fdx.mock.resource.server:9090/user
2. Navigate into the project's root directory which contains the [Dockerfile](https://github.com/Mastercard/Fdx-Mock-Auth-Server/blob/main/Dockerfile) & build the Docker image using the Docker build command.
   1. "docker build -t fdx-mock-auth-server ."
3. Verify that the Docker image was successfully created. You should see <image-name> listed in the output.
4. Since both servers will be running on Docker containers, their hosts will be localhost.
   Each Docker container runs in its own isolated network namespace. The localhost within docker1 refers to docker1 itself, not to docker2. They will not be able to interact with each other.
5. To establish communication between Docker containers (docker1 and docker2) using Docker's port mapping (publishing ports).
   Create a user-defined bridge network, make sure both containers are connected to the same network and that they can resolve each other's container names.
6. Commands to create a custom network and run the containers are :
   1. `docker network create my-network`
   2. `docker run -d --network=my-network -p 8080:8080 --name fdx.mock.auth.server fdx-mock-auth-server`
   3. `docker run -d --network=my-network -p 9090:9090 --name fdx.mock.resource.server fdx-mock-resource-server`

## License
Copyright (c) 2024-2026 Mastercard

Licensed under the [Apache License, Version 2.0](LICENSE.md). You may not use this project except in compliance with the License. Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.

This project includes modified source files from Spring Authorization Server (a Spring Security project, Apache License 2.0); see [NOTICE.md](NOTICE.md) for attribution details.

## Contact Information
For any queries, please post a comment on GitHub. We will look into it and get back to you.
