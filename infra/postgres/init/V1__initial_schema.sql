CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE TABLE patients (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(), external_subject text UNIQUE NOT NULL,
 display_name text NOT NULL, birth_date date NOT NULL, blood_type text,
 allergies text[] NOT NULL DEFAULT '{}', conditions text[] NOT NULL DEFAULT '{}',
 history text NOT NULL, created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE patient_access (
 patient_id uuid NOT NULL REFERENCES patients(id), external_subject text NOT NULL,
 access_reason text NOT NULL DEFAULT 'synthetic demo care assignment',
 PRIMARY KEY(patient_id,external_subject)
);
CREATE TABLE lab_reports (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(), patient_id uuid NOT NULL REFERENCES patients(id),
 test_name text NOT NULL, result_value text NOT NULL, unit text, reference_range text,
 status text NOT NULL CHECK (status IN ('NORMAL','LOW','HIGH','REVIEW')),
 collected_at timestamptz NOT NULL, source_label text NOT NULL DEFAULT 'Synthetic demo record'
);
CREATE INDEX lab_patient_date_idx ON lab_reports(patient_id, collected_at DESC);
CREATE TABLE appointments (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(), patient_id uuid NOT NULL REFERENCES patients(id),
 clinician text NOT NULL, specialty text NOT NULL, starts_at timestamptz NOT NULL,
 status text NOT NULL CHECK (status IN ('BOOKED','CANCELLED')),
 created_by text NOT NULL, created_at timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX appointment_slot_unique ON appointments(clinician,starts_at) WHERE status='BOOKED';
CREATE TABLE booking_holds (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(), patient_id uuid NOT NULL REFERENCES patients(id),
 clinician text NOT NULL, specialty text NOT NULL, starts_at timestamptz NOT NULL,
 created_by text NOT NULL, expires_at timestamptz NOT NULL, confirmed_at timestamptz
);
CREATE TABLE clinical_documents (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(), title text NOT NULL, category text NOT NULL,
 body text NOT NULL, source_label text NOT NULL DEFAULT 'Synthetic demo policy',
 embedding vector(1536), updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE audit_events (
 id bigserial PRIMARY KEY, actor text NOT NULL, action text NOT NULL,
 resource_type text NOT NULL, resource_id text, outcome text NOT NULL,
 occurred_at timestamptz NOT NULL DEFAULT now(), details jsonb NOT NULL DEFAULT '{}'
);
CREATE INDEX audit_time_idx ON audit_events(occurred_at DESC);
INSERT INTO patients(id,external_subject,display_name,birth_date,blood_type,allergies,conditions,history) VALUES
 ('11111111-1111-4111-8111-111111111111','demo-patient','Alex Morgan','1985-04-12','O+','{"Penicillin (synthetic demo)"}','{"Seasonal allergies (synthetic demo)"}','Synthetic demo history: routine wellness visits. No real patient data.'),
 ('22222222-2222-4222-8222-222222222222','demo-patient-2','Jordan Lee','1978-09-28','A-','{}','{"Hypertension (synthetic demo)"}','Synthetic demo history: follow-up monitoring noted. No real patient data.');
INSERT INTO patient_access(patient_id,external_subject) VALUES
 ('11111111-1111-4111-8111-111111111111','clinician'),
 ('22222222-2222-4222-8222-222222222222','clinician');
INSERT INTO lab_reports(patient_id,test_name,result_value,unit,reference_range,status,collected_at) VALUES
 ('11111111-1111-4111-8111-111111111111','Hemoglobin','13.8','g/dL','12.0–16.0','NORMAL',now()-interval '14 days'),
 ('11111111-1111-4111-8111-111111111111','Vitamin D','24','ng/mL','30–100','LOW',now()-interval '14 days'),
 ('22222222-2222-4222-8222-222222222222','Blood pressure','128/82','mmHg','<130/80','REVIEW',now()-interval '3 days');
INSERT INTO clinical_documents(title,category,body) VALUES
 ('Demo clinic appointment policy','operations','Synthetic demo policy: appointment requests must be reviewed by the patient and explicitly confirmed. Availability shown in this demo is illustrative.'),
 ('Demo lab report interpretation policy','clinical-governance','Synthetic demo policy: lab reference ranges vary by laboratory and patient context. Results are informational and must be reviewed by a qualified clinician. The assistant must not diagnose or recommend treatment.'),
 ('Demo privacy and access policy','privacy','Synthetic demo policy: access patient records only for authorized care purposes. Record access and consequential actions in the audit trail.');
