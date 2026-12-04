import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { CategoryService, TaskService } from '../../core/api.services';
import { categoryImageUrl } from '../../core/catalog';
import { daysFromToday, dueLabel } from '../../core/dates';
import { errorMessage } from '../../core/http/interceptors';
import { Category, Task } from '../../core/models';
import { Icon } from '../../shared/icon';

/**
 * One bar of the "tasks per category" chart.
 *
 * @property percentOfMax the bar's length compared with the biggest category (that one is 100)
 */
interface CategoryBar {
  category: Category;
  done: number;
  pending: number;
  percentOfMax: number;
}

/** Progress at a glance: totals, completion, tasks per category, what's due this week. */
@Component({
  selector: 'app-overview-page',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './overview-page.html',
  styleUrl: './overview-page.css',
})
export class OverviewPage implements OnInit {
  private readonly taskService = inject(TaskService);
  private readonly categoryService = inject(CategoryService);

  protected readonly tasks = signal<Task[]>([]);
  protected readonly categories = signal<Category[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  protected readonly total = computed(() => this.tasks().length);
  protected readonly doneCount = computed(() => this.tasks().filter((task) => task.done).length);
  protected readonly overdueCount = computed(() => this.tasks().filter((task) => task.overdue).length);
  protected readonly pendingCount = computed(() => this.total() - this.doneCount());
  /** Percentage of tasks done, rounded (0 when there are no tasks). */
  protected readonly completion = computed(() =>
    this.total() === 0 ? 0 : Math.round((this.doneCount() / this.total()) * 100),
  );

  /**
   * Done and pending tasks per category, biggest first. A task in two categories counts in both
   * (that is what the many-to-many means).
   */
  protected readonly bars = computed<CategoryBar[]>(() => {
    const rows = this.categories().map((category) => {
      const inCategory = this.tasks().filter((task) => task.categories.some((item) => item.id === category.id));
      const done = inCategory.filter((task) => task.done).length;
      return { category, done, pending: inCategory.length - done, percentOfMax: 0 };
    });
    const max = Math.max(1, ...rows.map((row) => row.done + row.pending));
    return rows
      .map((row) => ({ ...row, percentOfMax: Math.round(((row.done + row.pending) / max) * 100) }))
      .sort((a, b) => b.done + b.pending - (a.done + a.pending));
  });

  /** Pending tasks due from today to 7 days ahead, soonest first. */
  protected readonly dueThisWeek = computed(() =>
    this.tasks()
      .filter((task) => !task.done && task.dueDate !== null)
      .filter((task) => {
        const days = daysFromToday(task.dueDate!);
        return days >= 0 && days <= 7;
      })
      .sort((a, b) => a.dueDate!.localeCompare(b.dueDate!)),
  );

  ngOnInit(): void {
    this.load();
  }

  /** Loads all tasks and categories in parallel; every number on the page is calculated from them. */
  protected load(): void {
    this.loading.set(true);
    this.loadError.set(null);
    forkJoin({
      tasks: this.taskService.search({ text: '', status: 'ALL', categoryId: null }),
      categories: this.categoryService.list(),
    }).subscribe({
      next: ({ tasks, categories }) => {
        this.tasks.set(tasks);
        this.categories.set(categories);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(errorMessage(error));
        this.loading.set(false);
      },
    });
  }

  protected imageUrl(key: string): string {
    return categoryImageUrl(key);
  }

  protected due(task: Task): string {
    return dueLabel(task.dueDate, task.done, task.overdue);
  }

  /** @returns the width (%) of the done or pending part of a bar, so both parts add up to the bar's length */
  protected share(part: number, row: CategoryBar): number {
    const total = row.done + row.pending;
    return total === 0 ? 0 : (part / total) * row.percentOfMax;
  }
}
