import { Task } from '../../core/models';

/**
 * Builds an iCalendar (.ics) file with one all-day event per pending task that has a due date,
 * so the tasks can be imported into Google Calendar, Outlook or the phone's calendar.
 * Returns how many tasks were exported.
 */
export function downloadCalendar(tasks: Task[]): number {
  const exportable = tasks.filter((task) => !task.done && task.dueDate);
  if (exportable.length === 0) {
    return 0;
  }
  // DTSTAMP must be UTC in the basic format: 20261204T090000Z
  const stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '');
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Tasktioner//Tasks//EN',
    'CALSCALE:GREGORIAN',
    ...exportable.flatMap((task) => [
      'BEGIN:VEVENT',
      // A fixed UID per task: importing the file again updates the event instead of duplicating it
      `UID:task-${task.id}@tasktioner`,
      `DTSTAMP:${stamp}`,
      `DTSTART;VALUE=DATE:${compact(task.dueDate!)}`,
      `DTEND;VALUE=DATE:${compact(nextDay(task.dueDate!))}`,
      `SUMMARY:${escapeText(task.title)}`,
      ...(task.description ? [`DESCRIPTION:${escapeText(task.description)}`] : []),
      ...(task.categories.length ? [`CATEGORIES:${task.categories.map((c) => escapeText(c.name)).join(',')}`] : []),
      'END:VEVENT',
    ]),
    'END:VCALENDAR',
  ];
  // The iCalendar format requires CRLF line endings. The file is offered as a download through a temporary link
  const blob = new Blob([lines.join('\r\n') + '\r\n'], { type: 'text/calendar;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'tasktioner-tasks.ics';
  link.click();
  // Frees the file's memory once the browser has started the download
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  return exportable.length;
}

/** @returns 2026-12-04 as 20261204 (iCalendar date format) */
function compact(isoDate: string): string {
  return isoDate.replaceAll('-', '');
}

/** @returns the day after a yyyy-MM-dd date. All-day events end on the next day (DTEND is exclusive) */
function nextDay(isoDate: string): string {
  const [year, month, day] = isoDate.split('-').map(Number);
  const date = new Date(Date.UTC(year, month - 1, day + 1));
  return date.toISOString().slice(0, 10);
}

/** Escapes the characters iCalendar treats as special in text: backslash, ; , and new lines. */
function escapeText(value: string): string {
  return value.replace(/\\/g, '\\\\').replace(/;/g, '\\;').replace(/,/g, '\\,').replace(/\r?\n/g, '\\n');
}
