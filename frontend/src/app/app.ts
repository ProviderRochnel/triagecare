import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, Subscription } from 'rxjs';
import { DrawerModule } from 'primeng/drawer';
import { MenuModule } from 'primeng/menu';
import { ToolbarModule } from 'primeng/toolbar';
import { ButtonModule } from 'primeng/button';
import { AvatarModule } from 'primeng/avatar';
import { BadgeModule } from 'primeng/badge';
import { MedicalDisclaimer } from './shared/medical-disclaimer/medical-disclaimer';
import { AuthService } from './core/auth/auth.service';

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
export class App implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  private routerSubscription?: Subscription;

  readonly isLoginRoute = signal(this.router.url === '/login');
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

  visibleNavigation(): { label: string; icon: string; route: string }[] {
    const role = this.auth.currentUser()?.role;
    if (!role) {
      return [];
    }
    if (role === 'CASHIER' || role === 'LAB_TECHNICIAN') {
      return [this.availableNavigation[0]];
    }
    if (role === 'RECEPTIONIST') {
      return [this.availableNavigation[0], this.availableNavigation[1]];
    }
    return this.availableNavigation;
  }

  readonly futureNavigation = [
    { label: 'Rendez-vous', icon: 'pi pi-calendar' },
    { label: 'Hospitalisations', icon: 'pi pi-building' },
    { label: 'Laboratoire', icon: 'pi pi-flask' },
    { label: 'Pharmacie', icon: 'pi pi-box' },
  ];

  ngOnInit(): void {
    this.routerSubscription = this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => this.isLoginRoute.set(event.urlAfterRedirects === '/login'));
  }

  ngOnDestroy(): void {
    this.routerSubscription?.unsubscribe();
  }

  logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
