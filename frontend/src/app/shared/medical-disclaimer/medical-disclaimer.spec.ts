import { TestBed } from '@angular/core/testing';
import { MEDICAL_DISCLAIMER, MedicalDisclaimer } from './medical-disclaimer';

describe('MedicalDisclaimer', () => {
  it('affiche le texte exact exigé par F-10', async () => {
    const fixture = TestBed.createComponent(MedicalDisclaimer);
    await fixture.whenStable();

    const note = (fixture.nativeElement as HTMLElement).querySelector('[role="note"]');
    expect(note?.textContent?.trim()).toBe('Aide à la décision · sous réserve d’avis médical');
    expect(MEDICAL_DISCLAIMER).toBe('Aide à la décision · sous réserve d’avis médical');
  });
});
