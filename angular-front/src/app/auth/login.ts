import { Component, inject } from '@angular/core';
import { Auth } from '../services/auth';

@Component({
  selector: 'app-login',
  template: `
    <main class="container py-4" style="max-width: 32rem">
      <h1>Connexion E-Bank</h1>
      <p>La connexion sécurisée est gérée par Keycloak.</p>
      <button class="btn btn-primary" type="button" (click)="auth.login()">Se connecter</button>
    </main>
  `,
})
export class Login {
  protected readonly auth = inject(Auth);
}
