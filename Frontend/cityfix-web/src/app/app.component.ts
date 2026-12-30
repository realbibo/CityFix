import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <header>
      <a class="brand" routerLink="/">CityFix</a>
      <nav>
        <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">Signalements</a>
        <a routerLink="/mes-signalements" routerLinkActive="on">Mes signalements</a>
      </nav>
      <span class="user">{{ auth.username }} · {{ role }}</span>
      <button class="link" (click)="auth.logout()">Déconnexion</button>
    </header>
    <main><router-outlet /></main>
  `,
})
export class AppComponent {
  readonly auth = inject(AuthService);
  readonly role = this.auth.hasRole('ADMIN') ? 'administrateur' : this.auth.hasRole('AGENT') ? 'agent' : 'citoyen';
}
