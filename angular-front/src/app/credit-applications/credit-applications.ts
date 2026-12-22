import { DatePipe, CurrencyPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../services/auth';

interface CreditApplication {
  reference: string;
  customerId: string;
  amount: number;
  durationMonths: number;
  status: string;
  decisionReason: string | null;
  channel: string;
  createdAt: string;
  decidedAt: string | null;
}

interface LinkCodeResponse {
  code: string;
  expiresAt: string;
}

@Component({
  selector: 'app-credit-applications',
  imports: [FormsModule, DatePipe, CurrencyPipe],
  templateUrl: './credit-applications.html',
})
export class CreditApplications implements OnInit {
  private readonly http = inject(HttpClient);
  readonly auth = inject(Auth);
  readonly endpoint = 'http://localhost:9999/credit-service/api/credit-applications';

  applications: CreditApplication[] = [];
  amount: number | null = null;
  durationMonths = 12;
  decisionReason = '';
  linkCode: string | null = null;
  error: string | null = null;
  notice: string | null = null;
  confirmed = false;
  loading = false;
  creatingTelegramLink = false;

  ngOnInit(): void {
    if (this.auth.role() === 'CLIENT' && !this.auth.customerId()) {
      this.error = 'Votre compte Keycloak n’est pas associé à un identifiant client. '
        + 'Contactez votre conseiller pour faire configurer customerId, puis reconnectez-vous.';
      return;
    }
    this.loadApplications();
  }

  loadApplications(): void {
    if (this.auth.role() === 'CLIENT' && !this.auth.customerId()) return;
    const url = this.auth.role() === 'ADVISOR' ? this.endpoint + '/pending' : this.endpoint + '/mine';
    this.http.get<CreditApplication[]>(url).subscribe({
      next: (items) => {
        this.applications = items;
        this.error = null;
      },
      error: () => (this.error = 'Impossible de charger les demandes de crédit.'),
    });
  }

  submit(): void {
    if (!this.confirmed || this.amount === null || this.loading) return;
    if (this.auth.role() !== 'ADVISOR' && !this.auth.customerId()) {
      this.error = 'Votre compte Keycloak n’est pas associé à un identifiant client. '
        + 'Contactez votre conseiller pour faire configurer customerId, puis reconnectez-vous.';
      return;
    }
    this.loading = true;
    this.error = null;
    this.notice = null;
    this.http.post<CreditApplication>(this.endpoint, {
      amount: this.amount,
      durationMonths: this.durationMonths,
    }).subscribe({
      next: (application) => {
        this.notice = `Demande enregistrée. Votre référence est ${application.reference}.`;
        this.amount = null;
        this.confirmed = false;
        this.loading = false;
        this.loadApplications();
      },
      error: () => {
        this.error = 'La demande n’a pas pu être enregistrée. Vérifiez le montant et la durée.';
        this.loading = false;
      },
    });
  }

  createTelegramLink(): void {
    if (this.creatingTelegramLink) return;
    if (!this.auth.customerId()) {
      this.error = 'Votre compte Keycloak n’est pas associé à un identifiant client. '
        + 'Contactez votre conseiller pour faire configurer customerId, puis reconnectez-vous.';
      return;
    }
    this.creatingTelegramLink = true;
    this.linkCode = null;
    this.error = null;
    this.notice = null;
    this.http.post<LinkCodeResponse>('http://localhost:9999/credit-service/api/telegram/link-codes', {}).subscribe({
      next: ({ code, expiresAt }) => {
        this.linkCode = code;
        this.notice = `Tout nouveau code invalide le précédent. Envoyez /link ${code} au bot avant `
          + `${new Date(expiresAt).toLocaleTimeString()}.`;
        this.creatingTelegramLink = false;
      },
      error: () => {
        this.error = 'Impossible de créer un code d’association Telegram.';
        this.creatingTelegramLink = false;
      },
    });
  }

  decide(application: CreditApplication, accepted: boolean): void {
    if (!this.decisionReason.trim()) {
      this.error = 'Un motif est obligatoire pour traiter une demande.';
      return;
    }
    this.http.post<CreditApplication>(`${this.endpoint}/${application.reference}/decision`, {
      accepted,
      reason: this.decisionReason.trim(),
    }).subscribe({
      next: () => {
        this.notice = `La demande ${application.reference} a été traitée.`;
        this.decisionReason = '';
        this.loadApplications();
      },
      error: () => (this.error = 'La décision n’a pas pu être enregistrée.'),
    });
  }
}
