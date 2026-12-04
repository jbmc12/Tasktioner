import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { PreferencesService } from './core/preferences.service';
import { ConfirmDialog, Toasts } from './shared/global-feedback';

/**
 * Root component. Every page is drawn inside `<router-outlet>`; toasts and the confirm dialog
 * live here so any page can use them through their services.
 */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Toasts, ConfirmDialog],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <router-outlet />
    <app-toasts />
    <app-confirm-dialog />
  `,
})
export class App {
  constructor() {
    // Applies theme + font size before the first page renders
    inject(PreferencesService);
  }
}
