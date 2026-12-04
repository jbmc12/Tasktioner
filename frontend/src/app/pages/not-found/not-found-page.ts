import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Icon } from '../../shared/icon';

/** Shown for any URL that doesn't match a route ("Error no ruta"). */
@Component({
  selector: 'app-not-found-page',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page page-narrow">
      <div class="empty-state">
        <app-icon name="alert" [size]="48" [strokeWidth]="1.5" />
        <h1>Page not found</h1>
        <p>
          There is nothing at <code>{{ url }}</code>.<br />
          The link may be old or mistyped.
        </p>
        <div class="row">
          <a [routerLink]="auth.isSignedIn() ? '/tasks' : '/login'" class="btn btn-primary">Go to {{ auth.isSignedIn() ? 'my tasks' : 'sign in' }}</a>
          <a routerLink="/help" class="btn btn-secondary">Open help</a>
        </div>
      </div>
    </div>
  `,
})
export class NotFoundPage {
  protected readonly auth = inject(AuthService);
  /** The address that didn't match, shown on the page. */
  protected readonly url = inject(Router).url;
}
