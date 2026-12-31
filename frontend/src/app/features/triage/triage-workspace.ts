import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize, of, switchMap, tap } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';
import { CheckboxModule } from 'primeng/checkbox';
import { FieldsetModule } from 'primeng/fieldset';
import { InputTextModule } from 'primeng/inputtext';
import { MessageModule } from 'primeng/message';
import { PanelModule } from 'primeng/panel';
import { SelectModule } from 'primeng/select';
import { SelectButtonModule } from 'primeng/selectbutton';
import { StepsModule } from 'primeng/steps';
import { TagModule } from 'primeng/tag';
import { TextareaModule } from 'primeng/textarea';
import { MenuItem } from 'primeng/api';
import { AuthService } from '../../core/auth/auth.service';
import {
  AiSuggestion,
  ConsultationRequest,
  ConsultationResult,
  Patient,
  Sex,
  SymptomCategory,
  SymptomSeverity,
  TriageApi,
} from '../../core/triage-api';

type WorkspaceStep = 'patient' | 'consultation' | 'result';
type PatientMode = 'search' | 'create';
type PregnancyChoice = 'UNKNOWN' | 'YES' | 'NO';

interface SelectedSymptom {
  severity: SymptomSeverity;
  freeText: string;
}

const VITAL_FIELDS = [
  'temperatureC',
  'heartRate',
  'respiratoryRate',
  'spo2',
  'systolicBp',
  'diastolicBp',
  'glucoseGPerL',
] as const;

