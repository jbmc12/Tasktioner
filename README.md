# Tasktioner

A task manager with categories, due dates, search and an overdue filter.
One REST API serves two clients: an Angular web app (PWA) and a Kotlin + Jetpack Compose Android app.

| Part | Technology | Folder |
|---|---|---|
| Backend (REST API) | Java 25, Spring Boot 4.2, Spring Data JPA / Hibernate 7, Spring Security (JWT) | [`backend/`](backend/README.md) |
| Database | MariaDB 10.11+ — 3 tables + 1 many-to-many join table | [`docs/database.md`](docs/database.md) |
| Web client | Angular 22, standalone components + signals, PWA (service worker, manifest) | [`frontend/`](#web-app-angular) |
| Mobile client | Kotlin 2.3, Jetpack Compose (Material 3), Retrofit, Navigation Compose | [`mobile/`](mobile/README.md) |
| Help | 9 help pages with search, index and keywords | [`docs/help/`](docs/help/00-index.md) |

<p>
  <img src="docs/screenshots/tasks-dark.webp" alt="Tasks screen, dark mode" width="200" />
  <img src="docs/screenshots/search-overdue.webp" alt="Search with the Overdue filter" width="200" />
  <img src="docs/screenshots/tasks-light.webp" alt="Tasks screen, light mode" width="200" />
  <img src="docs/screenshots/overview.webp" alt="Overview screen" width="200" />
</p>

- **Backend and API:** [backend/README.md](backend/README.md)
- **Android app:** [mobile/README.md](mobile/README.md)
- **Database analysis and design:** [docs/database.md](docs/database.md) · SQL script: [docs/database.sql](docs/database.sql)

---

## Run it on your machine (JetBrains IDEs)

**Step-by-step guide from a clean computer, with checks and troubleshooting: [SETUP.md](SETUP.md).**

Each part opens in its own IDE. Start them in this order: database → backend → web / Android.

| Part | IDE | Open | Run |
|---|---|---|---|
| Database | **DataGrip** | — | run `docs/database.sql` |
| Backend | **IntelliJ IDEA** | `backend/` (or `backend/pom.xml` → *Open as Project*) | run configuration **TaskApplication** → http://localhost:8080/api |
| Web app | **WebStorm** | `frontend/` | run configuration **Start (ng serve)** → http://localhost:4200 |
| Android app | **Android Studio** | `mobile/` | **Run 'app'** on an emulator |

You need **JDK 25**, **MariaDB 10.11+** and **Node.js 22.22+ or 24.15+**. Maven doesn't need installing: IntelliJ uses its bundled Maven.
Demo account, created on the backend's first start: **demo / demo1234**.

Other WebStorm run configurations: **Build production** and **Serve production build (8081)** (needed for the PWA and
Lighthouse), and **Mock API (no Java needed)**, which imitates the API in memory to test the web app without the backend.

### Code documentation

The code is documented in English throughout: Javadoc (backend), KDoc (Android) and TSDoc (web).
Hover over any class or method in the IDE to read it, or generate the backend's Javadoc site:
IntelliJ **Tools → Generate JavaDoc…** (details in [SETUP.md](SETUP.md#9-reading-the-code-documentation)).

---

## Web app (Angular)

### Screens and routes

| Route | Screen | Access |
|---|---|---|
| `/login`, `/register` | Sign in, create account | guests only |
| `/tasks` | **Home**: task list, search, filters | signed in |
| `/tasks/new`, `/tasks/:id/edit` | Task form | signed in |
| `/categories` | Manage categories (name + picture) | signed in |
| `/overview` | Progress: totals, % done, tasks per category, due this week | signed in |
| `/profile` | Account + preferences (avatar, theme, text size) | signed in |
| `/help`, `/help/:topic` | Help centre: search, topics, A–Z index | everyone |
| anything else | Page not found | everyone |

### How it is organised

```
frontend/src/
├── styles/               style sheets: tokens (dark/light), base, layout, buttons, forms, navigation, feedback
└── app/
    ├── core/             models, API services, auth (service, guards), HTTP interceptors, preferences, toasts
    ├── layout/shell      top bar + menu (desktop), tab bar (mobile), offline banner
    ├── shared/           icon component, toasts, confirmation dialog
    └── pages/            auth, tasks, categories, overview, profile, help, not-found
```

### Security

- `POST /api/auth/login` returns a **JWT** (signed with HS256, valid 8 hours).
- The token is kept in `localStorage` and sent as `Authorization: Bearer …` by `authInterceptor`.
- Guards protect the private routes; when the token expires the API answers 401, the
  `errorInterceptor` signs the user out and the sign-in screen explains "Your session has expired".
- Passwords are stored as BCrypt hashes. Registering with a username or email that already exists returns **409**.

### User feedback

| Situation | What the user sees |
|---|---|
| Searching | "Searching…" with a spinner and skeleton rows |
| Results | "3 results for “pgl” in Overdue" (announced to screen readers) |
| No results | "No tasks match these filters" + **Clear filters** |
| Server unreachable | "Can't reach the server. Check your connection and try again." + **Try again** |
| Session expired | Sign-in screen with "Your session has expired" |
| Invalid form | Message under each field, field outlined, focus moved to the first error |
| Saved / deleted | Toast message; deleting asks for confirmation first |
| Offline | Banner "You're offline"; cached tasks still shown |

### Quality (Lighthouse 13, production build)

| Page | Performance | Accessibility | Best practices | SEO |
|---|---|---|---|---|
| Sign in (mobile) | 100 | 100 | 100 | — |
| Tasks (mobile) | 94 | 100 | 100 | 92 |
| Tasks (desktop) | 100 | 100 | 100 | 92 |
| Help (mobile) | 96 | 100 | 100 | 100 |

PWA: service worker registered (`ngsw-worker.js`), `manifest.webmanifest` with 8 icons + 1 maskable,
offline mode tested (app opens and shows the last loaded tasks).
Lighthouse 12+ no longer has a "PWA" category; check it in DevTools → Application → Manifest / Service workers.
HTTPS: when deployed (Netlify, Vercel, GitHub Pages…) HTTPS and the redirect from HTTP are provided by the host;
`localhost` counts as secure for service workers.

---

## Help

The app has a built-in help centre (`/help`) with search, an A–Z keyword index and 9 topics.
The same topics are in [`docs/help/`](docs/help/00-index.md) as Markdown, with keywords in each file's header,
ready to import into a help-authoring tool.

## Author

Juan Manuel Betancor Cruz — 2º DAM, IES El Rincón (2026–27)
