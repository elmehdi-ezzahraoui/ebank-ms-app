import { DatePipe, CurrencyPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../services/auth';
import { Subscription, timeout, timer } from 'rxjs';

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

interface CreditNotification {
  eventId: string;
  reference: string;
  status: string;
  message: string;
  createdAt: string;
}

@Component({
  selector: 'app-credit-applications',
  imports: [FormsModule, DatePipe, CurrencyPipe],
  templateUrl: './credit-applications.html',
})
export class CreditApplications implements OnInit, OnDestroy {
  private readonly http = inject(HttpClient);
  private readonly changeDetector = inject(ChangeDetectorRef);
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
  selectedApplication: CreditApplication | null = null;
  processingReference: string | null = null;
  private notificationRefresh?: Subscription;
  private readonly notificationIds = new Set<string>();

  ngOnInit(): void {
    if (this.auth.role() === 'CLIENT' && !this.auth.customerId()) {
      this.error = 'Votre compte Keycloak n’est pas associé à un identifiant client. '
        + 'Contactez votre conseiller pour faire configurer customerId, puis reconnectez-vous.';
      return;
    }
    this.loadApplications();
    if (this.auth.role() === 'CLIENT') {
      this.notificationRefresh = timer(0, 15000).subscribe(() => this.refreshNotifications());
    }
  }

  ngOnDestroy(): void {
    this.notificationRefresh?.unsubscribe();
  }

  loadApplications(): void {
    if (this.auth.role() === 'CLIENT' && !this.auth.customerId()) return;
    this.loading = true;
    const url = this.auth.role() === 'ADVISOR' ? this.endpoint : this.endpoint + '/mine';
    this.http.get<CreditApplication[]>(url).pipe(timeout(15000)).subscribe({
      next: (items) => {
        this.applications = items;
        this.error = null;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: (response) => {
        this.error = response.name === 'TimeoutError'
          ? 'Le chargement des demandes dépasse 15 secondes. Vérifiez credit-service et réessayez.'
          : 'Impossible de charger les demandes de crédit.';
        this.loading = false;
        this.changeDetector.markForCheck();
      },
    });
  }

  submit(): void {
    if (!this.confirmed || this.amount === null || this.loading) return;
    if (!window.confirm(`Confirmer le dépôt d'une demande de ${this.amount} € sur ${this.durationMonths} mois ?`)) return;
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
    }).pipe(timeout(15000)).subscribe({
      next: (application) => {
        this.notice = `Demande enregistrée. Votre référence est ${application.reference}.`;
        this.amount = null;
        this.confirmed = false;
        this.loading = false;
        this.loadApplications();
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'La demande n’a pas pu être enregistrée. Vérifiez le montant et la durée.';
        this.loading = false;
        this.changeDetector.markForCheck();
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
    this.http.post<LinkCodeResponse>('http://localhost:9999/credit-service/api/telegram/link-codes', {})
      .pipe(timeout(15000)).subscribe({
      next: ({ code, expiresAt }) => {
        this.linkCode = code;
        this.notice = `Tout nouveau code invalide le précédent. Envoyez /link ${code} au bot avant `
          + `${new Date(expiresAt).toLocaleTimeString()}.`;
        this.creatingTelegramLink = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Impossible de créer un code d’association Telegram.';
        this.creatingTelegramLink = false;
        this.changeDetector.markForCheck();
      },
    });
  }

  decide(application: CreditApplication, accepted: boolean): void {
    if (this.processingReference) return;
    if (!this.decisionReason.trim()) {
      this.error = 'Un motif est obligatoire pour traiter une demande.';
      return;
    }
    const action = accepted ? 'accepter' : 'refuser';
    if (!window.confirm(`Confirmer la décision « ${action} » pour ${application.reference} ?`)) return;
    this.processingReference = application.reference;
    this.http.post<CreditApplication>(`${this.endpoint}/${application.reference}/decision`, {
      accepted,
      reason: this.decisionReason.trim(),
    }).pipe(timeout(15000)).subscribe({
      next: () => {
      this.notice = accepted
        ? `La demande ${application.reference} a été acceptée. Le montant a été versé sur le compte courant en EUR du client.`
        : `La demande ${application.reference} a été refusée.`;
        this.decisionReason = '';
        this.processingReference = null;
        this.loadApplications();
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'La décision n’a pas pu être enregistrée.';
        this.processingReference = null;
        this.changeDetector.markForCheck();
      },
    });
  }

  private refreshNotifications(): void {
    this.http.get<CreditNotification[]>(`${this.endpoint}/notifications`).pipe(timeout(10000)).subscribe({
      next: (notifications) => {
        const storageKey = `credit-notifications:${this.auth.customerId()}`;
        if (this.notificationIds.size === 0) {
          const savedIds = typeof localStorage === 'undefined'
            ? []
            : (localStorage.getItem(storageKey) ?? '').split('\n').filter(Boolean);
          savedIds.forEach((eventId) => this.notificationIds.add(eventId));
        }
        const fresh = notifications.filter((notification) => !this.notificationIds.has(notification.eventId));
        notifications.forEach((notification) => this.notificationIds.add(notification.eventId));
        if (fresh.length > 0) {
          this.notice = fresh.map((notification) => notification.message).join(' ');
          this.loadApplications();
        }
        if (typeof localStorage !== 'undefined') {
          localStorage.setItem(storageKey, [...this.notificationIds].join('\n'));
        }
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Les notifications ne peuvent pas être actualisées.';
        this.changeDetector.markForCheck();
      },
    });
  }
}
