import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { Accounts } from './accounts';

describe('Accounts', () => {
  let component: Accounts;
  let fixture: ComponentFixture<Accounts>;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpTesting = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Accounts);
    component = fixture.componentInstance;
    fixture.detectChanges();
    httpTesting.expectOne('http://localhost:9999/ebank-service/api/accounts').flush([
      { id: 'account-1', balance: 100, currency: 'EUR' },
    ]);
    await fixture.whenStable();
  });

  afterEach(() => httpTesting.verify());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('rejects debits greater than the available balance', () => {
    component.openDebit({ id: 'account-1', balance: 100 });
    component.debitAmount = 101;

    component.submitDebit();

    expect(component.debitError).toBe('Le montant dépasse le solde disponible.');
    httpTesting.expectNone((request) => request.method === 'POST');
  });

  it('posts a debit and reloads the accounts after success', () => {
    component.openDebit({ id: 'account-1', balance: 100 });
    component.debitAmount = 25;

    component.submitDebit();

    const request = httpTesting.expectOne(
      'http://localhost:9999/ebank-service/api/accounts/account-1/transactions',
    );
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ type: 'DEBIT', amount: 25 });
    request.flush({ id: 'transaction-1' });

    expect(component.feedback).toBe('Le débit a été effectué.');
    httpTesting.expectOne('http://localhost:9999/ebank-service/api/accounts').flush([
      { id: 'account-1', balance: 75, currency: 'EUR' },
    ]);
  });
});
