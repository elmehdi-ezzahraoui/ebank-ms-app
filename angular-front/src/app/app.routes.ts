import { Router, Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import { CreditApplications } from './credit-applications/credit-applications';
import { Login } from './auth/login';
import { Auth } from './services/auth';
import { inject } from '@angular/core';

const requireLogin = () => inject(Auth).isAuthenticated()
  ? true
  : inject(Router).createUrlTree(['/login']);

const requireAdvisor = () => inject(Auth).role() === 'ADVISOR'
  ? true
  : inject(Router).createUrlTree(['/credits']);

const requireEbankRole = () => ['CLIENT', 'ADVISOR'].includes(inject(Auth).role() ?? '')
  ? true
  : inject(Router).createUrlTree(['/login']);

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'accounts', component: Accounts, canActivate: [requireLogin, requireAdvisor] },
  { path: 'bot', component: BotUi, canActivate: [requireLogin, requireEbankRole] },
  { path: 'credits', component: CreditApplications, canActivate: [requireLogin, requireEbankRole] },
  { path: '', pathMatch: 'full', redirectTo: 'credits' },
];
