import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';

/** Connexion Keycloak : Authorization Code + PKCE. Le mot de passe n'est jamais saisi dans Angular. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak(environment.keycloak);

  init(): Promise<boolean> {
    return this.keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
  }

  /** Renouvelle le token s'il expire dans moins de 30 s ; session terminée → retour à la page de connexion. */
  async token(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token ?? '';
  }

  get userId(): string {
    return this.keycloak.subject ?? '';
  }

  get username(): string {
    return this.keycloak.tokenParsed?.['preferred_username'] ?? '';
  }

  hasRole(...roles: string[]): boolean {
    return roles.some(role => this.keycloak.hasRealmRole(role));
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
