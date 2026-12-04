import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, isDevMode, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { provideServiceWorker } from '@angular/service-worker';
import { routes } from './app.routes';
import { authInterceptor, errorInterceptor } from './core/http/interceptors';

/**
 * Application-wide providers, used by `bootstrapApplication` in main.ts (there is no NgModule).
 *
 * - Router: lazy-loaded pages; `withComponentInputBinding` passes route parameters (`:id`, `?q=`)
 *   straight into component inputs; every navigation scrolls back to the top.
 * - HttpClient: uses the browser's `fetch`, and every request passes through the two interceptors
 *   (adds the token, turns errors into readable messages).
 * - Service worker: makes the production build an installable PWA that opens offline.
 *   Disabled in `ng serve` so cached files never hide code changes while developing.
 */
export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding(), withInMemoryScrolling({ scrollPositionRestoration: 'top' })),
    provideHttpClient(withFetch(), withInterceptors([authInterceptor, errorInterceptor])),
    provideServiceWorker('ngsw-worker.js', {
      enabled: !isDevMode(),
      // Registers once the app is idle (or after 30 s at most), so it never slows down the first load
      registrationStrategy: 'registerWhenStable:30000',
    }),
  ],
};
