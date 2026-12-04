import { DOCUMENT } from '@angular/common';
import { effect, inject, Injectable, signal } from '@angular/core';
import { AuthService } from './auth/auth.service';
import { FontSize, Preferences, Theme } from './models';
import { readJson, writeJson } from './storage';

// Also saved locally so the right theme shows before signing in (and on the sign-in page)
const LOCAL_KEY = 'tasktioner.display';

interface DisplaySettings {
  theme: Theme;
  fontSize: FontSize;
}

/**
 * Applies the user's display preferences (theme + font size) to <html>.
 * Signed-in users get the values saved in their profile; guests get the last ones used on this device.
 */
@Injectable({ providedIn: 'root' })
export class PreferencesService {
  private readonly document = inject(DOCUMENT);
  private readonly auth = inject(AuthService);
  private readonly systemDark = this.document.defaultView?.matchMedia('(prefers-color-scheme: dark)');

  /** The chosen theme (may be SYSTEM). */
  readonly theme = signal<Theme>('SYSTEM');
  /** The chosen text size. */
  readonly fontSize = signal<FontSize>('MEDIUM');
  /** The theme actually shown, after resolving SYSTEM. */
  readonly resolvedTheme = signal<'LIGHT' | 'DARK'>('DARK');

  constructor() {
    const stored = readJson<DisplaySettings>(LOCAL_KEY);
    if (stored) {
      this.theme.set(stored.theme);
      this.fontSize.set(stored.fontSize);
    }

    // When a user signs in, their saved preferences win.
    effect(() => {
      const user = this.auth.user();
      if (user) {
        this.theme.set(user.theme);
        this.fontSize.set(user.fontSize);
      }
    });

    effect(() => this.apply(this.theme(), this.fontSize()));
    this.systemDark?.addEventListener('change', () => this.apply(this.theme(), this.fontSize()));
  }

  /**
   * Shows a theme and text size straight away, before they are saved (the profile page uses this so
   * the user sees the change while choosing).
   */
  preview(preferences: Pick<Preferences, 'theme' | 'fontSize'>): void {
    this.theme.set(preferences.theme);
    this.fontSize.set(preferences.fontSize);
  }

  /**
   * Writes the preferences to `<html data-theme="..." data-font-size="...">`; the CSS in src/styles/tokens.css
   * reacts to those attributes. Also updates the browser bar colour and remembers the choice on this device.
   */
  private apply(theme: Theme, fontSize: FontSize): void {
    const resolved = theme === 'SYSTEM' ? (this.systemDark?.matches === false ? 'LIGHT' : 'DARK') : theme;
    this.resolvedTheme.set(resolved);
    const root = this.document.documentElement;
    root.dataset['theme'] = resolved.toLowerCase();
    root.dataset['fontSize'] = fontSize;
    this.document
      .querySelector('meta[name="theme-color"]')
      ?.setAttribute('content', resolved === 'DARK' ? '#111113' : '#f6f5fa');
    writeJson(LOCAL_KEY, { theme, fontSize } satisfies DisplaySettings);
  }
}
