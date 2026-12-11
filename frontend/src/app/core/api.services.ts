import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api-url';
import {
  Category,
  CategoryInput,
  Preferences,
  Profile,
  Task,
  TaskInput,
  TaskQuery,
} from './models';

/**
 * Calls to /api/tasks. Each method returns a cold Observable: nothing is sent until someone subscribes.
 * The token and error handling are added by the interceptors, not here.
 */
@Injectable({ providedIn: 'root' })
export class TaskService {
  private readonly http = inject(HttpClient);
  private readonly url = `${inject(API_URL)}/tasks`;

  /** GET /api/tasks?q=&status=&categoryId= — the search and filter run on the backend. */
  search(query: TaskQuery): Observable<Task[]> {
    let params = new HttpParams().set('status', query.status);
    if (query.text.trim()) {
      params = params.set('q', query.text.trim());
    }
    if (query.categoryId !== null) {
      params = params.set('categoryId', query.categoryId);
    }
    return this.http.get<Task[]>(this.url, { params });
  }

  /** GET /api/tasks/:id */
  get(id: number): Observable<Task> {
    return this.http.get<Task>(`${this.url}/${id}`);
  }

  /** POST /api/tasks — answers 201 with the new task. */
  create(input: TaskInput): Observable<Task> {
    return this.http.post<Task>(this.url, input);
  }

  /** PUT /api/tasks/:id — replaces every editable field. */
  update(id: number, input: TaskInput): Observable<Task> {
    return this.http.put<Task>(`${this.url}/${id}`, input);
  }

  /** PATCH /api/tasks/:id/done — only the done state changes. */
  setDone(id: number, done: boolean): Observable<Task> {
    return this.http.patch<Task>(`${this.url}/${id}/done`, { done });
  }

  /** DELETE /api/tasks/:id — answers 204 with no body. */
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

/** Calls to /api/categories. */
@Injectable({ providedIn: 'root' })
export class CategoryService {
  private readonly http = inject(HttpClient);
  private readonly url = `${inject(API_URL)}/categories`;

  /** GET /api/categories — A-Z, each with its task count. */
  list(): Observable<Category[]> {
    return this.http.get<Category[]>(this.url);
  }

  /** POST /api/categories — 409 if the name is already used. */
  create(input: CategoryInput): Observable<Category> {
    return this.http.post<Category>(this.url, input);
  }

  /** PUT /api/categories/:id */
  update(id: number, input: CategoryInput): Observable<Category> {
    return this.http.put<Category>(`${this.url}/${id}`, input);
  }

  /** DELETE /api/categories/:id — its tasks are kept, they only lose the category. */
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

/** Calls to /api/profile. */
@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly http = inject(HttpClient);
  private readonly url = `${inject(API_URL)}/profile`;

  /** GET /api/profile */
  get(): Observable<Profile> {
    return this.http.get<Profile>(this.url);
  }

  /** PUT /api/profile/preferences — avatar, theme and text size. */
  updatePreferences(preferences: Preferences): Observable<Profile> {
    return this.http.put<Profile>(`${this.url}/preferences`, preferences);
  }

  /**
   * DELETE /api/profile — deletes the account with all its tasks and categories. The password is sent
   * in the body to confirm. A wrong password answers 400 with the message under `fieldErrors.password`.
   */
  deleteAccount(password: string): Observable<void> {
    return this.http.delete<void>(this.url, { body: { password } });
  }
}
