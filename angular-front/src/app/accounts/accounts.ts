import { Component, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { AsyncPipe, CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, map, of, startWith, Subject, switchMap } from 'rxjs';
import { RequestStatus } from '../model/account.model';
import type { Account, AccountListState } from '../model/account.model';
import { Loading } from '../services/loading';

@Component({
  selector: 'app-accounts',
  imports: [
    AsyncPipe,
    DatePipe,
    CurrencyPipe,
    FormsModule
  ],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})
export class Accounts {
  private http = inject(HttpClient);
  public loadservice = inject(Loading);
  private reloadAccounts = new Subject<void>();
  selectedAccount: Account | null = null;
  debitAmount: number | null = null;
  debitSubmitting = false;
  debitError: string | null = null;
  feedback: string | null = null;

  accounts$ = this.reloadAccounts.pipe(
    startWith(undefined),
    switchMap(() =>
      this.http.get<Account[]>('http://localhost:9999/ebank-service/api/accounts').pipe(
        map(
          (accounts): AccountListState => ({
            accounts,
            status: RequestStatus.LOADED,
          }),
        ),
        catchError(
          (error: unknown) =>
            of<AccountListState>({
              accounts: [],
              status: RequestStatus.ERROR,
              errorMessage:
                error instanceof Error
                  ? error.message
                  : 'Impossible de charger les comptes.',
            }),
        ),
        startWith<AccountListState>({
          accounts: [],
          status: RequestStatus.LOADING,
        }),
      ),
    ),
  );

  loadAccounts(): void {
    this.reloadAccounts.next();
  }

  openDebit(account: Account): void {
    this.selectedAccount = account;
    this.debitAmount = null;
    this.debitError = null;
    this.feedback = null;
  }

  closeDebit(): void {
    if (this.debitSubmitting) return;
    this.selectedAccount = null;
    this.debitError = null;
  }

  submitDebit(): void {
    const account = this.selectedAccount;
    const amount = this.debitAmount;
    if (!account?.id || amount === null || !Number.isFinite(amount) || amount <= 0) {
      this.debitError = 'Saisissez un montant supérieur à zéro.';
      return;
    }
    if (amount > (account.balance ?? 0)) {
      this.debitError = 'Le montant dépasse le solde disponible.';
      return;
    }

    this.debitSubmitting = true;
    this.debitError = null;
    this.http.post(
      `http://localhost:9999/ebank-service/api/accounts/${encodeURIComponent(account.id)}/transactions`,
      { type: 'DEBIT', amount },
    ).subscribe({
      next: () => {
        this.feedback = 'Le débit a été effectué.';
        this.debitSubmitting = false;
        this.selectedAccount = null;
        this.loadAccounts();
      },
      error: (error: HttpErrorResponse) => {
        this.debitError = this.debitErrorMessage(error);
        this.debitSubmitting = false;
      },
    });
  }

  private debitErrorMessage(error: HttpErrorResponse): string {
    if (error.status === 409) return 'Solde insuffisant pour effectuer ce débit.';
    if (error.error && typeof error.error === 'object') {
      const response = error.error as Record<string, unknown>;
      const message = response['detail'] ?? response['message'];
      if (typeof message === 'string') return message;
    }
    return 'Le débit n’a pas pu être effectué. Réessayez.';
  }
}
