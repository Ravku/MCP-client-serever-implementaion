# Security and privacy

- JWT issuer validation is enabled; UI route authentication uses OIDC. API patient access compares the token's `preferred_username` to the patient's `external_subject` or an explicit row in `patient_access`; the clinician role alone does not grant access to every record. Unknown users fail closed.
- MCP URLs are fixed in server configuration. Tool arguments are validated, bounded, and cannot choose an arbitrary patient without the same authorization check.
- Audit captures record reads, assistant requests and appointment holds/confirmation without storing prompts or report text. Database constraints and prepared statements protect storage.
- Booking is two phase: hold creation has no side effect on the appointment table; a separate authenticated confirmation checks owner and expiry, then commits booking and audit together.
- Demo users and passwords, dev-mode Keycloak, HTTP ports and fallback secrets are not suitable for production. Use managed identity, TLS, secret storage, least-privilege DB users, private service networking, durable audit retention, rate limits, data retention controls and security review.
- AI output is not medical advice. Do not send real protected health information to a model unless the deployment and provider have been approved for that data and applicable obligations.
