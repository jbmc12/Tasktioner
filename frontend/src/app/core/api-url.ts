import { InjectionToken } from '@angular/core';

/**
 * Base URL of the Spring Boot API. Change it here when the backend runs somewhere else.
 * An InjectionToken (instead of a plain constant) so tests or another environment can provide a different URL.
 */
export const API_URL = new InjectionToken<string>('API_URL', {
  providedIn: 'root',
  factory: () => 'http://localhost:8080/api',
});
