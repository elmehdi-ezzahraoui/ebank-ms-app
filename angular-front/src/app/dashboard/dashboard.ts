import { DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../services/auth';
import { timeout } from 'rxjs';

interface CreditDashboardStats {
  pending: number;
  accepted: number;
  refused: number;
  averageDecisionHours: number;
  angularApplications: number;
  telegramMcpApplications: number;
}

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './dashboard.html',
})
export class Dashboard implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly auth = inject(Auth);
  readonly endpoint = 'http://localhost:9999/credit-service/api/credit-applications/dashboard';
  from = '';
  to = '';
  stats: CreditDashboardStats | null = null;
  loading = false;
  error: string | null = null;

  ngOnInit(): void {
    const now = new Date();
    this.from = new Date(now.getFullYear(), now.getMonth(), 1).toISOString().slice(0, 10);
    this.to = now.toISOString().slice(0, 10);
    this.load();
  }

  load(): void {
    if (!this.from || !this.to || this.from > this.to) {
      this.error = 'Choisissez une période valide.';
      return;
    }
    this.loading = true;
    this.error = null;
    const from = new Date(`${this.from}T00:00:00Z`).toISOString();
    const toDate = new Date(`${this.to}T00:00:00Z`);
    toDate.setUTCDate(toDate.getUTCDate() + 1);
    const to = toDate.toISOString();
    this.http.get<CreditDashboardStats>(this.endpoint, { params: { from, to } })
      .pipe(timeout(15000)).subscribe({
      next: (stats) => {
        this.stats = stats;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: (response) => {
        this.error = response.name === 'TimeoutError'
          ? 'Le chargement du tableau de bord dépasse 15 secondes. Vérifiez credit-service et réessayez.'
          : 'Le tableau de bord ne peut pas être chargé.';
        this.loading = false;
        this.changeDetector.markForCheck();
      },
    });
  }
}
