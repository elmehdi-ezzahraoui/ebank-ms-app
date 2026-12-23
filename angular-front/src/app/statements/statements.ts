import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../services/auth';
import { timeout } from 'rxjs';

interface AccountOption {
  id: string;
  customerId: number;
  balance: number;
  currency: string;
  type: 'CURRENT_ACCOUNT' | 'SAVINGS_ACCOUNT';
}
interface StatementOperation { id: string; type: string; amount: number; balanceAfter: number; occurredAt: string; }
interface MonthlyStatement {
  accountId: string;
  period: string;
  openingBalance: number;
  closingBalance: number;
  totalDebits: number;
  totalCredits: number;
  operations: StatementOperation[];
}

@Component({
  selector: 'app-statements',
  imports: [FormsModule, CurrencyPipe, DatePipe],
  templateUrl: './statements.html',
})
export class Statements implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly auth = inject(Auth);
  private readonly accountsEndpoint = 'http://localhost:9999/ebank-service/api/statements/accounts';
  readonly statementsEndpoint = 'http://localhost:9999/ebank-service/api/statements';
  accounts: AccountOption[] = [];
  accountId = '';
  period = new Date().toISOString().slice(0, 7);
  statement: MonthlyStatement | null = null;
  loading = false;
  loadingAccounts = true;
  accountsLoadFailed = false;
  downloading = false;
  error: string | null = null;
  noOperations = false;

  ngOnInit(): void {
    const url = this.accountsEndpoint;
    this.http.get<AccountOption[]>(url).pipe(timeout(15000)).subscribe({
      next: (accounts) => {
        this.accounts = accounts;
        this.accountId = accounts[0]?.id ?? '';
        this.loadingAccounts = false;
        this.accountsLoadFailed = false;
        this.changeDetector.markForCheck();
      },
      error: (response) => {
        this.loadingAccounts = false;
        this.accountsLoadFailed = true;
        this.error = response.name === 'TimeoutError'
          ? 'Le chargement des comptes a dépassé 15 secondes. Vérifiez la Gateway et ebank-service, puis réessayez.'
          : response.status === 403
          ? 'Accès refusé : vérifiez que l’identité cliente du jeton est associée à un identifiant client bancaire dans la configuration de ebank-service.'
          : response.status === 401
            ? 'Votre session a expiré ou vous n’êtes pas connecté. Reconnectez-vous pour accéder à vos comptes.'
            : response.status === 0
              ? 'La Gateway ou ebank-service ne répond pas. Vérifiez qu’ils sont démarrés et enregistrés dans Eureka.'
              : `Impossible de charger les comptes (HTTP ${response.status}). Vérifiez que ebank-service a été redémarré avec la dernière version.`;
        this.changeDetector.markForCheck();
      },
    });
  }

  load(): void {
    if (!this.accountId || !this.period) return;
    this.loading = true;
    this.statement = null;
    this.error = null;
    this.noOperations = false;
    this.http.get<MonthlyStatement>(`${this.statementsEndpoint}/${encodeURIComponent(this.accountId)}/${this.period}`)
      .pipe(timeout(30000))
      .subscribe({
        next: (statement) => {
          this.statement = statement;
          this.loading = false;
          this.changeDetector.markForCheck();
        },
        error: (response) => {
          this.noOperations = response.status === 404;
          this.error = response.name === 'TimeoutError'
            ? 'La génération du relevé dépasse 30 secondes. Réessayez ou vérifiez ebank-service.'
            : this.noOperations
              ? null
            : 'Le relevé mensuel n’a pas pu être généré.';
          this.loading = false;
          this.changeDetector.markForCheck();
        },
      });
  }

  accountTypeLabel(account: AccountOption): string {
    return account.type === 'SAVINGS_ACCOUNT' ? 'Compte épargne' : 'Compte courant';
  }

  accountLabel(account: AccountOption): string {
    const suffix = account.id.slice(-4).toUpperCase();
    return `${this.accountTypeLabel(account)} •••• ${suffix}`;
  }

  download(): void {
    if (!this.statement || this.downloading) return;
    this.downloading = true;
    this.http.get(`${this.statementsEndpoint}/${encodeURIComponent(this.accountId)}/${this.period}/download`,
      { responseType: 'blob' }).pipe(timeout(30000)).subscribe({
      next: (file) => {
        const url = URL.createObjectURL(file);
        const link = document.createElement('a');
        link.href = url;
        link.download = `releve-${this.accountId}-${this.period}.csv`;
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        this.downloading = false;
        this.changeDetector.markForCheck();
      },
      error: (response) => {
        this.error = response.name === 'TimeoutError'
          ? 'Le téléchargement dépasse 30 secondes. Réessayez.'
          : 'Le téléchargement du relevé a échoué.';
        this.downloading = false;
        this.changeDetector.markForCheck();
      },
    });
  }
}
