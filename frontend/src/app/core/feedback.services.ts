import { Injectable, signal } from '@angular/core';

/** Toast style: green success, red error or neutral info. */
export type ToastKind = 'success' | 'error' | 'info';

/** One message on screen. `id` lets the list remove the right one. */
export interface Toast {
  id: number;
  kind: ToastKind;
  message: string;
}

/** Short messages at the bottom of the screen ("Task saved", "Couldn't delete…"). */
@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 1;
  readonly toasts = signal<Toast[]>([]);

  success(message: string): void {
    this.show('success', message);
  }

  /** Errors stay longer (7 s) so there is time to read them. */
  error(message: string): void {
    this.show('error', message, 7000);
  }

  info(message: string): void {
    this.show('info', message);
  }

  /** Removes a toast (its close button, or automatically after its time). */
  dismiss(id: number): void {
    this.toasts.update((list) => list.filter((toast) => toast.id !== id));
  }

  private show(kind: ToastKind, message: string, durationMs = 4000): void {
    const toast: Toast = { id: this.nextId++, kind, message };
    // Keep at most 3 on screen: the 2 newest old ones plus this one
    this.toasts.update((list) => [...list.slice(-2), toast]);
    setTimeout(() => this.dismiss(toast.id), durationMs);
  }
}

/**
 * What the confirm dialog shows.
 *
 * @property confirmLabel say the action ("Delete task"), not just "OK"
 * @property danger paints the confirm button red
 */
export interface ConfirmRequest {
  title: string;
  message: string;
  confirmLabel: string;
  danger?: boolean;
}

/** A shown dialog plus the function that answers the waiting `ask()` call. */
interface PendingConfirm extends ConfirmRequest {
  resolve: (confirmed: boolean) => void;
}

/** "Are you sure?" dialog before destructive actions. Usage: if (await confirm.ask({...})) {...} */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  readonly pending = signal<PendingConfirm | null>(null);

  /**
   * Opens the dialog and waits for the answer.
   * Opening a new dialog answers "no" to any dialog that was still open.
   *
   * @returns true if the user confirmed
   */
  ask(request: ConfirmRequest): Promise<boolean> {
    this.pending()?.resolve(false);
    return new Promise((resolve) => this.pending.set({ ...request, resolve }));
  }

  /** Called by the dialog's buttons (and by Escape, which answers false). */
  answer(confirmed: boolean): void {
    const current = this.pending();
    this.pending.set(null);
    current?.resolve(confirmed);
  }
}
