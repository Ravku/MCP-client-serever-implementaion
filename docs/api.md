# REST API contract

All API routes require a bearer access token from the `careassist` realm. JSON uses UUIDs and ISO-8601 timestamps. Errors follow Spring Problem Details; validation failures return 400, unauthenticated 401, unauthorized patient scope 403, missing resources 404, expired holds 409.

`GET /api/patients/{id}` returns `{id, display_name, birth_date, blood_type, allergies, conditions, history}`. `GET /api/patients/{id}/labs` returns an array of `{id,test_name,result_value,unit,reference_range,status,collected_at,source_label}`. The gateway forwards the authenticated user's bearer token to the fixed patient or lab MCP server, where ownership or a `patient_access` assignment is checked.

`POST /api/assistant/ask` body: `{ "patientId":"uuid", "question":"Summarize my recent labs", "mode":"AUTO|HISTORY|LABS|GUIDELINES" }`. The response is `{answer, sources:[{id,title}], generatedBy:"llm|safe-fallback"}`. Input is bounded and retrieved context is authorization-filtered before prompt construction.

`POST /api/appointments/holds` body: `{patientId, clinician, specialty, startsAt}`. Returns a preview `{holdId, summary, expiresAt, requiresConfirmation:true}`. `POST /api/appointments/holds/{holdId}/confirm` has no body; the authenticated owner must call it before expiry. Returns `{appointmentId,status:"BOOKED",startsAt}`. Confirmation is a separate user action and audited.

`GET /api/audit` requires clinician role and returns recent events with actor, action, resource, outcome and time. Never log prompt contents or clinical details in audit metadata.

## MCP tools

Each service advertises only its role's tools via Spring AI MCP SSE (`/sse`, message endpoint `/mcp/message`): patient `get_patient_summary`, lab `list_lab_reports`, appointment `create_appointment_hold` / `confirm_appointment`, and document `search_clinical_documents`. The REST gateway is an MCP client: it chooses fixed tools per operation and forwards the user's bearer token to the configured MCP service. Spring Security validates the token and tools enforce patient scope. The gateway is the supported user-facing entry point; Angular continues to call REST.
