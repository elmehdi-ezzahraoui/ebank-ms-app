import { Component, inject } from '@angular/core';
import { AsyncPipe, CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { MarkdownComponent } from 'ngx-markdown';
import { EMPTY, Observable, catchError, finalize, of } from 'rxjs';
import { Loading } from '../services/loading';
import { Auth } from '../services/auth';

interface CreditDraft {
  amount: number;
  durationMonths: number;
}

interface CreditApplication {
  reference: string;
}

@Component({
  selector: 'app-bot-ui',
  imports: [AsyncPipe, CurrencyPipe, FormsModule, MarkdownComponent],
  templateUrl: './bot-ui.html',
  styleUrl: './bot-ui.css',
})
export class BotUi {
  query = '';
  response$: Observable<string> | null = null;
  errorMessage: string | null = null;
  pendingCredit: CreditDraft | null = null;
  creditConfirmed = false;
  creditSubmitting = false;

  readonly loadservice = inject(Loading);
  private readonly http = inject(HttpClient);
  private readonly auth = inject(Auth);
  private creditDraft: { amount: number | null; durationMonths: number | null } | null = null;

  askAgent(): void {
    const query = this.query.trim();
    if (!query || this.loadservice.isLoading()) {
      return;
    }

    const creditIntent = this.isCreditRequest(query);
    const cancelCreditIntent = (this.creditDraft || this.pendingCredit)
      && /\b(annule|annuler|abandonne|abandonner|stop)\b/i.test(this.normalize(query));
    if (this.auth.role() === 'CLIENT' && (this.creditDraft || creditIntent || cancelCreditIntent)) {
      if (creditIntent && (this.creditDraft || this.pendingCredit)) {
        this.creditDraft = null;
        this.pendingCredit = null;
        this.creditConfirmed = false;
      }
      this.errorMessage = null;
      this.query = '';
      this.handleCreditRequest(query);
      return;
    }

    this.response$ = null;
    this.errorMessage = null;
    this.loadservice.setLoading();
    const params = new URLSearchParams({
      query,
      conversationId: this.auth.subject() ?? 'anonymous',
    });
    this.response$ = new Observable<string>((subscriber) => {
      const abortController = new AbortController();
      let responseText = '';

      const dispatchEvent = (event: string): void => {
        const data = event
          .split(/\r\n|\r|\n/)
          .filter((line) => line.startsWith('data:'))
          .map((line) => line.slice(5))
          .join('\n');
        if (data) {
          responseText += data;
          subscriber.next(responseText);
        }
      };

      void (async () => {
        try {
          const response = await fetch(
            `http://localhost:9999/ebank-bot/chatstream?${params.toString()}`,
            {
              headers: { Accept: 'text/event-stream' },
              signal: abortController.signal,
            },
          );
          if (!response.ok) {
            throw new Error(`Le bot a renvoyé une erreur (${response.status}).`);
          }
          if (!response.body) {
            throw new Error('Le flux du bot est vide.');
          }

          const reader = response.body.getReader();
          const decoder = new TextDecoder();
          let buffer = '';
          const processEvents = (): void => {
            const separator = /(?:\r\n|\r|\n){2}/;
            let boundary = separator.exec(buffer);
            while (boundary) {
              dispatchEvent(buffer.slice(0, boundary.index));
              buffer = buffer.slice(boundary.index + boundary[0].length);
              boundary = separator.exec(buffer);
            }
          };

          while (true) {
            const { done, value } = await reader.read();
            if (done) {
              break;
            }
            buffer += decoder.decode(value, { stream: true });
            processEvents();
          }
          buffer += decoder.decode();
          processEvents();
          if (buffer) {
            dispatchEvent(buffer);
          }
          subscriber.complete();
        } catch (error: unknown) {
          if (!subscriber.closed) {
            subscriber.error(error);
          }
        }
      })();

      return () => abortController.abort();
    }).pipe(
      catchError((error: unknown) => {
        this.errorMessage = error instanceof Error && error.message.startsWith('Le bot a renvoyé')
          ? error.message
          : 'Impossible de joindre le bot. Vérifiez que la Gateway et le service ebank-bot sont démarrés.';
        return EMPTY;
      }),
      finalize(() => this.loadservice.setUnloading(false)),
    );
  }

  confirmCreditRequest(): void {
    if (!this.pendingCredit || !this.creditConfirmed || this.creditSubmitting) return;
    if (this.auth.role() !== 'CLIENT' || !this.auth.customerId()) {
      this.errorMessage = this.missingCustomerMessage();
      return;
    }

    this.creditSubmitting = true;
    this.errorMessage = null;
    this.http.post<CreditApplication>('http://localhost:9999/credit-service/api/credit-applications', {
      amount: this.pendingCredit.amount,
      durationMonths: this.pendingCredit.durationMonths,
    }).subscribe({
      next: (application) => {
        this.response$ = of(`Votre demande de crédit est enregistrée sous la référence **${application.reference}**. `
          + 'Elle est automatiquement rattachée à votre compte client connecté.');
        this.pendingCredit = null;
        this.creditDraft = null;
        this.creditConfirmed = false;
        this.creditSubmitting = false;
      },
      error: (error: { status?: number }) => {
        this.errorMessage = error.status === 403
          ? this.missingCustomerMessage()
          : 'La demande n’a pas pu être enregistrée. Vérifiez le montant et la durée, puis réessayez.';
        this.creditSubmitting = false;
      },
    });
  }

  cancelCreditRequest(): void {
    this.pendingCredit = null;
    this.creditDraft = null;
    this.creditConfirmed = false;
    this.response$ = of('La demande de crédit a été annulée. Aucun crédit n’a été créé.');
  }

  private isCreditRequest(query: string): boolean {
    return /\b(credit|emprunt|pret|financement)\b/i.test(this.normalize(query));
  }

  private handleCreditRequest(query: string): void {
    if (/\b(annule|annuler|abandonne|abandonner|stop)\b/i.test(this.normalize(query))) {
      this.creditDraft = null;
      this.pendingCredit = null;
      this.creditConfirmed = false;
      this.response$ = of('La demande de crédit a été annulée. Aucun crédit n’a été créé.');
      return;
    }

    if (!this.auth.customerId()) {
      this.errorMessage = this.missingCustomerMessage();
      this.response$ = null;
      return;
    }

    this.creditDraft ??= { amount: null, durationMonths: null };
    const extracted = this.extractCreditDetails(query);
    this.creditDraft.amount ??= extracted.amount;
    this.creditDraft.durationMonths ??= extracted.durationMonths;

    if (this.creditDraft.amount !== null
        && (this.creditDraft.amount < 1 || this.creditDraft.amount > 10_000_000)) {
      this.response$ = of('Le montant doit être compris entre 1 et 10 000 000 euros. Quel montant souhaitez-vous emprunter ?');
      this.creditDraft.amount = null;
      return;
    }
    if (this.creditDraft.durationMonths !== null
        && (this.creditDraft.durationMonths < 1 || this.creditDraft.durationMonths > 360)) {
      this.response$ = of('La durée doit être comprise entre 1 et 360 mois. Sur combien de mois souhaitez-vous étaler le crédit ?');
      this.creditDraft.durationMonths = null;
      return;
    }

    if (this.creditDraft.amount === null) {
      this.response$ = of('Quel montant souhaitez-vous emprunter ? Vous pouvez répondre par exemple : « 5 000 euros ».');
      return;
    }
    if (this.creditDraft.durationMonths === null) {
      this.response$ = of('Sur combien de mois souhaitez-vous étaler le crédit ? Vous pouvez répondre par exemple : « 36 mois ».');
      return;
    }

    this.pendingCredit = {
      amount: this.creditDraft.amount,
      durationMonths: this.creditDraft.durationMonths,
    };
    this.creditDraft = null;
    this.creditConfirmed = false;
    this.response$ = of('Voici le récapitulatif de votre demande. Vérifiez-le, puis confirmez explicitement son dépôt.');
  }

  private extractCreditDetails(text: string): { amount: number | null; durationMonths: number | null } {
    const normalized = this.normalize(text);
    const durationMatch = /\b(?:sur|pendant|durant|en)?\s*(\d{1,3})\s*(?:mois|mensualites)\b/i.exec(normalized)
      ?? /\b(?:sur|pendant|durant)\s+(\d{1,3})\b/i.exec(normalized);
    const amountText = durationMatch
      ? normalized.slice(0, durationMatch.index) + normalized.slice(durationMatch.index + durationMatch[0].length)
      : normalized;
    const amountMatch = /(?:\d{1,3}(?:(?:[ .\u00a0]\d{3})+|(?:,\d{3})+)(?:[,.]\d{1,2})?|\d+(?:[,.]\d{1,2})?)/i.exec(amountText);
    const amount = amountMatch ? this.parseAmount(amountMatch[0]) : null;

    return {
      amount: amount !== null && Number.isFinite(amount) ? amount : null,
      durationMonths: durationMatch ? Number(durationMatch[1]) : null,
    };
  }

  private parseAmount(value: string): number {
    let normalized = value.replace(/[ \u00a0]/g, '');
    if (normalized.includes(',')) {
      normalized = normalized.replace(/\./g, '').replace(',', '.');
    } else if (/^\d{1,3}(?:\.\d{3})+$/.test(normalized)) {
      normalized = normalized.replace(/\./g, '');
    }
    return Number(normalized);
  }

  private normalize(text: string): string {
    return text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
  }

  private missingCustomerMessage(): string {
    return 'Votre compte Keycloak n’est pas associé à un identifiant client. '
      + 'Contactez votre conseiller pour faire configurer customerId, puis reconnectez-vous.';
  }
}
