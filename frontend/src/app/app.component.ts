import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AppointmentHold, AssistantSource, LabReport, PatientProfile } from './shared/models/care-assist.models';
import { AuthService } from './core/auth/auth.service';
import { CareAssistApiService } from './core/api/care-assist-api.service';

@Component({
  selector: 'care-root',
  standalone: true,
  imports: [FormsModule, CommonModule],
  templateUrl: './app.component.html',
})
export class AppComponent implements OnInit {
  private readonly api = inject(CareAssistApiService);
  readonly auth = inject(AuthService);

  patientId = '11111111-1111-4111-8111-111111111111';
  patient: PatientProfile | null = null;
  labs: LabReport[] = [];
  question = '';
  answer = '';
  sources: AssistantSource[] = [];
  hold: AppointmentHold | null = null;
  busy = false;
  specialty = 'Primary care';
  clinician = 'Dr. Rivera';
  startsAt = '';

  get initials(): string {
    return (this.patient?.display_name || '')
      .split(' ')
      .map((part) => part[0])
      .join('');
  }

  ngOnInit(): void {
    void this.auth.initialize()
      .then(() => this.loadPatientAndLabs())
      .catch(() => this.loadPatientAndLabs());
  }

  loadPatientAndLabs(): void {
    this.loadPatient();
    this.loadLabs();
  }

  loadPatient(): void {
    this.api.getPatient(this.patientId).subscribe({
      next: (patient) => this.patient = patient,
      error: () => this.patient = null,
    });
  }

  loadLabs(): void {
    this.api.getLabs(this.patientId).subscribe({
      next: (labs) => this.labs = labs,
      error: () => this.labs = [],
    });
  }

  ask(): void {
    this.busy = true;
    this.answer = '';
    this.api.ask(this.patientId, this.question).subscribe({
      next: (response) => {
        this.answer = response.answer;
        this.sources = response.sources || [];
        this.busy = false;
      },
      error: (error) => {
        this.answer = error.error?.detail || 'Unable to retrieve this context. Sign in and check your access.';
        this.busy = false;
      },
    });
  }

  createHold(): void {
    if (!this.startsAt) {
      return;
    }

    this.busy = true;
    this.api.createAppointmentHold(
      this.patientId,
      this.clinician,
      this.specialty,
      new Date(this.startsAt).toISOString(),
    ).subscribe({
      next: (hold) => {
        this.hold = hold;
        this.busy = false;
      },
      error: () => this.busy = false,
    });
  }

  confirmHold(): void {
    if (!this.hold?.holdId) {
      return;
    }

    this.busy = true;
    this.api.confirmAppointmentHold(this.hold.holdId).subscribe({
      next: (confirmation) => {
        this.hold = { summary: `Confirmed · ${confirmation.startsAt}`, expiresAt: null };
        this.busy = false;
      },
      error: (error) => {
        this.hold = {
          summary: error.error?.detail || 'Confirmation failed. Create a new preview.',
          expiresAt: null,
        };
        this.busy = false;
      },
    });
  }
}
