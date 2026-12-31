import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

export type Sex = 'FEMALE' | 'MALE';
export type SymptomSeverity = 'MILD' | 'MODERATE' | 'SEVERE';

export interface Patient {
  id: string;
  code: string;
  ageInMonths: number;
  sex: Sex;
  pregnant: boolean | null;
}

export interface CreatePatientRequest {
  ageYears: number;
  ageMonths: number;
  sex: Sex;
  pregnant: boolean | null;
}

export interface SymptomItem {
  code: string;
  label: string;
}

export interface SymptomCategory {
  category: string;
  label: string;
  symptoms: SymptomItem[];
}

export interface ConsultationRequest {
  patientId: string;
  reason: string;
  onsetDays?: number;
  vitals?: Record<string, number>;
  symptoms: {
    code: string;
    severity: SymptomSeverity;
    freeText?: string;
  }[];
}

export interface DangerAlert {
  ruleId: string;
  ruleVersion?: string;
  message: string;
}

export interface AiHypothesis {
  pathologie: string;
  arguments?: string[];
  elements_a_rechercher?: string[];
}

export interface AiSource {
  document: string;
  section: string;
  version: string;
}

export interface AiSuggestion {
  status: 'SUGGESTED' | 'INSUFFICIENT_INFORMATION' | 'REJECTED' | 'UNAVAILABLE';
  message?: string | null;
  orientation?: 'SUR_PLACE' | 'REFERER' | 'URGENCE' | null;
  hypotheses?: AiHypothesis[];
  conduite_a_tenir?: string[];
  sources?: AiSource[];
}

export interface ConsultationResult {
  id: string;
  status?: string;
  urgentReferral: boolean;
  dangerAlerts: DangerAlert[];
  aiSuggestion: AiSuggestion | null;
}

interface PatientPage {
  content: Patient[];
}

@Injectable({ providedIn: 'root' })
export class TriageApi {
  private readonly http = inject(HttpClient);

  getSymptoms(): Observable<SymptomCategory[]> {
    return this.http.get<SymptomCategory[]>('/api/symptoms');
  }

  searchPatients(code: string): Observable<Patient[]> {
    const params = new HttpParams().set('code', code).set('size', '10');
    return this.http
      .get<PatientPage>('/api/patients', { params })
      .pipe(map((page) => page.content));
  }

  createPatient(request: CreatePatientRequest): Observable<Patient> {
    return this.http.post<Patient>('/api/patients', request);
  }

  createConsultation(request: ConsultationRequest): Observable<Pick<ConsultationResult, 'id'>> {
    return this.http.post<Pick<ConsultationResult, 'id'>>('/api/consultations', request);
  }

  evaluateConsultation(id: string): Observable<ConsultationResult> {
    return this.http.post<ConsultationResult>(`/api/consultations/${encodeURIComponent(id)}/evaluate`, {});
  }

  validateConsultation(id: string, actor: string): Observable<ConsultationResult> {
    return this.http.post<ConsultationResult>(
      `/api/consultations/${encodeURIComponent(id)}/validate`,
      { actor },
    );
  }

  referConsultationUrgently(id: string, actor: string): Observable<ConsultationResult> {
    return this.http.post<ConsultationResult>(
      `/api/consultations/${encodeURIComponent(id)}/refer-urgently`,
      { actor },
    );
  }

  reviewConsultation(id: string, actor: string, note: string): Observable<ConsultationResult> {
    return this.http.post<ConsultationResult>(
      `/api/consultations/${encodeURIComponent(id)}/review`,
      { actor, note },
    );
  }
}
