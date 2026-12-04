# CareAssist architecture and data-flow diagrams

CareAssist is a local synthetic-data MVP. The Angular application calls the gateway REST API; the gateway uses authenticated MCP SSE clients for patient, lab, document, and appointment operations. All five Spring processes use the same build artifact and shared demo database; the four MCP processes register role-specific tools.

## Runtime architecture

```mermaid
flowchart LR
  clinician[Clinician or demo patient<br/>Browser]
  kc[Keycloak<br/>OIDC issuer]
  ui[Angular 19 UI<br/>OIDC login · REST client]
  api[Spring Boot 3 gateway<br/>REST · patient authorization<br/>audit · context assembly]
  ai[Spring AI ChatClient<br/>optional OpenAI-compatible model]
  pg[(PostgreSQL 16 + pgvector<br/>synthetic patient, lab, booking,<br/>policy and audit tables)]

  subgraph services[Independent MCP service processes · same Spring image]
    patient[Patient role<br/>get_patient_summary]
    lab[Lab role<br/>list_lab_reports]
    appointment[Appointment role<br/>create hold · confirm]
    document[Document role<br/>search_clinical_documents]
  end

  clinician --> ui
  ui <-->|OIDC authorization code / PKCE| kc
  ui -->|Bearer JWT · REST| api
  api -->|issuer and signing-key validation| kc
  api -->|MCP SSE · forwarded caller JWT| patient
  api -->|MCP SSE · forwarded caller JWT| lab
  api -->|MCP SSE · forwarded caller JWT| appointment
  api -->|MCP SSE · forwarded caller JWT| document
  api <-->|assistant audit · audit feed| pg
  api -->|context-only prompt| ai
  ai -->|summary| api
  patient -->|authorized tool data| pg
  lab -->|authorized tool data| pg
  appointment -->|holds · bookings · audit| pg
  document -->|policy full-text search| pg

  classDef external fill:#fff8e8,stroke:#d6bd79,color:#453b20;
  classDef app fill:#eaf5f2,stroke:#61a895,color:#173e36;
  class clinician,kc,ai external;
  class ui,api,patient,lab,appointment,document app;
```

### Deployment notes

- Compose starts the REST gateway on port `8080`, the four role-configured MCP processes on `8091`–`8094`, Keycloak on `8081`, and PostgreSQL on `5432`.
- The MCP services use Spring AI's SSE transport. Each MCP endpoint is protected by the same JWT issuer validation and checks patient ownership or an explicit `patient_access` assignment before returning patient data.
- The gateway forwards the authenticated caller's bearer JWT to the fixed, configured MCP SSE endpoints. Patient, lab, document-search, and appointment operations run through the role-specific MCP tools; the MCP services validate the same issuer and enforce patient scope. Gateway database access is limited to assistant audit-event writes and the role-restricted audit feed.
- Reactor context propagation carries the authenticated security context into asynchronous MCP tool execution; MCP authorization fails closed if a JWT principal is unavailable.
- `pgvector` is enabled and the clinical document table has an embedding column, but the current retrieval implementation ranks document text with PostgreSQL full-text search. There is no embedding ingestion or vector query yet.
- The separate processes are role-configured instances of one Spring Boot artifact and share one demo database. They are independently addressable, but do not yet have independent schemas, database credentials, or data ownership.

## DFD Level 0 — system context

```mermaid
flowchart LR
  U[External entity: clinician or demo patient]
  ID[External entity: Keycloak OIDC]
  MODEL[External entity: optional OpenAI-compatible model]
  MCP[Role-specific MCP services]
  CARE((0 · CareAssist Healthcare AI Assistant))
  DB[(D1 · PostgreSQL / pgvector)]

  U -->|login, patient question, lab request, booking choices| CARE
  CARE -->|authorized patient context, summaries, booking status| U
  CARE <-->|authorization code, JWT signing keys and issuer metadata| ID
  CARE -->|authorized context prompt; synthetic demo only| MODEL
  MODEL -->|generated summary| CARE
  CARE -->|MCP SSE requests and forwarded caller JWT| MCP
  MCP <-->|patient, lab, policy, appointment data| DB
  CARE <-->|audit events| DB
```

The gateway contains the MCP client and routes each REST operation to the matching MCP service. The context-level line groups the logical system boundary; the Level 1 DFD below shows the request separation.

## DFD Level 1 — REST assistant and report retrieval

