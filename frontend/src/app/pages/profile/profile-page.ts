import {
  ChangeDetectionStrategy,
  Component,
  Injector,
  OnDestroy,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ProfileService } from '../../core/api.services';
import { AuthService } from '../../core/auth/auth.service';
import { AVATARS, avatarUrl } from '../../core/catalog';
import { ConfirmService, ToastService } from '../../core/feedback.services';
import { errorMessage, isAppError } from '../../core/http/interceptors';
import { FontSize, Theme } from '../../core/models';
import { PreferencesService } from '../../core/preferences.service';
import { Icon } from '../../shared/icon';

/**
 * Profile + preferences saved per user: avatar, theme and font size.
 * Changes preview live; leaving without saving puts the saved ones back.
 */
@Component({
  selector: 'app-profile-page',
  imports: [ReactiveFormsModule, RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './profile-page.html',
  styleUrl: './profile-page.css',
})
export class ProfilePage implements OnDestroy {
  private readonly auth = inject(AuthService);
  private readonly profileService = inject(ProfileService);
  private readonly preferences = inject(PreferencesService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  private readonly injector = inject(Injector);

  protected readonly avatars = AVATARS;
  protected readonly themes: { value: Theme; label: string }[] = [
    { value: 'SYSTEM', label: 'Same as device' },
    { value: 'LIGHT', label: 'Light' },
    { value: 'DARK', label: 'Dark' },
  ];
  protected readonly fontSizes: { value: FontSize; label: string }[] = [
    { value: 'SMALL', label: 'Small' },
    { value: 'MEDIUM', label: 'Medium' },
    { value: 'LARGE', label: 'Large' },
  ];

  protected readonly user = this.auth.user;
  protected readonly saving = signal(false);
  /** True right after saving (shows "Saved"), false again after any change. */
  protected readonly saved = signal(false);

  /** True once "Delete my accountâ€¦" was pressed: shows the password field. */
  protected readonly deleteOpen = signal(false);
  /** True while the delete request runs. */
  protected readonly deleting = signal(false);
  /** Message under the password field (empty or wrong password), or null. */
  protected readonly deleteError = signal<string | null>(null);
  protected readonly deletePassword = inject(FormBuilder).nonNullable.control('');

  protected readonly form = inject(FormBuilder).nonNullable.group({
    avatar: [this.user()?.avatar ?? 'fox'],
    theme: [this.user()?.theme ?? ('SYSTEM' as Theme)],
    fontSize: [this.user()?.fontSize ?? ('MEDIUM' as FontSize)],
  });

  // The form's value isn't a signal, so the chosen avatar is copied here to drive the preview
  private readonly selectedAvatar = signal(this.form.controls.avatar.value);
  protected readonly avatarPreview = computed(() => avatarUrl(this.selectedAvatar()));
  /** e.g. "November 2026", from the profile's creation date. */
  protected readonly memberSince = computed(() => {
    const createdAt = this.user()?.createdAt;
    return createdAt
      ? new Date(createdAt).toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })
      : '';
  });

  constructor() {
    // Live preview: theme and font size change as soon as they are picked.
    this.form.valueChanges.pipe(takeUntilDestroyed()).subscribe((value) => {
      this.saved.set(false);
      this.selectedAvatar.set(value.avatar ?? 'fox');
      this.preferences.preview({
        theme: value.theme ?? 'SYSTEM',
        fontSize: value.fontSize ?? 'MEDIUM',
      });
    });
    // Refresh from the server in case preferences were changed on another device.
    this.profileService
      .get()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (profile) => {
          this.auth.updateUser(profile);
          // emitEvent: false = don't trigger the live preview subscription for this programmatic change
          this.form.setValue(
            { avatar: profile.avatar, theme: profile.theme, fontSize: profile.fontSize },
            { emitEvent: false },
          );
          this.selectedAvatar.set(profile.avatar);
          this.saved.set(false);
        },
        error: () => {
          // Offline: keep showing the stored profile.
        },
      });
  }

  /** Saves the three preferences to the account (PUT /api/profile/preferences). */
  protected save(): void {
    this.saving.set(true);
    this.profileService.updatePreferences(this.form.getRawValue()).subscribe({
      next: (profile) => {
        this.auth.updateUser(profile);
        this.saving.set(false);
        this.saved.set(true);
        this.toast.success('Preferences saved to your account.');
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.toast.error(`Couldn't save your preferences. ${errorMessage(error)}`);
      },
    });
  }

  /** Asks for confirmation, then signs out. */
  protected async signOut(): Promise<void> {
    const confirmed = await this.confirm.ask({
      title: 'Sign out?',
      message: 'You will need your username and password to come back.',
      confirmLabel: 'Sign out',
    });
    if (confirmed) {
      this.auth.logout();
    }
  }

  /**
   * Shows the password field of the "Delete account" section and moves the focus to it.
   * The field only exists after Angular redraws the page, so the focus waits for afterNextRender.
   */
  protected openDelete(): void {
    this.deleteOpen.set(true);
    afterNextRender(() => document.getElementById('delete-password')?.focus(), {
      injector: this.injector,
    });
  }

  /** Closes the "Delete account" section without deleting anything. */
  protected cancelDelete(): void {
    this.deleteOpen.set(false);
    this.deletePassword.reset();
    this.deleteError.set(null);
  }

  /**
   * Deletes the account, after the password and one last confirmation.
   * On success the session is cleared and the sign-in page says the account was deleted.
   * A wrong password is shown under the field; any other error as a toast.
   */
  protected async deleteAccount(): Promise<void> {
    const password = this.deletePassword.value;
    if (!password) {
      this.deleteError.set('Enter your password to confirm.');
      document.getElementById('delete-password')?.focus();
      return;
    }
    const confirmed = await this.confirm.ask({
      title: 'Delete your account?',
      message:
        'Your account, all your tasks and all your categories will be deleted for good. This cannot be undone.',
      confirmLabel: 'Delete account',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    this.deleting.set(true);
    this.deleteError.set(null);
    this.profileService.deleteAccount(password).subscribe({
      next: () => {
        this.deleting.set(false);
        this.auth.logout('deleted');
      },
      error: (error: unknown) => {
        this.deleting.set(false);
        const fieldMessage = isAppError(error) ? error.fieldErrors['password'] : undefined;
        if (fieldMessage) {
          this.deleteError.set(fieldMessage);
          document.getElementById('delete-password')?.focus();
        } else {
          this.toast.error(`Couldn't delete your account. ${errorMessage(error)}`);
        }
      },
    });
  }

  protected avatarImage(key: string): string {
    return avatarUrl(key);
  }

  /** Leaving without saving: go back to the preferences stored in the account. */
  ngOnDestroy(): void {
    const user = this.auth.user();
    if (user) {
      this.preferences.preview({ theme: user.theme, fontSize: user.fontSize });
    }
  }
}