@Component({
  selector: 'app-triage-workspace',
  imports: [
    ReactiveFormsModule,
    FormsModule,
    ButtonModule,
    CardModule,
    CheckboxModule,
    FieldsetModule,
    InputTextModule,
    MessageModule,
    PanelModule,
    SelectModule,
    SelectButtonModule,
    StepsModule,
    TagModule,
    TextareaModule,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './triage-workspace.html',
  styleUrl: './triage-workspace.scss',
})
export class TriageWorkspace implements OnInit {
  private readonly api = inject(TriageApi);
  private readonly auth = inject(AuthService);

  readonly steps: MenuItem[] = [
    { label: 'Patient' },
    { label: 'Évaluation' },
    { label: 'Résultats' },
  ];
  readonly patientModeOptions = [
    { label: 'Retrouver un patient', value: 'search' as PatientMode },
    { label: 'Créer une fiche fictive', value: 'create' as PatientMode },
  ];
  readonly sexOptions = [
    { label: 'Femme', value: 'FEMALE' as Sex },
    { label: 'Homme', value: 'MALE' as Sex },
  ];
  readonly pregnancyOptions = [
    { label: 'Non renseignée', value: 'UNKNOWN' as PregnancyChoice },
    { label: 'Oui', value: 'YES' as PregnancyChoice },
    { label: 'Non', value: 'NO' as PregnancyChoice },
  ];
  readonly severityOptions = [
    { label: 'Légère', value: 'MILD' as SymptomSeverity },
    { label: 'Modérée', value: 'MODERATE' as SymptomSeverity },
    { label: 'Sévère', value: 'SEVERE' as SymptomSeverity },
  ];

  readonly step = signal<WorkspaceStep>('patient');
  readonly patientMode = signal<PatientMode>('search');
  readonly selectedPatient = signal<Patient | null>(null);
  readonly searchResults = signal<Patient[]>([]);
  readonly symptomCategories = signal<SymptomCategory[]>([]);
  readonly selectedSymptoms = signal<Record<string, SelectedSymptom>>({});
  readonly result = signal<ConsultationResult | null>(null);
  readonly reviewNote = signal('');
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly patientCodeControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.maxLength(32)],
  });

  readonly patientForm = new FormGroup({
    ageYears: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(0),
      Validators.max(120),
    ]),
    ageMonths: new FormControl<number | null>(0, [Validators.min(0), Validators.max(11)]),
    sex: new FormControl<Sex | null>(null, Validators.required),
    pregnant: new FormControl<PregnancyChoice>('UNKNOWN', { nonNullable: true }),
  });

  readonly intakeForm = new FormGroup({
    reason: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(500)] }),
    onsetDays: new FormControl<number | null>(null, [Validators.min(0), Validators.max(3650)]),
    temperatureC: new FormControl<number | null>(null, [Validators.min(25), Validators.max(45)]),
    heartRate: new FormControl<number | null>(null, [Validators.min(20), Validators.max(300)]),
    respiratoryRate: new FormControl<number | null>(null, [Validators.min(5), Validators.max(150)]),
    spo2: new FormControl<number | null>(null, [Validators.min(40), Validators.max(100)]),
    systolicBp: new FormControl<number | null>(null, [Validators.min(40), Validators.max(300)]),
    diastolicBp: new FormControl<number | null>(null, [Validators.min(20), Validators.max(200)]),
    glucoseGPerL: new FormControl<number | null>(null, [Validators.min(0.1), Validators.max(10)]),
  });

  draftConsultationId: string | null = null;

  ngOnInit(): void {
    this.api.getSymptoms().subscribe({
      next: (categories) => this.symptomCategories.set(categories),
      error: (error: unknown) => this.error.set(this.describeError(error)),
    });
  }

  setPatientMode(mode: PatientMode): void {
    this.patientMode.set(mode);
    this.error.set(null);
  }

  activeStepIndex(): number {
    return this.step() === 'patient' ? 0 : this.step() === 'consultation' ? 1 : 2;
  }

  searchPatients(): void {
    const code = this.patientCodeControl.value.trim();
    if (!code) {
      this.error.set('Saisissez le code patient pour lancer la recherche.');
      return;
    }

    this.error.set(null);
    this.busy.set(true);
    this.api
      .searchPatients(code)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (patients) => {
          this.searchResults.set(patients);
          if (patients.length === 0) {
            this.error.set('Aucun patient trouvé avec ce code.');
          }
        },
        error: (error: unknown) => this.error.set(this.describeError(error)),
      });
  }

  createPatient(): void {
    if (this.patientForm.invalid) {
      this.patientForm.markAllAsTouched();
      this.error.set('Vérifiez l’âge et le sexe renseignés.');
      return;
    }

    const values = this.patientForm.getRawValue();
    if (values.ageYears === null || values.sex === null) {
      this.error.set('L’âge et le sexe sont nécessaires pour créer la fiche.');
      return;
    }

    this.error.set(null);
    this.busy.set(true);
    this.api
      .createPatient({
        ageYears: values.ageYears,
        ageMonths: values.ageMonths ?? 0,
        sex: values.sex,
        pregnant:
          values.sex === 'FEMALE'
            ? values.pregnant === 'UNKNOWN'
              ? null
              : values.pregnant === 'YES'
            : null,
      })
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (patient) => this.choosePatient(patient),
        error: (error: unknown) => this.error.set(this.describeError(error)),
      });
  }

  choosePatient(patient: Patient): void {
    this.selectedPatient.set(patient);
    this.searchResults.set([]);
    this.error.set(null);
    this.step.set('consultation');
  }

  setSymptom(code: string, checked: boolean): void {
    this.selectedSymptoms.update((selected) => {
      const next = { ...selected };
      if (checked) {
        next[code] = next[code] ?? { severity: 'MODERATE', freeText: '' };
      } else {
        delete next[code];
      }
      return next;
    });
  }

  isSymptomSelected(code: string): boolean {
    return code in this.selectedSymptoms();
  }

  updateSymptomSeverity(code: string, severity: SymptomSeverity): void {
    this.selectedSymptoms.update((selected) => ({
      ...selected,
      [code]: { ...selected[code], severity },
    }));
  }

  updateOtherSymptom(text: string): void {
    this.selectedSymptoms.update((selected) => ({
      ...selected,
      OTHER: { ...selected['OTHER'], freeText: text },
    }));
  }

  submitConsultation(): void {
    if (this.intakeForm.invalid) {
      this.intakeForm.markAllAsTouched();
      this.error.set('Vérifiez le motif et les valeurs des constantes.');
      return;
    }
    if (this.selectedSymptoms()['OTHER']?.freeText.trim() === '') {
      this.error.set('Précisez le symptôme « Autre » ou retirez-le de la sélection.');
      return;
    }
    const patient = this.selectedPatient();
    if (!patient) {
      this.error.set('Sélectionnez un patient avant de poursuivre.');
      this.step.set('patient');
      return;
    }

    const request = this.buildConsultationRequest(patient.id);
    this.error.set(null);
    this.busy.set(true);

    const draft = this.draftConsultationId
      ? of({ id: this.draftConsultationId })
      : this.api.createConsultation(request).pipe(
          tap((created) => {
            this.draftConsultationId = created.id;
          }),
        );

    draft
      .pipe(
        switchMap((created) => this.api.evaluateConsultation(created.id)),
        finalize(() => this.busy.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.result.set(result);
          this.step.set('result');
        },
        error: (error: unknown) => this.error.set(this.describeError(error)),
      });
  }

  newAssessment(): void {
    this.step.set('patient');
    this.patientMode.set('search');
    this.selectedPatient.set(null);
    this.searchResults.set([]);
    this.patientCodeControl.reset('');
    this.patientForm.reset({ ageYears: null, ageMonths: 0, sex: null, pregnant: 'UNKNOWN' });
    this.intakeForm.reset();
    this.selectedSymptoms.set({});
    this.result.set(null);
    this.draftConsultationId = null;
    this.error.set(null);
  }

  suggestionMessage(suggestion: AiSuggestion): string | null {
    if (suggestion.status !== 'SUGGESTED') {
      return suggestion.message ?? 'Aucune suggestion exploitable n’a été produite.';
    }
    return null;
  }

  validateConsultation(): void {
    const consultation = this.result();
    if (!consultation) {
      return;
    }
    const actor = this.auth.currentUser()?.displayName ?? 'Soignant démo';
    this.busy.set(true);
    this.api.validateConsultation(consultation.id, actor).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: (updated) => this.result.set(updated),
      error: (error: unknown) => this.error.set(this.describeError(error)),
    });
  }

  referConsultationUrgently(): void {
    const consultation = this.result();
    if (!consultation) {
      return;
    }
    const actor = this.auth.currentUser()?.displayName ?? 'Soignant démo';
    this.busy.set(true);
    this.api.referConsultationUrgently(consultation.id, actor).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: (updated) => this.result.set(updated),
      error: (error: unknown) => this.error.set(this.describeError(error)),
    });
  }

  reviewConsultation(): void {
    const consultation = this.result();
    if (!consultation) {
      return;
    }
    const actor = this.auth.currentUser()?.displayName ?? 'Soignant démo';
    this.busy.set(true);
    this.api.reviewConsultation(consultation.id, actor, this.reviewNote().trim()).pipe(
      finalize(() => this.busy.set(false)),
    ).subscribe({
      next: (updated) => this.result.set(updated),
      error: (error: unknown) => this.error.set(this.describeError(error)),
    });
  }

  private buildConsultationRequest(patientId: string): ConsultationRequest {
    const values = this.intakeForm.getRawValue();
    const vitals = Object.fromEntries(
      VITAL_FIELDS.flatMap((field) => {
        const value = values[field];
        return value === null ? [] : [[field, value]];
      }),
    );
    const symptoms = Object.entries(this.selectedSymptoms()).map(([code, value]) => ({
      code,
      severity: value.severity,
      ...(code === 'OTHER' ? { freeText: value.freeText.trim() } : {}),
    }));

    return {
      patientId,
      reason: values.reason.trim(),
      ...(values.onsetDays === null ? {} : { onsetDays: values.onsetDays }),
      ...(Object.keys(vitals).length === 0 ? {} : { vitals }),
      symptoms,
    };
  }

  private describeError(error: unknown): string {
    if (error instanceof HttpErrorResponse && typeof error.error === 'object' && error.error !== null) {
      const problem = error.error as Record<string, unknown>;
      if (typeof problem['detail'] === 'string') {
        return problem['detail'];
      }
      if (typeof problem['title'] === 'string') {
        return problem['title'];
      }
    }
    return 'Une erreur est survenue. Réessayez ou contactez l’administrateur.';
  }
}
