import { CurrencyPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription, catchError, of, switchMap, timeout, timer } from 'rxjs';

interface MonthlyAnalytics {
  accountId: string;
  period: string;
  operationCount: number;
  debitCount: number;
  creditCount: number;
  totalDebits: number;
  totalCredits: number;
}

@Component({
  selector: 'app-analytics',
  imports: [FormsModule, CurrencyPipe],
  templateUrl: './analytics.html',
})
export class Analytics implements OnInit, OnDestroy {
  private readonly http = inject(HttpClient);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private refresh?: Subscription;
  readonly endpoint = 'http://localhost:9999/analytics-service/api/analytics';
  period = new Date().toISOString().slice(0, 7);
  items: MonthlyAnalytics[] = [];
  loading = true;
  error: string | null = null;

  ngOnInit(): void {
    this.refresh = timer(0, 10000).pipe(
      switchMap(() => this.http.get<MonthlyAnalytics[]>(this.endpoint, { params: { period: this.period } })
        .pipe(timeout(8000), catchError(() => of(null)))),
    ).subscribe({
      next: (items) => {
        if (items === null) {
          this.loading = false;
          this.error = 'Les statistiques Kafka sont indisponibles. Vérifiez que Kafka et analytics-service sont démarrés.';
          this.changeDetector.markForCheck();
          return;
        }
        this.items = items;
        this.loading = false;
        this.error = null;
        this.changeDetector.markForCheck();
      },
    });
  }

  ngOnDestroy(): void {
    this.refresh?.unsubscribe();
  }
}
