# Tasktioner — Android app (Kotlin + Jetpack Compose)

Same account, tasks and categories as the web app: both talk to the Spring Boot API in `../backend`.

| | |
|---|---|
| Language / UI | Kotlin 2.3, Jetpack Compose, Material 3 (Compose BOM 2026.11.01) |
| Architecture | MVVM: Screen (Compose) → ViewModel (StateFlow) → Repository → Retrofit API |
| Networking | Retrofit 2.11 + kotlinx.serialization + OkHttp (token added by an interceptor) |
| Navigation | Navigation Compose 2.9 with type-safe routes |
| Build | Gradle 9.5 wrapper, Android Gradle Plugin 9.2, version catalog `gradle/libs.versions.toml` |
| Min / target SDK | 24 (Android 7.0) / 36 — compile SDK 37.1; java.time via core library desugaring |

## Open and run (Android Studio)

1. Start the backend first (see `../backend/README.md`); it must answer on `http://localhost:8080/api`.
2. **File → Open…** and choose this `mobile/` folder. Let Gradle sync (first time downloads Gradle 9.5 and the libraries).
   If Android Studio asks to install **SDK Platform 37.1**, accept.
3. Pick an emulator and press **Run 'app'**. Sign in with **demo / demo1234**.

The emulator reaches your PC at `10.0.2.2`, which is already configured.
**On a real phone:** in `app/build.gradle.kts` change `API_BASE_URL` to your PC's local IP
(e.g. `http://192.168.1.20:8080/api/`) and add that IP to `app/src/main/res/xml/network_security_config.xml`.
Phone and PC must be on the same Wi-Fi.

**If sync says the Android Gradle Plugin is too new for your Android Studio:** update Android Studio
(Help → Check for Updates). The versions come from Google's own Compose samples as of November 2026.

## Screens (from the Figma prototype)

| Screen | What it does |
|---|---|
| Splash | Animated logo, then Tasks (signed in) or Sign in |
| Sign in / Create account | Validation under each field; "username already taken" (409) shown on the field; session-expired message |
| **Tasks** (home) | Search by title, Category filter, All / Pending / Overdue / Done chips, result summary ("1 result for “pg” in Overdue"), pull to refresh, tick to complete (undone automatically if the server fails), delete with confirmation |
| New / Edit task | Title, description with counter, up to 5 categories with pictures, date picker, done; delete |
| Overview | Chart button on Tasks (or Account → Overview): totals, % completed, done/pending bar per category, due in the next 7 days — same numbers as the web app's Overview |
| Account | Avatar, username, Overview, Preferences, Categories, Help and about, Sign out, Delete account (asks for the password) |
| Preferences | Avatar, theme (device / light / dark), text size — saved to the account, shared with the web app |
| Categories | Create, rename, change picture, delete (tasks are kept) |
| Help | Searchable topics with keywords + About |

## Code map

```
app/src/main/java/com/tasktioner/app/
├── TasktionerApplication.kt   AppContainer: creates Json, SessionStore, Retrofit API, Repository once
├── MainActivity.kt            theme from the user's preferences + navigation
├── data/
│   ├── remote/ApiModels.kt    JSON classes (same fields as the backend's DTO records)
│   ├── remote/TasktionerApi.kt Retrofit interface (all endpoints)
│   ├── remote/NetworkModule.kt OkHttp + AuthInterceptor (Bearer token, 401 → session expired)
│   ├── SessionStore.kt        token + profile in SharedPreferences
│   └── TasktionerRepository.kt every call → ApiResult (Success / Failure with a user message)
└── ui/
    ├── navigation/            Routes.kt (type-safe destinations), AppNavHost.kt
    ├── theme/Theme.kt         dark/light colours from the prototype, text-size scaling
    ├── components/Common.kt   loading, error, empty states, confirm dialog, category chip
    ├── auth/ tasks/ taskform/ categories/ overview/ account/ help/ splash/
    └── UiText.kt, Dates.kt, Catalog.kt
```

All user-facing text is in `res/values/strings.xml`; pictures are vector drawables in `res/drawable/`
(the same images as the web app, converted from SVG).
