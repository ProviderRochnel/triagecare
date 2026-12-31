import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { App } from './app';

describe('App', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient()],
    });
  });

  it('affiche le nom de l’application', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.brand')?.textContent).toContain('TriageCare');
  });

  it('affiche en permanence l’avertissement médical (F-10)', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('app-medical-disclaimer')?.textContent).toContain(
      'Aide à la décision · sous réserve d’avis médical',
    );
  });

  it('affiche la navigation principale TriageCare', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('[aria-label="Navigation principale"]')).not.toBeNull();
    expect(compiled.querySelector('[aria-label="Barre d’application"]')).not.toBeNull();
  });
});
