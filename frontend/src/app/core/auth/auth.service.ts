import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, map, tap } from 'rxjs';
import { API_URL } from '../api-url';
import { AuthResponse, Profile } from '../models';
import { readJson, removeKey, writeJson } from '../storage';

const SESSION_KEY = 'tasktioner.session';

/** What is saved in localStorage after signing in. */
interface Session {
  token: string;
  expiresAt: string;
  user: Profile;
}

/** Why the user was signed out: "expired" shows an explanation on the sign-in page. */
export type LogoutReason = 'expired' | 'deleted' | 'signed-out';

/**
 * Keeps the signed-in user's token. The token is a JWT signed by the backend;
 * the auth interceptor sends it as "Authorization: Bearer <token>" on every API call.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = inject(API_URL);
  private readonly router = inject(Router);

  // A signal: anything that reads user() or isSignedIn() updates by itself when this changes
  private readonly session = signal<Session | null>(this.restoreSession());

  /** The signed-in user's profile, or null. */
  readonly user = computed(() => this.session()?.user ?? null);
  /** True while there is a session. */
  readonly isSignedIn = computed(() => this.session() !== null);

  /**
   * POST /api/auth/login. On success the session is saved before the caller receives the profile.
   *
   * @returns the profile; errors arrive as {@link AppError} (wrong credentials → 401 message)
   */
  login(username: string, password: string): Observable<Profile> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/auth/login`, { username, password }).pipe(
      tap((response) => this.startSession(response)),
      map((response) => response.user),
    );
  }

  /** POST /api/auth/register: creates the account and signs in with it straight away. */
  register(username: string, email: string, password: string): Observable<Profile> {
    return this.http
      .post<AuthResponse>(`${this.apiUrl}/auth/register`, { username, email, password })
      .pipe(
        tap((response) => this.startSession(response)),
        map((response) => response.user),
      );
  }

  /** Returns the token, or null when there is none or it has expired. */
  token(): string | null {
    const current = this.session();
    if (!current) {
      return null;
    }
    if (isExpired(current.expiresAt)) {
      this.clearSession();
      return null;
    }
    return current.token;
  }

  /** Replaces the stored profile (after saving preferences), keeping the token. */
  updateUser(user: Profile): void {
    const current = this.session();
    if (current) {
      this.saveSession({ ...current, user });
    }
  }

  /**
   * Signs out and goes to /login.
   *
   * @param reason "expired" or "deleted" is added as ?reason= so the sign-in page explains what happened
   */
  logout(reason: LogoutReason = 'signed-out'): void {
    this.clearSession();
    const queryParams = reason === 'signed-out' ? {} : { reason };
    void this.router.navigate(['/login'], { queryParams });
  }

  private startSession(response: AuthResponse): void {
    this.saveSession({ token: response.token, expiresAt: response.expiresAt, user: response.user });
  }

  private saveSession(session: Session): void {
    this.session.set(session);
    writeJson(SESSION_KEY, session);
  }

  private clearSession(): void {
    this.session.set(null);
    removeKey(SESSION_KEY);
  }

  /** Loads the saved session when the app starts. A damaged or expired one counts as signed out. */
  private restoreSession(): Session | null {
    const stored = readJson<Session>(SESSION_KEY);
    if (!stored?.token || isExpired(stored.expiresAt)) {
      removeKey(SESSION_KEY);
      return null;
    }
    return stored;
  }
}

/** @returns true when the date has passed or can't be read (safer to treat it as expired) */
function isExpired(expiresAt: string): boolean {
  const expiry = Date.parse(expiresAt);
  return Number.isNaN(expiry) || expiry <= Date.now();
}
