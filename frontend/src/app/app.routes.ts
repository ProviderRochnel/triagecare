import { Routes } from '@angular/router';
import { Dashboard } from './features/dashboard/dashboard';
import { TriageWorkspace } from './features/triage/triage-workspace';

export const routes: Routes = [
  { path: '', component: Dashboard },
  { path: 'triage', component: TriageWorkspace },
  { path: '**', redirectTo: '' },
];
