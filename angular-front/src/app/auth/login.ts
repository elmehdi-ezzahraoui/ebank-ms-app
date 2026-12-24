import { Component, inject } from '@angular/core';
import { Auth } from '../services/auth';

@Component({
  selector: 'app-login',
  styleUrl: './login.css',
  template: `
    <main class="login-screen">
      <section class="login-card text-center">
        <span class="login-mark" aria-hidden="true"><i class="bi bi-bank"></i></span>
        <p class="eyebrow">E-Bank</p>
        <h1>Bienvenue</h1>
        <p class="login-description">Connectez-vous à votre espace bancaire sécurisé.</p>
        <button class="btn btn-primary login-button" type="button" (click)="auth.login()">
          <i class="bi bi-box-arrow-in-right me-2" aria-hidden="true"></i>Se connecter
        </button>
        <p class="login-security"><i class="bi bi-shield-lock me-1" aria-hidden="true"></i>Connexion sécurisée par Keycloak</p>
      </section>
    </main>
  `,
})
export class Login {
  protected readonly auth = inject(Auth);
}
