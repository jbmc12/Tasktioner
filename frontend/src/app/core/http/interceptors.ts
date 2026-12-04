import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { API_URL } from '../api-url';
import { AuthService } from '../auth/auth.service';
import { AppError } from '../models';

/**
 * Adds "Authorization: Bearer <token>" to calls to our API.
 * Only to our API: the token must never be sent to any other site.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const apiUrl = inject(API_URL);
  const token = inject(AuthService).token();
  if (token && request.url.startsWith(apiUrl)) {
    request = request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }
  return next(request);
};

/**
 * Turns every HTTP failure into an AppError with a message a person can act on.
 * A 401 outside the sign-in form means the token expired: sign out and explain why.
 */
export const errorInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const isAuthCall = request.url.includes('/auth/');

  return next(request).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) {
        return throwError(() => toAppError(0, 'Something unexpected happened. Please try again.'));
      }
      if (error.status === 401 && !isAuthCall) {
        auth.logout('expired');
      }
      return throwError(() => fromHttpError(error, isAuthCall));
    }),
  );
};

/**
 * Picks the message for a failed request. The server's own `detail` text is preferred because
 * it is the most specific; status 0 means the request never reached the server.
 */
function fromHttpError(error: HttpErrorResponse, isAuthCall: boolean): AppError {
  const body = (error.error ?? {}) as { detail?: string; errors?: Record<string, string> };
  const detail = typeof body.detail === 'string' ? body.detail : null;
  const fieldErrors = body.errors ?? {};

  switch (error.status) {
    case 0:
      return toAppError(0, "Can't reach the server. Check your connection and try again.");
    case 400:
      return toAppError(400, detail ?? 'Some fields need fixing.', fieldErrors);
    case 401:
      return toAppError(401, isAuthCall ? (detail ?? 'Wrong username or password.') : 'Your session has expired. Please sign in again.');
    case 403:
      return toAppError(403, "You don't have permission to do that.");
    case 404:
      return toAppError(404, detail ?? "We couldn't find what you were looking for.");
    case 409:
      return toAppError(409, detail ?? 'That value is already in use.');
    default:
      if (error.status >= 500) {
        return toAppError(error.status, 'Something went wrong on the server. Please try again in a moment.');
      }
      return toAppError(error.status, detail ?? 'The request failed. Please try again.');
  }
}

/** Builds an {@link AppError}. */
function toAppError(status: number, message: string, fieldErrors: Record<string, string> = {}): AppError {
  return { status, message, fieldErrors };
}

/** Type guard: true if the value is an {@link AppError} (lets TypeScript narrow the type). */
export function isAppError(value: unknown): value is AppError {
  return typeof value === 'object' && value !== null && 'message' in value && 'status' in value;
}

/** @returns the message to show for any caught error */
export function errorMessage(value: unknown): string {
  return isAppError(value) ? value.message : 'Something unexpected happened. Please try again.';
}
