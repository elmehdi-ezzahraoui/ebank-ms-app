import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { loadingInterceptorInterceptor } from './interceptor/loading-interceptor-interceptor';
import { authInterceptor } from './interceptor/auth-interceptor';
import { Auth } from './services/auth';
import {provideMarkdown} from 'ngx-markdown';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideAppInitializer(() => inject(Auth).initialize()),
    provideHttpClient(withInterceptors([loadingInterceptorInterceptor, authInterceptor])),
    provideRouter(routes),provideMarkdown()
  ],
};
