# CareAssist — Healthcare AI Assistant (synthetic demo)

An enterprise-style local MVP for patient-context Q&A, lab summaries, clinical-document retrieval and appointment booking. **All seeded records are synthetic. This is a software demo, not a medical device or source of clinical advice.**

## Architecture

```mermaid
flowchart LR
  UI[Angular 19] -->|OIDC + REST| API[Spring Boot AI Gateway]
  API -->|MCP SSE · caller JWT| P[Patient MCP]
  API -->|MCP SSE · caller JWT| L[Lab MCP]
  API -->|MCP SSE · caller JWT| A[Appointment MCP]
  API -->|MCP SSE · caller JWT| D[Document MCP]
  P --> PG[(PostgreSQL + pgvector)]
  L --> PG
  A --> PG
  D --> PG
  API -->|audit feed| PG
  API -. optional .-> LLM[OpenAI-compatible LLM / Ollama]
  UI -->|OIDC| KC[Keycloak]
  API -->|JWT validation| KC
```

The four MCP services are independently addressable processes and containers, each with role-specific tools. The gateway keeps the REST API used by Angular and routes patient, lab, document, and appointment operations to those MCP services. It forwards the authenticated caller's Keycloak bearer token, so each MCP server applies the same patient-level authorization. The gateway retains direct database access only for the audit feed and assistant-request audit event. MCP endpoints are fixed by server configuration; callers cannot select arbitrary endpoints. Booking requires a separate explicit confirmation call.

## Start locally

Requirements: Docker Desktop with Compose. Optional for local source development: Java 21, Maven 3.9+, Node 20.11.1+, npm.

1. Copy `.env.example` to `.env`; set strong local secrets and optionally `OPENAI_API_KEY`.
2. Run `docker compose up --build`.
3. Open `http://localhost:4200`. Keycloak is at `http://localhost:8081` (realm `careassist`, demo users `clinician` / `demo123`, `demo-patient` / `demo123`, and `demo-patient-2` / `demo123`).
4. API health: `http://localhost:8080/actuator/health`; OpenAPI: `http://localhost:8080/swagger-ui/index.html`.

LLM is optional. Without an API key, the gateway returns a clearly labeled deterministic context summary and still supports data and RAG retrieval. For Ollama, set `OPENAI_API_KEY=ollama` in `.env`, `AI_BASE_URL=http://host.docker.internal:11434`, and `AI_MODEL=llama3.1` (pull the model separately). No model is given unrestricted tools: the gateway gathers authorized context and formats the response. Angular 19 supports Node.js 20.11.1 or later in the 20.x line.

## API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/patients/{id}` | Authorized patient profile and history |
| GET | `/api/patients/{id}/labs` | Authorized lab results |
| POST | `/api/assistant/ask` | Patient-context Q&A / report summary / guideline search |
| POST | `/api/appointments/holds` | Create a short-lived booking preview |
| POST | `/api/appointments/holds/{id}/confirm` | Explicitly confirm and book the preview |
| GET | `/api/audit` | Role-restricted audit event feed (admin/clinician) |

MCP SSE endpoints are `http://localhost:8091/sse` (patient), `http://localhost:8092/sse` (lab), `http://localhost:8093/sse` (appointment), and `http://localhost:8094/sse` (documents); each requires a Keycloak bearer token. The REST gateway acts as their MCP client and forwards the authenticated caller's token. Schema and synthetic seed data are in `infra/postgres/init/V1__initial_schema.sql`.

See the [architecture and DFDs](docs/architecture.md), [API contracts](docs/api.md), [security notes](docs/security.md), and [implementation gaps](docs/gaps.md). Run backend unit tests with `cd backend && mvn test` (PowerShell: `Set-Location backend; mvn test`).

## Source layout

- `backend/` — Spring Boot 3 / Java 21 gateway and MCP service runtime; code is organized into `controller/`, `dto/`, `service/`, `config/`, `mcp/tools/`, `mcp/security/`, and `appointment/` packages
- `frontend/` — Angular 19 standalone application; app UI is under `src/app/`, with shared API/auth services in `core/` and API types in `shared/models/`
- `infra/` — PostgreSQL initialization and Keycloak realm
- `docker-compose.yml` — local topology

## Demo safety

Use synthetic data only. OAuth demo credentials are deliberately weak and must never be deployed. Replace the development issuer, secrets, CORS origins, persistence strategy, audit retention and model configuration before any non-demo use. AI output is informational, cites retrieved source identifiers, and must not diagnose or recommend treatment. Appointment creation requires a separate confirmation request and is recorded in the audit log.
