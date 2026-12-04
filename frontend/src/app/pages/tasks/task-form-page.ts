import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { CategoryService, TaskService } from '../../core/api.services';
import { categoryImageUrl } from '../../core/catalog';
import { ConfirmService, ToastService } from '../../core/feedback.services';
import { errorMessage, isAppError } from '../../core/http/interceptors';
import { Category, Task, TaskInput } from '../../core/models';
import { Icon } from '../../shared/icon';

/** Same limit as the backend's TaskRequest (@Size(max = 5)). */
const MAX_CATEGORIES = 5;

/**
 * New task (/tasks/new) and edit task (/tasks/:id/edit) in one form: title, description, due date,
 * done and up to 5 categories. The same rules as the backend are checked here first, so most mistakes
 * are shown next to the field without a request.
 */
@Component({
  selector: 'app-task-form-page',
  imports: [ReactiveFormsModule, RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './task-form-page.html',
  styleUrl: './task-form-page.css',
})
export class TaskFormPage implements OnInit {
  private readonly taskService = inject(TaskService);
  private readonly categoryService = inject(CategoryService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  private readonly router = inject(Router);

  /** Route parameter: present when editing (/tasks/:id/edit). */
  readonly id = input<string>();

  /** True on /tasks/:id/edit. */
  protected readonly isEdit = computed(() => this.id() !== undefined);
  protected readonly maxCategories = MAX_CATEGORIES;

  /**
   * The reactive form. `nonNullable` makes reset() go back to the initial values instead of null.
   * Categories are kept outside the form, in {@link selectedCategoryIds}.
   */
  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(120)]],
    description: ['', [Validators.maxLength(1000)]],
    dueDate: [''],
    done: [false],
  });

  protected readonly categories = signal<Category[]>([]);
  protected readonly selectedCategoryIds = signal<ReadonlySet<number>>(new Set());
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly submitted = signal(false);
  protected readonly serverError = signal<string | null>(null);
  /** Per-field messages from a 400 answer, shown under the matching field. */
  protected readonly serverFieldErrors = signal<Record<string, string>>({});
  /** For the "123 / 1000" counter under the description. */
  protected readonly descriptionLength = signal(0);

  /**
   * Loads the categories and (when editing) the task in parallel. `forkJoin` waits for both and
   * fails if either fails, so the form never opens half-filled.
   */
  ngOnInit(): void {
    const taskId = this.taskId();
    forkJoin({
      categories: this.categoryService.list(),
      task: taskId === null ? of(null) : this.taskService.get(taskId),
    }).subscribe({
      next: ({ categories, task }) => {
        this.categories.set(categories);
        if (task) {
          this.fill(task);
        }
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(errorMessage(error));
        this.loading.set(false);
      },
    });
  }

  /**
   * @returns the title's error message, or null. Shown only after the field was touched or the form
   * submitted, so a new empty form isn't covered in red. A title of only spaces counts as empty.
   */
  protected titleError(): string | null {
    const control = this.form.controls.title;
    if (this.serverFieldErrors()['title']) {
      return this.serverFieldErrors()['title'];
    }
    if (!(control.touched || this.submitted())) {
      return null;
    }
    if (control.hasError('required') || !control.value.trim()) {
      return 'Give the task a title.';
    }
    if (control.hasError('maxlength')) {
      return 'The title can be at most 120 characters.';
    }
    return null;
  }

  /** @returns an error when the description is over 1000 characters */
  protected descriptionError(): string | null {
    return this.form.controls.description.hasError('maxlength') ? 'The description can be at most 1000 characters.' : null;
  }

  /** @returns an error when the browser gave a date that isn't yyyy-MM-dd (or the server rejected it) */
  protected dueDateError(): string | null {
    const value = this.form.controls.dueDate.value;
    if (this.serverFieldErrors()['dueDate']) {
      return this.serverFieldErrors()['dueDate'];
    }
    if (value && !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return 'Enter a valid date.';
    }
    return null;
  }

  /** @returns true if the category is chosen for this task */
  protected isSelected(category: Category): boolean {
    return this.selectedCategoryIds().has(category.id);
  }

  /** @returns false once 5 categories are chosen; the others are then disabled */
  protected canSelectMore(): boolean {
    return this.selectedCategoryIds().size < MAX_CATEGORIES;
  }

  /** Chooses or un-chooses a category, never going over the limit. */
  protected toggleCategory(category: Category): void {
    this.selectedCategoryIds.update((current) => {
      const next = new Set(current);
      if (next.has(category.id)) {
        next.delete(category.id);
      } else if (next.size < MAX_CATEGORIES) {
        next.add(category.id);
      }
      return next;
    });
  }

  protected imageUrl(key: string): string {
    return categoryImageUrl(key);
  }

  /**
   * Validates, then creates or updates the task and goes back to the list.
   * On a server error the form stays open with the message and the per-field errors.
   */
  protected save(): void {
    this.submitted.set(true);
    this.serverError.set(null);
    this.serverFieldErrors.set({});
    if (this.form.invalid || this.titleError() || this.dueDateError()) {
      this.focusFirstError();
      return;
    }
    const value = this.form.getRawValue();
    const input: TaskInput = {
      title: value.title.trim(),
      description: value.description.trim() || null,
      dueDate: value.dueDate || null,
      done: value.done,
      categoryIds: [...this.selectedCategoryIds()],
    };
    const taskId = this.taskId();
    const request = taskId === null ? this.taskService.create(input) : this.taskService.update(taskId, input);
    this.saving.set(true);
    request.subscribe({
      next: (task) => {
        this.toast.success(taskId === null ? `Task “${task.title}” added.` : 'Changes saved.');
        void this.router.navigate(['/tasks']);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.serverError.set(errorMessage(error));
        if (isAppError(error)) {
          this.serverFieldErrors.set(error.fieldErrors);
        }
      },
    });
  }

  /** Edit mode only: asks for confirmation, deletes the task and goes back to the list. */
  protected async delete(): Promise<void> {
    const taskId = this.taskId();
    if (taskId === null) {
      return;
    }
    const confirmed = await this.confirm.ask({
      title: 'Delete this task?',
      message: `“${this.form.controls.title.value}” will be deleted for good.`,
      confirmLabel: 'Delete task',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    this.saving.set(true);
    this.taskService.delete(taskId).subscribe({
      next: () => {
        this.toast.success('Task deleted.');
        void this.router.navigate(['/tasks']);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.toast.error(`Couldn't delete the task. ${errorMessage(error)}`);
      },
    });
  }

  /** Updates the character counter as the user types. */
  protected onDescriptionInput(value: string): void {
    this.descriptionLength.set(value.length);
  }

  /** Puts a loaded task's values into the form (edit mode). */
  private fill(task: Task): void {
    this.form.setValue({
      title: task.title,
      description: task.description ?? '',
      dueDate: task.dueDate ?? '',
      done: task.done,
    });
    this.descriptionLength.set((task.description ?? '').length);
    this.selectedCategoryIds.set(new Set(task.categories.map((category) => category.id)));
  }

  /** @returns the id from the URL as a number, or null for a new task (or an id that isn't a number) */
  private taskId(): number | null {
    const raw = this.id();
    const parsed = Number(raw);
    return raw !== undefined && Number.isInteger(parsed) ? parsed : null;
  }

  /**
   * Moves the keyboard focus to the first field with an error, so keyboard and screen-reader users land on it.
   * setTimeout waits until the error messages have been drawn.
   */
  private focusFirstError(): void {
    setTimeout(() => document.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
  }
}
