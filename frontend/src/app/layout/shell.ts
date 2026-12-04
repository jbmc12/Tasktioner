import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth/auth.service';
import { avatarUrl } from '../core/catalog';
import { ProfileService } from '../core/api.services';
import { PreferencesService } from '../core/preferences.service';
import { ToastService } from '../core/feedback.services';
import { Icon } from '../shared/icon';

/** One link of the main navigation. */
interface NavItem {
  path: string;
  label: string;
  icon: string;
}

/**
 * App frame around every page: top bar + menu on desktop, bottom tab bar on phones, offline banner,
 * and a quick light/dark switch. The page itself is drawn in its `<router-outlet>`.
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './shell.html',
})
export class Shell {
  protected readonly auth = inject(AuthService);
  protected readonly preferences = inject(PreferencesService);
  private readonly profileService = inject(ProfileService);
  private readonly toast = inject(ToastService);

  /** False while the browser is offline; shows the "You're offline" banner. */
  protected readonly online = signal(navigator.onLine);
  protected readonly avatar = computed(() => avatarUrl(this.auth.user()?.avatar));
  protected readonly isDark = computed(() => this.preferences.resolvedTheme() === 'DARK');

  /** Guests only see Sign in and Help; signed-in users get the full menu. */
  protected readonly navItems = computed<NavItem[]>(() =>
    this.auth.isSignedIn()
      ? [
          { path: '/tasks', label: 'Tasks', icon: 'tasks' },
          { path: '/categories', label: 'Categories', icon: 'tag' },
          { path: '/overview', label: 'Overview', icon: 'chart' },
          { path: '/help', label: 'Help', icon: 'help' },
        ]
      : [
          { path: '/login', label: 'Sign in', icon: 'user' },
          { path: '/help', label: 'Help', icon: 'help' },
        ],
  );

  /** Listens to the browser's online / offline events, and stops listening when the shell is destroyed. */
  constructor() {
    const goOnline = () => this.online.set(true);
    const goOffline = () => this.online.set(false);
    window.addEventListener('online', goOnline);
    window.addEventListener('offline', goOffline);
    inject(DestroyRef).onDestroy(() => {
      window.removeEventListener('online', goOnline);
      window.removeEventListener('offline', goOffline);
    });
  }

  /**
   * Quick light/dark switch. Applied at once; signed-in users also keep the choice in their profile
   * (if saving fails, it still applies on this device).
   */
  protected toggleTheme(): void {
    const theme = this.isDark() ? 'LIGHT' : 'DARK';
    this.preferences.preview({ theme, fontSize: this.preferences.fontSize() });
    const user = this.auth.user();
    if (!user) {
      return;
    }
    this.profileService.updatePreferences({ avatar: user.avatar, theme, fontSize: user.fontSize }).subscribe({
      next: (profile) => this.auth.updateUser(profile),
      error: () => this.toast.info('Theme changed on this device only. It will sync when the server is reachable.'),
    });
  }
}
