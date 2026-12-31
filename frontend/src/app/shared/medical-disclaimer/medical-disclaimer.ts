import { ChangeDetectionStrategy, Component } from '@angular/core';
import { MessageModule } from 'primeng/message';

/**
 * Avertissement permanent exigé par le cahier des charges (F-10).
 * Affiché sur toutes les pages, il ne peut pas être masqué.
 */
export const MEDICAL_DISCLAIMER = 'Aide à la décision · sous réserve d’avis médical';

@Component({
  selector: 'app-medical-disclaimer',
  imports: [MessageModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<p-message severity="warn" styleClass="disclaimer" role="note">{{ text }}</p-message>`,
  styles: `
    .disclaimer {
      margin: 0;
      padding: 0.5rem 1rem;
      background: var(--tc-warning-bg);
      color: var(--tc-warning-fg);
      border-bottom: 2px solid var(--tc-warning-border);
      font-weight: 600;
      text-align: center;
    }
  `,
})
export class MedicalDisclaimer {
  protected readonly text = MEDICAL_DISCLAIMER;
}
