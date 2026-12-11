# Database — analysis and design

## Requirements

- A person has an account (username, email, password) and personal preferences.
- Each person has their own **tasks** (title, optional description, optional due date, done or not).
- Each person has their own **categories** (name + picture) to group tasks.
- A task can be in **several** categories and a category groups **many** tasks → many-to-many.
- Two people may both have a category called "Study"; one person may not have two.
- A username or email can only be used by one account.

## Entity–relationship diagram

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : owns
    USERS ||--o{ TASKS : owns
    TASKS }o--o{ CATEGORIES : "task_categories"

    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        varchar avatar
        varchar theme
        varchar font_size
        datetime created_at
    }
    CATEGORIES {
        bigint id PK
        varchar name
        varchar image
        bigint owner_id FK
    }
    TASKS {
        bigint id PK
        varchar title
        varchar description
        date due_date
        boolean done
        datetime created_at
        bigint owner_id FK
    }
```

## Tables

| Table | Purpose | Keys and constraints |
|---|---|---|
| `users` | Accounts and preferences | PK `id`; UNIQUE `username`, UNIQUE `email`; CHECK theme ∈ {SYSTEM, LIGHT, DARK}, font_size ∈ {SMALL, MEDIUM, LARGE} |
| `categories` | A user's categories | PK `id`; FK `owner_id → users` (ON DELETE CASCADE); UNIQUE (`owner_id`, `name`) |
| `tasks` | A user's tasks | PK `id`; FK `owner_id → users` (ON DELETE CASCADE); index on `owner_id` |
| `task_categories` | Join table of the many-to-many | PK (`task_id`, `category_id`); both FKs ON DELETE CASCADE |

## Design decisions

- **Many-to-many through a join table.** `task_categories` only holds the two keys, so JPA maps it with
  `@ManyToMany` + `@JoinTable` on `Task` (the owning side). `Category` does not map the other side: the API never
  needs "tasks of a category" as a property, and leaving it out avoids JSON loops.
- **Deleting a category keeps its tasks.** Only the rows in `task_categories` disappear (the service removes the
  links first; the cascade in the SQL script does the same at database level).
- **Deleting an account deletes everything it owns** (`DELETE /api/profile`, after typing the password again).
  No extra table or column is needed. `AccountDeletionService` deletes children before parents: the user's tasks
  (Hibernate removes their `task_categories` rows first), then the user's categories, then the user. All of this happens in one
  transaction, so a failure deletes nothing. The `ON DELETE CASCADE` on every foreign key would do the same at
  database level; the explicit order also works if Hibernate created the tables without cascades.
- **Overdue is calculated, not stored:** `done = false AND due_date < today`. Storing it would go stale every midnight.
- **Passwords** are stored as BCrypt hashes (60 characters), never in plain text.
- **Pictures** are stored as a short key (`study`, `fox`…). The web and mobile apps each map the key to an image,
  so the database stays small and the same data works on both clients.
- **utf8mb4 + case-insensitive collation:** emojis and accents are stored correctly, and "Demo" counts as the
  same username as "demo".

## Tested queries

All verified on MariaDB 10.11 (see the end of `database.sql`):

```sql
-- Tasks with their categories
SELECT t.id, t.title, t.due_date, t.done,
       GROUP_CONCAT(c.name ORDER BY c.name SEPARATOR ', ') AS categories
FROM tasks t
LEFT JOIN task_categories tc ON tc.task_id = t.id
LEFT JOIN categories c ON c.id = tc.category_id
WHERE t.owner_id = 1
GROUP BY t.id, t.title, t.due_date, t.done;

-- Overdue tasks
SELECT id, title, due_date FROM tasks
WHERE owner_id = 1 AND done = FALSE AND due_date < CURDATE();

-- Tasks per category
SELECT c.name, COUNT(tc.task_id) AS task_count
FROM categories c LEFT JOIN task_categories tc ON tc.category_id = c.id
WHERE c.owner_id = 1 GROUP BY c.id, c.name;
```

## How Hibernate maps it

| Table | Entity | Notes |
|---|---|---|
| `users` | `com.tasktioner.task.user.User` | `@Enumerated(STRING)` for theme and font size |
| `categories` | `com.tasktioner.task.category.Category` | `@ManyToOne(fetch = LAZY) owner` |
| `tasks` | `com.tasktioner.task.tasks.Task` | `@ManyToOne owner`; `@ManyToMany @JoinTable(name = "task_categories") categories` |

`spring.jpa.hibernate.ddl-auto=update` lets Hibernate create the tables if the SQL script was not run.
