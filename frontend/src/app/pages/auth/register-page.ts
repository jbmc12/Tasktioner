import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ToastService } from '../../core/feedback.services';
import { isAppError } from '../../core/http/interceptors';
import { Icon } from '../../shared/icon';

/** The form's field names. */
type Field = 'username' | 'email' | 'password' | 'confirmPassword';

/**
 * Form-level validator: the two password fields must be equal.
 * It runs on the whole group because it compares two fields.
 *
 * @returns `{ mismatch: true }` when they differ, otherwise null
 */
function passwordsMatch(group: AbstractControl): ValidationErrors | null {
  const password = group.get('password')?.value;
  const confirm = group.get('confirmPassword')?.value;
  return password && confirm && password !== confirm ? { mismatch: true } : null;
}

/**
 * Create-account page. The validators copy the backend's RegisterRequest rules, so most
 * mistakes are shown next to the field without a request. The user is signed in straight away.
 */
@Component({
  selector: 'app-register-page',
  imports: [ReactiveFormsModule, RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './register-page.html',
})
export class RegisterPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);

  protected readonly form = inject(FormBuilder).nonNullable.group(
    {
      username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50), Validators.pattern(/^[A-Za-z0-9_.-]+$/)]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(120)]],
      password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
      confirmPassword: ['', [Validators.required]],
    },
    { validators: passwordsMatch },
  );

  protected readonly submitting = signal(false);
  protected readonly submitted = signal(false);
  protected readonly serverError = signal<string | null>(null);
  /** Per-field messages from the server (400 validation, or 409 when the username/email is taken). */
  protected readonly serverFieldErrors = signal<Partial<Record<Field, string>>>({});

  /**
   * First problem with a field, in plain words, or null.
   * A server message for the field wins; local errors only show after touching the field or submitting.
   */
  protected error(field: Field): string | null {
    const control = this.form.controls[field];
    const server = this.serverFieldErrors()[field];
    if (server) {
      return server;
    }
    const visible = control.touched || this.submitted();
    if (!visible) {
      return null;
    }
    const errors = control.errors ?? {};
    if (errors['required']) {
      return {
        username: 'Choose a username.',
        email: 'Enter your email address.',
        password: 'Choose a password.',
        confirmPassword: 'Repeat your password.',
      }[field];
    }
    if (errors['minlength']) {
      return field === 'password' ? 'Use at least 8 characters.' : 'Use at least 3 characters.';
    }
    if (errors['maxlength']) {
      return 'That is too long.';
    }
    if (errors['pattern']) {
      return 'Use only letters, numbers, dots, dashes and underscores.';
    }
    if (errors['email']) {
      return 'Enter a valid email, like name@example.com.';
    }
    if (field === 'confirmPassword' && this.form.hasError('mismatch')) {
      return "The passwords don't match.";
    }
    return null;
  }

  /** Validates, then creates the account, shows a welcome message and opens the tasks. */
  protected submit(): void {
    this.submitted.set(true);
    this.serverError.set(null);
    this.serverFieldErrors.set({});
    if (this.form.invalid) {
      return;
    }
    this.submitting.set(true);
    const { username, email, password } = this.form.getRawValue();
    this.auth.register(username, email, password).subscribe({
      next: (user) => {
        this.toast.success(`Welcome, ${user.username}! Your account is ready.`);
        void this.router.navigate(['/tasks']);
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        if (!isAppError(error)) {
          this.serverError.set('Something unexpected happened. Please try again.');
          return;
        }
        if (error.status === 409) {
          // Account already exists: point at the field that clashes
          const field: Field = error.message.toLowerCase().includes('email') ? 'email' : 'username';
          this.serverFieldErrors.set({ [field]: error.message });
        }
        this.serverError.set(error.message);
        this.serverFieldErrors.update((current) => ({ ...current, ...error.fieldErrors }));
      },
    });
  }

  /** Typing in a field removes the server's message for that field. */
  protected clearServerError(field: Field): void {
    if (this.serverFieldErrors()[field]) {
      this.serverFieldErrors.update((current) => ({ ...current, [field]: undefined }));
    }
  }
}
