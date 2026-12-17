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

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'accounts', component: Accounts, canActivate: [requireLogin] },
  { path: 'bot', component: BotUi, canActivate: [requireLogin] },
  { path: 'credits', component: CreditApplications, canActivate: [requireLogin] },
  { path: '', pathMatch: 'full', redirectTo: 'credits' },
];
