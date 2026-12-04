import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Location } from '@angular/common';
import { HttpParams } from '@angular/common/http';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { catchError, debounceTime, distinctUntilChanged, map, of, switchMap, tap } from 'rxjs';
import { CategoryService, TaskService } from '../../core/api.services';
import { categoryImageUrl } from '../../core/catalog';
import { dueLabel, longToday } from '../../core/dates';
import { ConfirmService, ToastService } from '../../core/feedback.services';
import { errorMessage } from '../../core/http/interceptors';
import { Category, Task, TaskQuery, TaskStatus } from '../../core/models';
import { Icon } from '../../shared/icon';
import { downloadCalendar } from './calendar-export';

/** Longer than any title can be, so such a search can't match and isn't sent. */
const MAX_SEARCH_LENGTH = 120;

/** The status filter buttons, in display order. */
const STATUS_OPTIONS: { value: TaskStatus; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'OVERDUE', label: 'Overdue' },
  { value: 'DONE', label: 'Done' },
];

/** The list always remembers which search produced it, so the summary can never describe a different one. */
type LoadState =
  | { kind: 'loading' }
  | { kind: 'loaded'; tasks: Task[]; query: TaskQuery }
  | { kind: 'error'; message: string };

/**
 * Home page: search by title, status and category filters, the task list, and export to calendar.
 * Searching and filtering happen on the backend; this page only sends the filters and shows the result.
 */
@Component({
  selector: 'app-tasks-page',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './tasks-page.html',
  styleUrl: './tasks-page.css',
})
export class TasksPage {
  private readonly taskService = inject(TaskService);
  private readonly categoryService = inject(CategoryService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  private readonly router = inject(Router);
  private readonly location = inject(Location);

  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');

  protected readonly statusOptions = STATUS_OPTIONS;
  protected readonly today = longToday();
  protected readonly maxSearchLength = MAX_SEARCH_LENGTH;

  // Filters (kept in the URL so a search can be bookmarked or shared)
  protected readonly text = signal('');
  protected readonly status = signal<TaskStatus>('ALL');
  protected readonly categoryId = signal<number | null>(null);
  // Bumping this number repeats the current search (retry) without changing any filter
  private readonly reloadCount = signal(0);

  protected readonly categories = signal<Category[]>([]);
  /** The list's state: loading, loaded (with the query that produced it) or error. */
  protected readonly state = signal<LoadState>({ kind: 'loading' });
  /** Tasks whose description is expanded. A new Set each time, so the signal sees the change. */
  protected readonly expandedIds = signal<ReadonlySet<number>>(new Set());
  /** Tasks with a request running; their buttons are disabled meanwhile. */
  protected readonly busyTaskIds = signal<ReadonlySet<number>>(new Set());

  protected readonly searchTooLong = computed(() => this.text().length > MAX_SEARCH_LENGTH);
  /** True when any filter is set; shows "Clear filters". */
  protected readonly hasFilters = computed(
    () => this.text().trim() !== '' || this.status() !== 'ALL' || this.categoryId() !== null,
  );
  /** The loaded tasks, or an empty list while loading or after an error. */
  protected readonly tasks = computed(() => {
    const current = this.state();
    return current.kind === 'loaded' ? current.tasks : [];
  });
  protected readonly loadError = computed(() => {
    const current = this.state();
    return current.kind === 'error' ? current.message : '';
  });
  /** How many tasks in the current list are overdue (shown as a warning above the list). */
  protected readonly overdueCount = computed(
    () => this.tasks().filter((task) => task.overdue).length,
  );

  /** The sentence above the list that tells the user what the search found. */
  protected readonly summary = computed(() => {
    const current = this.state();
    if (current.kind !== 'loaded') {
      return '';
    }
    const { query } = current;
    const filtered =
      query.text.trim() !== '' || query.status !== 'ALL' || query.categoryId !== null;
    const count = current.tasks.length;
    const noun = count === 1 ? (filtered ? 'result' : 'task') : filtered ? 'results' : 'tasks';
    const parts = [`${count} ${noun}`];
    const text = query.text.trim();
    if (text) {
      parts.push(`for “${text}”`);
    }
    if (query.status !== 'ALL') {
      parts.push(`in ${STATUS_OPTIONS.find((option) => option.value === query.status)?.label}`);
    }
    const category = this.categories().find((item) => item.id === query.categoryId);
    if (category) {
      parts.push(`· ${category.name}`);
    }
    return parts.join(' ');
  });

  /**
   * Reads the filters from the URL (so a bookmarked or shared search opens as it was saved), loads the
   * categories for the filter menu, and starts the search pipeline:
   * filters change → wait 250 ms of quiet → skip if nothing changed → write them to the URL →
   * search on the backend. `switchMap` cancels a request still running when a newer one starts, so an
   * old answer can never overwrite a newer one.
   */
  constructor() {
    const params = inject(ActivatedRoute).snapshot.queryParamMap;
    this.text.set(params.get('q') ?? '');
    const status = params.get('status') as TaskStatus | null;
    this.status.set(STATUS_OPTIONS.some((option) => option.value === status) ? status! : 'ALL');
    const category = Number(params.get('category'));
    this.categoryId.set(Number.isInteger(category) && category > 0 ? category : null);

    this.categoryService
      .list()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (categories) => this.categories.set(categories),
        error: () => this.categories.set([]),
      });

