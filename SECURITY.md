# Security Policy

## Project status

This repository is a **reference / sandbox mock** intended for development,
integration testing and demonstration of FDX-aligned authorization flows. It is
**not a production service** and intentionally makes insecure simplifications
(for example, signing-key material committed to the repository, disabled CSRF and
an in-memory database). Please do not deploy it as-is or use it to process real
customer data. See the **Disclaimer / Scope** section of the [README](README.md)
for details.

## Reporting a vulnerability

If you believe you have found a security vulnerability in this project, please
report it privately so it can be addressed before public disclosure:

- **Preferred:** use GitHub's **private vulnerability reporting** on this
  repository (the **Security** tab → **Report a vulnerability**).
- Alternatively, contact the Mastercard Open Banking team through the
  [Mastercard Developer Hub](https://developer.mastercard.com/fdx-dev-hub/documentation).

Please include:

- A description of the issue and its potential impact.
- Steps to reproduce (proof-of-concept, affected endpoints, sample requests).
- Any relevant logs, versions or configuration.

Please **do not** open a public GitHub issue for security-sensitive reports.

## Response

We will acknowledge valid reports, investigate, and provide a remediation or
mitigation plan. Because this is a mock project, some known simplifications are
by design and are documented in the README's Disclaimer / Scope section; reports
about those documented, intentional behaviours may be closed as "by design".
