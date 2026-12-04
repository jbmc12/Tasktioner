/**
 * Reads a JSON value saved with {@link writeJson}.
 * localStorage can be unavailable (private mode, blocked site data), so every access is guarded.
 *
 * @returns the value, or null when it is missing, unreadable or storage is blocked
 */
export function readJson<T>(key: string): T | null {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : null;
  } catch {
    return null;
  }
}

/** Saves a value as JSON. Fails silently: remembering is a convenience, never required. */
export function writeJson(key: string, value: unknown): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Storage full or blocked: the app keeps working, it just won't remember this value.
  }
}

/** Deletes a saved value (used when signing out). */
export function removeKey(key: string): void {
  try {
    localStorage.removeItem(key);
  } catch {
    // ignore
  }
}
