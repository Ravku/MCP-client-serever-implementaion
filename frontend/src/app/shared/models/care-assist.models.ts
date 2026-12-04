export interface PatientProfile {
  id: string;
  display_name: string;
  birth_date: string;
  blood_type: string | null;
  allergies: string[];
  conditions: string[];
  history: string;
}

export interface LabReport {
  id: string;
  test_name: string;
  result_value: string;
  unit: string | null;
  reference_range: string | null;
  status: 'NORMAL' | 'LOW' | 'HIGH' | 'REVIEW';
  collected_at: string;
  source_label: string;
}

export interface AssistantSource {
  id: string;
  title: string;
}

export interface AssistantResponse {
  answer: string;
  sources: AssistantSource[];
  generatedBy: 'llm' | 'safe-fallback';
}

export interface AppointmentHold {
  holdId?: string;
  summary: string;
  expiresAt: string | null;
  requiresConfirmation?: boolean;
}

export interface AppointmentConfirmation {
  appointmentId: string;
  status: 'BOOKED';
  startsAt: string;
}
