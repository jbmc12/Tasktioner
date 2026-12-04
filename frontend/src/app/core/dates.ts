// Date helpers. Due dates travel as "yyyy-MM-dd" strings and are compared as local calendar days.

// Dates are built at local midnight (not parsed as UTC), so "today" is the user's own calendar day
const DAY_MS = 24 * 60 * 60 * 1000;

/** @returns today's local date as yyyy-MM-dd (the format the API uses) */
export function todayIso(): string {
  return toIsoDate(new Date());
}

/** @returns the date as yyyy-MM-dd in local time (`toISOString()` would use UTC and could give yesterday) */
export function toIsoDate(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

/** @returns local midnight of a yyyy-MM-dd date (`new Date('2026-12-04')` would be UTC midnight instead) */
export function parseIsoDate(iso: string): Date {
  const [year, month, day] = iso.split('-').map(Number);
  return new Date(year, month - 1, day);
}

/** Whole days from today to the date: -2 = two days ago, 0 = today, 1 = tomorrow. */
export function daysFromToday(iso: string): number {
  // Math.round absorbs the 1-hour difference on days when clocks change (daylight saving time)
  return Math.round((parseIsoDate(iso).getTime() - parseIsoDate(todayIso()).getTime()) / DAY_MS);
}

/** @returns e.g. "4 Dec" */
export function shortDate(iso: string): string {
  return parseIsoDate(iso).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' });
}

/** @returns e.g. "Friday, 4 December", for the task list header */
export function longToday(): string {
  return new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' });
}

/**
 * Text shown under a task: "Overdue · 2 days late", "Tomorrow · 21 Oct", "No due date".
 * Same wording as the Android app.
 *
 * @param overdue comes from the server, so both apps agree on what is overdue
 */
export function dueLabel(dueDate: string | null, done: boolean, overdue: boolean): string {
  if (!dueDate) {
    return 'No due date';
  }
  const days = daysFromToday(dueDate);
  if (overdue && !done) {
    const late = Math.abs(days);
    return `Overdue · ${late} ${late === 1 ? 'day' : 'days'} late`;
  }
  if (days === 0) {
    return `Today · ${shortDate(dueDate)}`;
  }
  if (days === 1) {
    return `Tomorrow · ${shortDate(dueDate)}`;
  }
  return shortDate(dueDate);
}
