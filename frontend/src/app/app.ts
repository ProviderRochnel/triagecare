import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { DrawerModule } from 'primeng/drawer';
import { MenuModule } from 'primeng/menu';
import { ToolbarModule } from 'primeng/toolbar';
import { ButtonModule } from 'primeng/button';
import { AvatarModule } from 'primeng/avatar';
import { BadgeModule } from 'primeng/badge';
import { MedicalDisclaimer } from './shared/medical-disclaimer/medical-disclaimer';

@Component({
  selector: 'app-root',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    DrawerModule,
    MenuModule,
    ToolbarModule,
    ButtonModule,
    AvatarModule,
    BadgeModule,
    MedicalDisclaimer,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  readonly mobileMenuOpen = signal(false);
  readonly today = new Intl.DateTimeFormat('fr-FR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  }).format(new Date());

  readonly availableNavigation = [
    { label: 'Tableau de bord', icon: 'pi pi-home', route: '/' },
    { label: 'Patients', icon: 'pi pi-users', route: '/triage' },
    { label: 'Consultations', icon: 'pi pi-heart', route: '/triage' },
  ];

  readonly futureNavigation = [
    { label: 'Rendez-vous', icon: 'pi pi-calendar' },
    { label: 'Hospitalisations', icon: 'pi pi-building' },
    { label: 'Laboratoire', icon: 'pi pi-flask' },
    { label: 'Pharmacie', icon: 'pi pi-box' },
  ];
}
