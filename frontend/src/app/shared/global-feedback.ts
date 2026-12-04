import { ChangeDetectionStrategy, Component, ElementRef, effect, inject, viewChild } from '@angular/core';
import { ConfirmService, ToastService } from '../core/feedback.services';
import { Icon } from './icon';

/** Toasts: errors are announced immediately (role=alert), the rest politely (role=status). */
@Component({
  selector: 'app-toasts',
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="toasts" role="status" aria-live="polite">
      @for (toast of toastService.toasts(); track toast.id) {
        <div class="toast" [attr.role]="toast.kind === 'error' ? 'alert' : null">
          <app-icon [name]="toast.kind === 'error' ? 'alert' : toast.kind === 'success' ? 'check' : 'info'" />
          <p>{{ toast.message }}</p>
          <button type="button" class="icon-btn" aria-label="Dismiss message" (click)="toastService.dismiss(toast.id)">
            <app-icon name="close" [size]="18" />
          </button>
        </div>
      }
    </div>
  `,
})
export class Toasts {
  protected readonly toastService = inject(ToastService);
}

/** One modal confirmation dialog for the whole app, driven by ConfirmService. */
@Component({
  selector: 'app-confirm-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <dialog #dialog class="dialog" aria-labelledby="confirm-title" aria-describedby="confirm-message" (cancel)="confirm.answer(false)">
      @if (confirm.pending(); as request) {
        <h2 id="confirm-title">{{ request.title }}</h2>
        <p id="confirm-message">{{ request.message }}</p>
        <div class="form-actions">
          <button type="button" class="btn btn-secondary" (click)="confirm.answer(false)">Cancel</button>
          <button type="button" class="btn" [class.btn-danger-solid]="request.danger" [class.btn-primary]="!request.danger" (click)="confirm.answer(true)">
            {{ request.confirmLabel }}
          </button>
        </div>
      }
    </dialog>
  `,
})
export class ConfirmDialog {
  protected readonly confirm = inject(ConfirmService);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const element = this.dialog().nativeElement;
      if (this.confirm.pending() && !element.open) {
        element.showModal();
      } else if (!this.confirm.pending() && element.open) {
        element.close();
      }
    });
  }
}
