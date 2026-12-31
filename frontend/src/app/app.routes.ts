import { Routes } from '@angular/router';
import { Dashboard } from './features/dashboard/dashboard';
import { TriageWorkspace } from './features/triage/triage-workspace';
import { Login } from './features/auth/login';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: '', component: Dashboard, canActivate: [authGuard] },
  { path: 'triage', component: TriageWorkspace, canActivate: [authGuard] },
  { path: '**', redirectTo: '' },
];
