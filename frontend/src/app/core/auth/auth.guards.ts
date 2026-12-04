import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Pages that need an account. Sends guests to /login and remembers where they were going
 * (`?returnUrl=`), so they land on that page after signing in.
 */
export const signedInGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.token()) {
    return true;
  }
  return inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** Sign in / register pages: already signed-in users go straight to their tasks. */
export const guestGuard: CanActivateFn = () => {
  if (inject(AuthService).token()) {
    return inject(Router).createUrlTree(['/tasks']);
  }
  return true;
};
