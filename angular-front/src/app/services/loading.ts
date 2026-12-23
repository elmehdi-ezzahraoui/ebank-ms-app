import { Injectable, signal } from '@angular/core';

@Injectable({
  providedIn: 'root',
})
export class Loading {
  loading = signal<boolean>(false);
  public isLoading = this.loading.asReadonly();
  private activeRequests = 0;

  public setLoading(): void {
    this.activeRequests += 1;
    this.loading.set(true);
  }

  public setUnloading(value: boolean): void {
    if (value) {
      this.loading.set(true);
      return;
    }
    this.activeRequests = Math.max(0, this.activeRequests - 1);
    this.loading.set(this.activeRequests > 0);
  }
}