```mermaid
flowchart LR
  USER[External entity<br/>signed-in user]
  IDP[External entity<br/>Keycloak]
  P1((1.0<br/>Authenticate and authorize))
  P2((2.0<br/>Patient MCP tool))
  P3((3.0<br/>Lab MCP tool))
  P4((4.0<br/>Document MCP tool))
  P5((5.0<br/>Assemble context and answer))
  P6((6.0<br/>Write audit event))
  PATIENTMCP[Patient MCP<br/>JWT + patient-scope check]
  LABMCP[Lab MCP<br/>JWT + patient-scope check]
  DOCMCP[Document MCP<br/>JWT validation]
  DATA[(D1<br/>shared PostgreSQL)]
  AUDIT[(D2<br/>audit_events)]
  LLM[External entity<br/>optional LLM]

  USER -->|REST request + bearer JWT| P1
  P1 <-->|issuer and signature validation| IDP
  P1 -->|patient UUID + forwarded bearer JWT| PATIENTMCP
  P1 -->|patient UUID + forwarded bearer JWT| LABMCP
  P1 -->|bounded terms + forwarded bearer JWT| DOCMCP
  PATIENTMCP -->|authorized profile/history query| DATA
  LABMCP -->|authorized lab query| DATA
  DOCMCP -->|full-text policy search| DATA
  PATIENTMCP --> P2
  LABMCP --> P3
  DOCMCP --> P4
  P2 -->|synthetic history| P5
  P3 -->|synthetic results| P5
  P4 -->|matched policy excerpts and source IDs| P5
  P5 -->|context only; no unrestricted tools| LLM
  LLM -->|optional generated answer| P5
  P5 -->|answer, sources, fallback/LLM marker| USER
  PATIENTMCP -->|record-read outcome| AUDIT
  LABMCP -->|lab-read outcome| AUDIT
  P5 -->|assistant-request outcome| P6
  P6 -->|actor, action, resource ID, outcome| AUDIT
```

If no model is configured or the model call fails, process `5.0` returns a deterministic, labeled summary from the authorized context. Prompts and report text are not stored in the audit table.

## DFD Level 1 — appointment booking

```mermaid
sequenceDiagram
  actor User as Signed-in user
  participant UI as Angular UI
  participant API as REST gateway
  participant MCP as Appointment MCP
  participant DB as PostgreSQL
  User->>UI: Select patient, clinician, specialty, time
  UI->>API: POST /api/appointments/holds + JWT
  API->>MCP: create_appointment_hold + forwarded bearer JWT
  MCP->>DB: Verify access, check slot, insert expiring hold and audit
  DB-->>MCP: Hold stored
  MCP-->>API: Preview, hold ID, expiry, confirmation required
  API-->>UI: Preview, hold ID, expiry, confirmation required
  UI-->>User: Show booking details for review
  User->>UI: Explicitly press Confirm appointment
  UI->>API: POST /api/appointments/holds/{id}/confirm + JWT
  API->>MCP: confirm_appointment + CONFIRM + forwarded bearer JWT
  MCP->>DB: Recheck access/creator, lock hold, book and audit
  DB-->>API: Commit
  API-->>UI: Booking status and appointment ID
  UI-->>User: Show confirmation
```

The REST gateway invokes the MCP appointment service's `create_appointment_hold` and `confirm_appointment` tools. A hold alone never creates a booked appointment.

## DFD Level 1 — MCP tool access

```mermaid
flowchart LR
  GW[REST gateway MCP client]
  PT((M1<br/>Patient MCP<br/>JWT + patient-scope check))
  LT((M2<br/>Lab MCP<br/>JWT + patient-scope check))
  AT((M3<br/>Appointment MCP<br/>JWT + patient-scope check))
  DT((M4<br/>Document MCP<br/>JWT validation))
  DB[(D1<br/>Shared PostgreSQL)]

  GW -->|MCP SSE request + forwarded user JWT| PT
  GW -->|MCP SSE request + forwarded user JWT| LT
  GW -->|MCP SSE request + forwarded user JWT| AT
  GW -->|MCP SSE request + forwarded user JWT| DT
  PT -->|verify owner / assignment; read| DB
  LT -->|verify owner / assignment; read| DB
  AT -->|verify owner / assignment; hold or confirm| DB
  DT -->|bounded policy search| DB
  PT -->|tool result| GW
  LT -->|tool result| GW
  AT -->|preview or booked result| GW
  DT -->|policy matches and source IDs| GW
```

Each deployment registers only its role's tool set. The gateway explicitly selects a fixed tool for each REST operation; the model does not autonomously invoke MCP tools. MCP tools apply the same patient access table and write access/booking audit events. The gateway forwards the end-user JWT per MCP request and does not accept caller-selected MCP URLs or tool names.

## Data stores

| Store | Contents | Key controls |
|---|---|---|
| `patients` | Synthetic profile and history; `external_subject` ownership link | Patient UUID plus token username check |
| `patient_access` | Explicit synthetic clinician-to-patient assignments | Composite primary key; role alone does not grant every record |
| `lab_reports` | Synthetic measurements, ranges, status and collection time | Patient-scoped query and date index |
| `clinical_documents` | Synthetic clinic policy text and optional `vector(1536)` column | Parameterized full-text query; no embedded vectors yet |
| `booking_holds` | Short-lived preview state and creator | Owner check, expiry check, row lock on confirmation |
| `appointments` | Confirmed/cancelled slots | Unique booked clinician/time index |
| `audit_events` | Actor, action, resource ID, outcome and timestamp | Avoids saving prompt or report body |