    // Every change of a filter runs a new search on the backend (the previous one is cancelled).
    const query = computed(() => ({
      query: {
        text: this.text(),
        status: this.status(),
        categoryId: this.categoryId(),
      } satisfies TaskQuery,
      reload: this.reloadCount(),
    }));
    toObservable(query)
      .pipe(
        // One search when the user stops typing, not one per letter
        debounceTime(250),
        // Comparing as JSON: the query is a new object every time, even with equal values
        distinctUntilChanged((a, b) => JSON.stringify(a) === JSON.stringify(b)),
        tap(({ query: current }) => this.syncUrl(current)),
        switchMap(({ query: current }) => {
          if (current.text.length > MAX_SEARCH_LENGTH) {
            return of<LoadState>({ kind: 'loaded', tasks: [], query: current });
          }
          this.state.set({ kind: 'loading' });
          return this.taskService.search(current).pipe(
            map((tasks): LoadState => ({ kind: 'loaded', tasks, query: current })),
            catchError((error: unknown) =>
              of<LoadState>({ kind: 'error', message: errorMessage(error) }),
            ),
          );
        }),
        // Unsubscribes automatically when the page is closed
        takeUntilDestroyed(),
      )
      .subscribe((state) => this.state.set(state));
  }

  /** Keyboard shortcuts: "/" focuses the search, "n" starts a new task. */
  @HostListener('document:keydown', ['$event'])
  protected onKeydown(event: KeyboardEvent): void {
    const target = event.target as HTMLElement | null;
    const typing = target?.closest('input, textarea, select, [contenteditable="true"]');
    if (typing || event.ctrlKey || event.metaKey || event.altKey) {
      return;
    }
    if (event.key === '/') {
      event.preventDefault();
      this.searchInput()?.nativeElement.focus();
    } else if (event.key === 'n') {
      event.preventDefault();
      void this.router.navigate(['/tasks/new']);
    }
  }

  /** Search box input. */
  protected onSearch(value: string): void {
    this.text.set(value);
  }

  /** Category select. An empty value means "any category". */
  protected onCategoryChange(value: string): void {
    this.categoryId.set(value ? Number(value) : null);
  }

  /** The search box's clear button; keeps the focus in the box. */
  protected clearSearch(): void {
    this.text.set('');
    this.searchInput()?.nativeElement.focus();
  }

  /** Back to all tasks. */
  protected clearFilters(): void {
    this.text.set('');
    this.status.set('ALL');
    this.categoryId.set(null);
  }

  /** Repeats the search after an error. */
  protected retry(): void {
    this.reloadCount.update((count) => count + 1);
  }

  /**
   * Ticks or unticks a task. The change shows at once (optimistic update) and is undone if the server
   * fails, so the checkbox feels instant even on a slow connection.
   */
  protected toggleDone(task: Task): void {
    const done = !task.done;
    this.setBusy(task.id, true);
    this.replaceTask({ ...task, done, overdue: done ? false : task.overdue }); // optimistic update
    this.taskService.setDone(task.id, done).subscribe({
      next: (saved) => {
        this.setBusy(task.id, false);
        this.replaceTask(saved);
        this.toast.success(
          done ? `“${saved.title}” marked as done.` : `“${saved.title}” is pending again.`,
        );
      },
      error: (error: unknown) => {
        this.setBusy(task.id, false);
        this.replaceTask(task); // undo
        this.toast.error(`Couldn't update the task. ${errorMessage(error)}`);
      },
    });
  }

  /** Asks for confirmation, deletes the task and removes it from the list without reloading. */
  protected async deleteTask(task: Task): Promise<void> {
    const confirmed = await this.confirm.ask({
      title: 'Delete this task?',
      message: `“${task.title}” will be deleted for good.`,
      confirmLabel: 'Delete task',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    this.setBusy(task.id, true);
    this.taskService.delete(task.id).subscribe({
      next: () => {
        this.state.update((current) =>
          current.kind === 'loaded'
            ? { ...current, tasks: current.tasks.filter((item) => item.id !== task.id) }
            : current,
        );
        this.toast.success('Task deleted.');
      },
      error: (error: unknown) => {
        this.setBusy(task.id, false);
        this.toast.error(`Couldn't delete the task. ${errorMessage(error)}`);
      },
    });
  }

  /** Downloads the pending tasks with a due date in the current list as an .ics calendar file. */
  protected exportCalendar(): void {
    const exported = downloadCalendar(this.tasks());
    if (exported === 0) {
      this.toast.info('No pending tasks with a due date in this list to add to a calendar.');
    } else {
      this.toast.success(
        `Calendar file with ${exported} ${exported === 1 ? 'task' : 'tasks'} downloaded.`,
      );
    }
  }

  /** @returns the text under a task, e.g. "Overdue · 2 days late" */
  protected dueText(task: Task): string {
    return dueLabel(task.dueDate, task.done, task.overdue);
  }

  /** @returns the picture of the task's first category (or "other" when it has none) */
  protected imageFor(task: Task): string {
    return categoryImageUrl(task.categories[0]?.image);
  }

  protected imageUrl(key: string): string {
    return categoryImageUrl(key);
  }

  /** @returns true while a request for this task is running */
  protected isBusy(task: Task): boolean {
    return this.busyTaskIds().has(task.id);
  }

  /** @returns true when the task's whole description is shown (the others are cut to 3 lines) */
  protected isExpanded(task: Task): boolean {
    return this.expandedIds().has(task.id);
  }

  /**
   * Whether a description may be longer than the 3 lines shown, so it gets a "Show more" button.
   * 120 characters is about 3 lines on a phone; a line break can also push it past 3 lines.
   */
  protected isLongDescription(description: string): boolean {
    return description.length > 120 || description.includes('\n');
  }

  /** "Show more" / "Show less": shows the whole description in place, without opening the form. */
  protected toggleDescription(task: Task): void {
    this.expandedIds.update((ids) => {
      const next = new Set(ids);
      if (!next.delete(task.id)) {
        next.add(task.id);
      }
      return next;
    });
  }

  /** Swaps one task in the loaded list for a newer version. */
  private replaceTask(updated: Task): void {
    this.state.update((current) =>
      current.kind === 'loaded'
        ? {
            ...current,
            tasks: current.tasks.map((task) => (task.id === updated.id ? updated : task)),
          }
        : current,
    );
  }

  /** Marks a task as having a request in progress (or not). A new Set each time, so the signal sees the change. */
  private setBusy(id: number, busy: boolean): void {
    this.busyTaskIds.update((current) => {
      const next = new Set(current);
      if (busy) {
        next.add(id);
      } else {
        next.delete(id);
      }
      return next;
    });
  }

  /**
   * Writes the filters into the address bar (bookmarkable, survives reload).
   * Location.replaceState changes the URL without a router navigation, so it can never
   * interfere with a redirect that is already happening (e.g. to /login after a 401).
   */
  private syncUrl(query: TaskQuery): void {
    if (!this.router.url.startsWith('/tasks')) {
      return;
    }
    let params = new HttpParams();
    if (query.text.trim()) {
      params = params.set('q', query.text.trim());
    }
    if (query.status !== 'ALL') {
      params = params.set('status', query.status);
    }
    if (query.categoryId !== null) {
      params = params.set('category', query.categoryId);
    }
    this.location.replaceState('/tasks', params.toString());
  }
}
