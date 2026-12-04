# MVP boundaries

- Only synthetic sample data is included. This is not a certified clinical system and has no clinical validation.
- The MCP services are independent runtime instances of one role-configurable Spring image and share the demo database. For production, split ownership, credentials, schemas and deployment pipelines per service.
- The gateway routes patient, lab, document-search and appointment operations through the role-specific MCP services, forwarding the caller's JWT. The demo deployment still shares one database and database credential across services; split ownership, schemas, and least-privilege credentials before production.
- Guideline retrieval uses PostgreSQL full-text ranking by default; the pgvector column and extension are ready for embedding ingestion. No embeddings are seeded because external model configuration is optional.
- LLM generation is optional. When no API key/model is configured, the assistant gives a safe, deterministic context summary. No autonomous diagnosis or treatment recommendation is implemented.
- Demo role mapping is based on Keycloak usernames and seeded patient assignment rows. Replace it with organization-specific claims and consent checks.
- Only focused backend booking-policy unit tests are included; integration and browser tests are not included. Run the documented Compose build on a machine with Docker/network access before using the demo.
