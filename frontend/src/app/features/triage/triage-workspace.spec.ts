import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { TriageApi } from '../../core/triage-api';
import { TriageWorkspace } from './triage-workspace';

describe('TriageWorkspace', () => {
  const patient = {
    id: 'patient-1',
    code: 'TC-000001',
    ageInMonths: 36,
    sex: 'MALE' as const,
    pregnant: null,
  };
  const api = {
    getSymptoms: vi.fn().mockReturnValue(
      of([
        {
          category: 'DANGER_SIGN',
          label: 'Signes généraux de danger',
          symptoms: [{ code: 'CONVULSIONS', label: 'Convulsions' }],
        },
      ]),
    ),
    searchPatients: vi.fn().mockReturnValue(of([patient])),
    createPatient: vi.fn().mockReturnValue(of(patient)),
    createConsultation: vi.fn(),
    evaluateConsultation: vi.fn(),
    validateConsultation: vi.fn(),
    referConsultationUrgently: vi.fn(),
    reviewConsultation: vi.fn(),
  };

  beforeEach(() => {
    vi.clearAllMocks();
    api.getSymptoms.mockReturnValue(
      of([
        {
          category: 'DANGER_SIGN',
          label: 'Signes généraux de danger',
          symptoms: [{ code: 'CONVULSIONS', label: 'Convulsions' }],
        },
      ]),
    );
    api.searchPatients.mockReturnValue(of([patient]));
    api.createPatient.mockReturnValue(of(patient));
    TestBed.configureTestingModule({
      imports: [TriageWorkspace],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        { provide: TriageApi, useValue: api },
      ],
    });
  });

  it('permet de rechercher un patient avec son code généré', () => {
    const fixture = TestBed.createComponent(TriageWorkspace);
    fixture.detectChanges();

    fixture.componentInstance.patientCodeControl.setValue('TC-000001');
    fixture.componentInstance.searchPatients();
    fixture.detectChanges();

    expect(api.searchPatients).toHaveBeenCalledWith('TC-000001');
    expect(fixture.nativeElement.textContent).toContain('TC-000001');
  });

  it('crée une fiche avec les seules données démographiques prévues', () => {
    const fixture = TestBed.createComponent(TriageWorkspace);
    fixture.detectChanges();

    fixture.componentInstance.patientForm.patchValue({
      ageYears: 3,
      ageMonths: 0,
      sex: 'FEMALE',
      pregnant: 'YES',
    });
    fixture.componentInstance.createPatient();

    expect(api.createPatient).toHaveBeenCalledWith({
      ageYears: 3,
      ageMonths: 0,
      sex: 'FEMALE',
      pregnant: true,
    });
    expect(fixture.componentInstance.selectedPatient()).toEqual(patient);
    expect(fixture.componentInstance.step()).toBe('consultation');
  });

  it('envoie la consultation et affiche l’urgence avant la suggestion IA', () => {
    api.createConsultation.mockReturnValue(of({ id: 'consultation-1' }));
    api.evaluateConsultation.mockReturnValue(
      of({
        id: 'consultation-1',
        status: 'EN_ATTENTE_VALIDATION',
        urgentReferral: true,
        dangerAlerts: [{ ruleId: 'PCIME_CONVULSIONS', message: 'Convulsions observées.' }],
        aiSuggestion: {
          status: 'SUGGESTED',
          orientation: 'URGENCE',
          hypotheses: [],
          conduite_a_tenir: ['Référer en urgence.'],
          sources: [{ document: 'Protocole de démonstration', section: 'Urgence', version: '1' }],
        },
        disclaimer: 'Aide à la décision · sous réserve d’avis médical',
      }),
    );
    const fixture = TestBed.createComponent(TriageWorkspace);
    fixture.detectChanges();
    const workspace = fixture.componentInstance;

    workspace.choosePatient(patient);
    workspace.intakeForm.patchValue({ reason: 'Convulsions observées', onsetDays: 0 });
    workspace.setSymptom('CONVULSIONS', true);
    workspace.submitConsultation();
    fixture.detectChanges();

    const root = fixture.nativeElement as HTMLElement;
    const urgentAlert = root.querySelector('.urgent-alert');
    const suggestion = root.querySelector('.suggestion-panel');

    expect(api.createConsultation).toHaveBeenCalledWith(
      expect.objectContaining({
        patientId: patient.id,
        reason: 'Convulsions observées',
        symptoms: [expect.objectContaining({ code: 'CONVULSIONS' })],
      }),
    );
    expect(api.evaluateConsultation).toHaveBeenCalledWith('consultation-1');
    expect(urgentAlert?.textContent).toContain('Référer en urgence');
    expect(suggestion?.textContent).toContain('Protocole de démonstration');
    expect(
      urgentAlert !== null &&
        suggestion !== null &&
        Boolean(urgentAlert.compareDocumentPosition(suggestion) & Node.DOCUMENT_POSITION_FOLLOWING),
    ).toBe(true);
  });
});
