import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { errorMessage } from '../../core/http/interceptors';
import { Icon } from '../../shared/icon';

/**
 * Sign-in page. After signing in the user goes back to the page they wanted (`?returnUrl=`)
 * or to their tasks.
 */
@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './login-page.html',
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /**
   * Query params, received as inputs thanks to `withComponentInputBinding()`:
   * ?reason=expired after a 401, ?returnUrl=/tasks/3/edit from the guard.
   */
  readonly reason = input<string>();
  readonly returnUrl = input<string>();

  protected readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]],
  });

  protected readonly submitting = signal(false);
  protected readonly submitted = signal(false);
  protected readonly serverError = signal<string | null>(null);
  protected readonly showPassword = signal(false);
  /** True after an automatic sign-out; the page explains why. */
  protected readonly sessionExpired = computed(() => this.reason() === 'expired');
  /** True right after deleting the account; the page confirms it. */
  protected readonly accountDeleted = computed(() => this.reason() === 'deleted');

  /** @returns true when the field is empty and should show its error (after touching it or submitting) */
  protected invalid(field: 'username' | 'password'): boolean {
    const control = this.form.controls[field];
    return control.invalid && (control.touched || this.submitted());
  }

  /** Validates, signs in, then navigates. On failure the server's message is shown above the form. */
  protected submit(): void {
    this.submitted.set(true);
    this.serverError.set(null);
    if (this.form.invalid) {
      return;
    }
    this.submitting.set(true);
    const { username, password } = this.form.getRawValue();
    this.auth.login(username, password).subscribe({
      next: () => void this.router.navigateByUrl(this.safeReturnUrl()),
      error: (error: unknown) => {
        this.submitting.set(false);
        this.serverError.set(errorMessage(error));
      },
    });
  }

  /**
   * Only accepts paths inside this app ("/tasks..."). "//evil.example" would be read by the browser as
   * another site, so it is refused too: a link to the sign-in page can't send users elsewhere (open redirect).
   */
  private safeReturnUrl(): string {
    const url = this.returnUrl();
    return url && url.startsWith('/') && !url.startsWith('//') ? url : '/tasks';
  }
}
