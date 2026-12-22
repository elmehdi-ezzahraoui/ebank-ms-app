import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { Auth } from '../services/auth';
import { authInterceptor } from '../interceptor/auth-interceptor';

import { BotUi } from './bot-ui';

describe('BotUi', () => {
  let component: BotUi;
  let fixture: ComponentFixture<BotUi>;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BotUi],
      providers: [
        { provide: Auth, useValue: { role: () => 'CLIENT', customerId: () => '17', token: () => 'jwt-token' } },
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(BotUi);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => httpTesting.verify());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('prepares a credit request from a free-form amount and duration', () => {
    component.query = 'Je veux un crédit de 5 000 euros sur 24 mois';

    component.askAgent();

    expect(component.pendingCredit).toEqual({ amount: 5000, durationMonths: 24 });
    expect(component.creditConfirmed).toBe(false);
  });

  it('collects missing amount and duration before showing the confirmation', () => {
    component.query = 'Je souhaite demander un crédit';
    component.askAgent();
    component.query = '7 500 euros';
    component.askAgent();
    component.query = '36 mois';
    component.askAgent();

    expect(component.pendingCredit).toEqual({ amount: 7500, durationMonths: 36 });
  });

  it('submits the confirmed credit using the authenticated customer token', () => {
    component.query = 'Un prêt de 4 200,50 euros sur 12 mois';
    component.askAgent();
    component.creditConfirmed = true;

    component.confirmCreditRequest();

    const request = httpTesting.expectOne('http://localhost:9999/credit-service/api/credit-applications');
    expect(request.request.headers.get('Authorization')).toBeTruthy();
    expect(request.request.body).toEqual({ amount: 4200.5, durationMonths: 12 });
    request.flush({ reference: 'CR-TEST' });
    expect(component.pendingCredit).toBeNull();
  });
});
