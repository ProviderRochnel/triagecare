import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [provideRouter([])],
    });
  });

  it('présente l’identité TriageCare et son slogan', async () => {
    const fixture = TestBed.createComponent(Dashboard);
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Bienvenue sur TriageCare');
    expect(compiled.textContent).toContain('La technologie au service de la santé.');
  });

  it('propose le parcours de triage sans inventer de statistiques', async () => {
    const fixture = TestBed.createComponent(Dashboard);
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Nouvelle évaluation');
    expect(compiled.textContent).not.toContain('Rendez-vous du jour');
  });
});
