// Shapes of the JSON exchanged with the Spring Boot API (see backend DTO records).

/** Colour theme. `SYSTEM` follows the operating system's dark mode setting. */
export type Theme = 'SYSTEM' | 'LIGHT' | 'DARK';
/** Text size preference (applied as the root font size, so every `rem` scales). */
export type FontSize = 'SMALL' | 'MEDIUM' | 'LARGE';
/** Values of the `status` filter in GET /api/tasks. */
export type TaskStatus = 'ALL' | 'PENDING' | 'OVERDUE' | 'DONE';

/** The signed-in user's profile. */
export interface Profile {
  id: number;
  username: string;
  email: string;
  avatar: string;
  theme: Theme;
  fontSize: FontSize;
  createdAt: string;
}

/** Answer to sign in / register: the JWT, when it expires (ISO-8601) and the profile. */
export interface AuthResponse {
  token: string;
  expiresAt: string;
  user: Profile;
}

/** Body of PUT /api/profile/preferences. */
export interface Preferences {
  avatar: string;
  theme: Theme;
  fontSize: FontSize;
}

/** The short form of a category shown on a task. */
export interface CategorySummary {
  id: number;
  name: string;
  image: string;
}

/** A category with how many tasks use it (the many-to-many seen from the category side). */
export interface Category extends CategorySummary {
  taskCount: number;
}

/** Body of POST and PUT /api/categories. */
export interface CategoryInput {
  name: string;
  image: string;
}

/** A task as returned by the API. `overdue` is calculated by the server so web and mobile agree. */
export interface Task {
  id: number;
  title: string;
  description: string | null;
  dueDate: string | null; // yyyy-MM-dd
  done: boolean;
  overdue: boolean;
  createdAt: string;
  categories: CategorySummary[];
}

/** Body of POST /api/tasks and PUT /api/tasks/:id. */
export interface TaskInput {
  title: string;
  description: string | null;
  dueDate: string | null;
  done: boolean;
  categoryIds: number[];
}

/** The task list's filters. They combine: text AND status AND category. */
export interface TaskQuery {
  text: string;
  status: TaskStatus;
  categoryId: number | null;
}

/** Error shown to the user, built from the API's problem detail by the error interceptor. */
export interface AppError {
  status: number;
  message: string;
  fieldErrors: Record<string, string>;
}
