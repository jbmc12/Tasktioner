import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CategoryService } from '../../core/api.services';
import { CATEGORY_IMAGES, categoryImageUrl } from '../../core/catalog';
import { ConfirmService, ToastService } from '../../core/feedback.services';
import { errorMessage } from '../../core/http/interceptors';
import { Category } from '../../core/models';
import { Icon } from '../../shared/icon';

/**
 * Categories page: list with task counts, and one form that either adds a new category
 * or edits the selected one.
 */
@Component({
  selector: 'app-categories-page',
  imports: [ReactiveFormsModule, RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './categories-page.html',
  styleUrl: './categories-page.css',
})
export class CategoriesPage implements OnInit {
  private readonly categoryService = inject(CategoryService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);

  protected readonly images = CATEGORY_IMAGES;
  protected readonly categories = signal<Category[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  /** null = adding a new category; a number = editing that category */
  protected readonly editingId = signal<number | null>(null);
  protected readonly saving = signal(false);
  protected readonly submitted = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(40)]],
    image: ['study', [Validators.required]],
  });

  /** Loads the categories when the page opens. */
  ngOnInit(): void {
    this.load();
  }

  /** Loads (or reloads after an error) the user's categories. */
  protected load(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.categoryService.list().subscribe({
      next: (categories) => {
        this.categories.set(categories);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(errorMessage(error));
        this.loading.set(false);
      },
    });
  }

  /** @returns the name's error message, or null. A name of only spaces counts as empty */
  protected nameError(): string | null {
    const control = this.form.controls.name;
    if (!(control.touched || this.submitted())) {
      return null;
    }
    if (!control.value.trim()) {
      return 'Give the category a name.';
    }
    if (control.hasError('maxlength')) {
      return 'The name can be at most 40 characters.';
    }
    return null;
  }

  /** Fills the form with a category to edit it, and moves the focus to the name field. */
  protected startEdit(category: Category): void {
    this.editingId.set(category.id);
    this.form.setValue({ name: category.name, image: category.image });
    this.formError.set(null);
    this.submitted.set(false);
    setTimeout(() => document.getElementById('category-name')?.focus());
  }

  /** Leaves edit mode; the form goes back to adding a new category. */
  protected cancelEdit(): void {
    this.editingId.set(null);
    this.resetForm();
  }

  /**
   * Creates or updates the category, then updates the list locally with the server's answer
   * (no reload needed) and keeps it sorted A-Z like the backend.
   */
  protected save(): void {
    this.submitted.set(true);
    this.formError.set(null);
    if (this.nameError()) {
      document.getElementById('category-name')?.focus();
      return;
    }
    const input = { name: this.form.controls.name.value.trim(), image: this.form.controls.image.value };
    const editingId = this.editingId();
    const request =
      editingId === null ? this.categoryService.create(input) : this.categoryService.update(editingId, input);
    this.saving.set(true);
    request.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.categories.update((list) =>
          (editingId === null ? [...list, saved] : list.map((item) => (item.id === saved.id ? saved : item))).sort((a, b) =>
            a.name.localeCompare(b.name),
          ),
        );
        this.toast.success(editingId === null ? `Category “${saved.name}” created.` : 'Category updated.');
        this.editingId.set(null);
        this.resetForm();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.formError.set(errorMessage(error));
      },
    });
  }

  /** Asks for confirmation (saying how many tasks are affected), then deletes the category. */
  protected async remove(category: Category): Promise<void> {
    const taskWord = category.taskCount === 1 ? 'task keeps' : 'tasks keep';
    const confirmed = await this.confirm.ask({
      title: `Delete “${category.name}”?`,
      message:
        category.taskCount > 0
          ? `Its ${category.taskCount} ${taskWord} existing, they just won't be in this category any more.`
          : 'This category has no tasks.',
      confirmLabel: 'Delete category',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    this.categoryService.delete(category.id).subscribe({
      next: () => {
        this.categories.update((list) => list.filter((item) => item.id !== category.id));
        if (this.editingId() === category.id) {
          this.cancelEdit();
        }
        this.toast.success('Category deleted.');
      },
      error: (error: unknown) => this.toast.error(`Couldn't delete the category. ${errorMessage(error)}`),
    });
  }

  protected imageUrl(key: string): string {
    return categoryImageUrl(key);
  }

  /** Back to an empty "new category" form. */
  private resetForm(): void {
    this.form.reset({ name: '', image: 'study' });
    this.submitted.set(false);
    this.formError.set(null);
  }
}
