import { Injectable } from '@angular/core';
import Keycloak, { type KeycloakInstance } from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class Auth {
  private keycloak: KeycloakInstance | null = null;

  async initialize(): Promise<void> {
    const response = await fetch('/keycloak.json');
    if (!response.ok) {
      throw new Error(`Impossible de charger la configuration Keycloak (${response.status}).`);
    }

    this.keycloak = new Keycloak(await response.json());
    await this.keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    this.keycloak.onTokenExpired = () => {
      void this.keycloak?.updateToken(30).catch(() => this.logout());
    };
  }

  token(): string | null {
    return this.keycloak?.token ?? null;
  }

  role(): string | null {
    const roles = this.keycloak?.tokenParsed?.realm_access?.roles ?? [];
    return roles.includes('ADVISOR') ? 'ADVISOR' : roles.includes('CLIENT') ? 'CLIENT' : null;
  }

  customerId(): string | null {
    const customerId = this.keycloak?.tokenParsed?.['customerId'];
    return typeof customerId === 'string' || typeof customerId === 'number' ? String(customerId) : null;
  }

  subject(): string | null {
    const subject = this.keycloak?.tokenParsed?.sub;
    return typeof subject === 'string' ? subject : null;
  }

  isAuthenticated(): boolean {
    return this.keycloak?.authenticated === true;
  }

  login(): void {
    void this.keycloak?.login({ redirectUri: `${window.location.origin}/credits` });
  }

  logout(): void {
    void this.keycloak?.logout({ redirectUri: `${window.location.origin}/login` });
  }
}
