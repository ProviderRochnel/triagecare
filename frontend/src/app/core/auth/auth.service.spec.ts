import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [AuthService, provideHttpClient(), provideHttpClientTesting()],
    });
  });

  it('stores and returns a demo JWT session', () => {
    const auth = TestBed.inject(AuthService);
    const http = TestBed.inject(HttpTestingController);

    auth.login('doctor', 'demo').subscribe();
    const request = http.expectOne('/api/auth/login');
    request.flush({
      token: 'demo-jwt',
      expiresInSeconds: 28800,
      user: { username: 'doctor', displayName: 'Dr. Démo', role: 'DOCTOR' },
    });

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.currentUser()?.role).toBe('DOCTOR');
  });

  it('clears the session on logout', () => {
    const auth = TestBed.inject(AuthService);
    auth.login('nurse', 'demo').subscribe();
    TestBed.inject(HttpTestingController).expectOne('/api/auth/login').flush({
      token: 'nurse-jwt',
      expiresInSeconds: 28800,
      user: { username: 'nurse', displayName: 'Infirmier Démo', role: 'NURSE' },
    });

    auth.logout();

    expect(auth.isAuthenticated()).toBe(false);
    expect(auth.currentUser()).toBeNull();
  });
});
