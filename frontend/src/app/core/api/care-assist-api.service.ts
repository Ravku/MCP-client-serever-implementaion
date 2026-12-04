import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AppointmentConfirmation,
  AppointmentHold,
  AssistantResponse,
  LabReport,
  PatientProfile,
} from '../../shared/models/care-assist.models';

@Injectable({ providedIn: 'root' })
export class CareAssistApiService {
  private readonly http = inject(HttpClient);

  getPatient(patientId: string): Observable<PatientProfile> {
    return this.http.get<PatientProfile>(`/api/patients/${patientId}`);
  }

  getLabs(patientId: string): Observable<LabReport[]> {
    return this.http.get<LabReport[]>(`/api/patients/${patientId}/labs`);
  }

  ask(patientId: string, question: string): Observable<AssistantResponse> {
    return this.http.post<AssistantResponse>('/api/assistant/ask', {
      patientId,
      question,
      mode: 'AUTO',
    });
  }

  createAppointmentHold(
    patientId: string,
    clinician: string,
    specialty: string,
    startsAt: string,
  ): Observable<AppointmentHold> {
    return this.http.post<AppointmentHold>('/api/appointments/holds', {
      patientId,
      clinician,
      specialty,
      startsAt,
    });
  }

  confirmAppointmentHold(holdId: string): Observable<AppointmentConfirmation> {
    return this.http.post<AppointmentConfirmation>(`/api/appointments/holds/${holdId}/confirm`, {});
  }
}
