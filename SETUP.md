# Setting up Tasktioner from zero

This guide takes a computer with nothing installed to all three parts running together:
database → backend → web app → Android app. Each step ends with a **check** so you know it worked
before moving on. Problems are collected in [Troubleshooting](#10-troubleshooting) at the end.

Commands are for **Windows** (PowerShell). They are the same on macOS/Linux unless a step says otherwise.

---

## 1. What to install

| Tool | Version | Used for | Notes |
|---|---|---|---|
| **JDK** | **25** | Backend | Easiest: let IntelliJ download it (step 4). Any vendor works (Temurin, Oracle, Corretto…). |
| **MariaDB Server** | **10.11 or newer** | Database | Windows installer from mariadb.org. Remember the **root password** you choose. |
| **Node.js** | **22.22+ or 24.15+** (LTS) | Web app | Angular 22 refuses older versions. Includes npm. Check with `node --version`. |
| **IntelliJ IDEA** | 2026.x | Backend | Brings its own Maven: **no Maven install and no Maven wrapper needed**. |
| **DataGrip** | 2026.x | Database | Or any SQL client, or the `mariadb` command line. |
| **WebStorm** | 2026.x | Web app | |
| **Android Studio** | Latest stable (with AGP 9.2 support) | Android app | Installs the Android SDK and the emulator. |
| **Git** | any | Version control | Optional for running, needed for the delivery's commit history. |

Nothing else is needed: Maven libraries, npm packages and the Gradle wrapper download themselves the first time.

> Ports used: **3306** MariaDB · **8080** backend · **4200** web app (development) · **8081** web app (production build).

---

## 2. The project folders

```
tasktioner/
├── backend/     Spring Boot API              → open in IntelliJ IDEA
├── frontend/    Angular web app (PWA)        → open in WebStorm
├── mobile/      Kotlin + Compose Android app → open in Android Studio
├── docs/        database.sql, database design, help pages, screenshots
└── tools/       mock API and production server (Node scripts, for testing only)
```

Open **each folder in its own IDE window** (not the whole `tasktioner/` folder in one IDE).
The shared run configurations live in each folder's `.run/` and appear automatically.

---

## 3. Database (MariaDB + DataGrip)

1. **Install MariaDB.** In the Windows installer: set a root password, keep port **3306**, and leave
   *"Install as service"* ticked so it starts with Windows.
2. **Connect in DataGrip:** **+ → Data Source → MariaDB**. Host `localhost`, port `3306`, user `root`,
   your root password. Accept the driver download if asked. **Test Connection → OK**.
3. **Create the database:** **File → Open…** `docs/database.sql`, choose the MariaDB data source as its console,
   and run the whole script (**Ctrl+Enter → Execute all**, or the ▶▶ button).

   It creates the `tasktioner` database, a `tasktioner` user (password `tasktioner`) that can only use that database,
   and the four tables: `users`, `categories`, `tasks` and the join table `task_categories`.
   Running it again is safe (`IF NOT EXISTS` everywhere).

   *Command-line alternative:* `mariadb -u root -p < docs/database.sql`

**✔ Check:** in DataGrip, refresh the data source: the `tasktioner` schema shows 4 tables.

Optional for the documentation: right-click the schema → **Diagrams → Show Diagram** → export it as a PNG
(the entity–relationship diagram). The design is explained in [docs/database.md](docs/database.md).

---

## 4. Backend (IntelliJ IDEA) → http://localhost:8080/api

1. **File → Open…** → choose the `backend/` folder → **Trust Project**.
   IntelliJ reads `pom.xml` and downloads the libraries with its bundled Maven (watch the progress bar; first time takes a few minutes).
2. **File → Project Structure → Project → SDK:** choose **25**. If it isn't listed: **Add SDK → Download JDK…** →
   version 25, any vendor → Download.
3. Run the configuration **TaskApplication** (run menu at the top right, then the green ▶).
   Or open `TaskApplication.java` and click the green arrow next to `main`.

The first start creates a demo account with categories and tasks: **`demo` / `demo1234`**
(only when the `users` table is empty).

**✔ Check:** the Run window ends with `Started TaskApplication in … seconds` and shows no red stack traces.
Opening http://localhost:8080/api/tasks in a browser answers **401** (a blank page): the API is up and correctly
refusing requests without a token.

Settings are in `backend/src/main/resources/application.properties` (database URL and password, token secret
and lifetime, allowed web origins, demo data). Every setting is explained in [backend/README.md](backend/README.md).

---

## 5. Web app (WebStorm) → http://localhost:4200

1. **File → Open…** → choose the `frontend/` folder.
2. When WebStorm offers **"npm install"**, accept (or run `npm install` in WebStorm's terminal).
3. Run the configuration **Start (ng serve)**. The first build takes a little longer.
4. Open http://localhost:4200.

**✔ Check:** sign in with **demo / demo1234**. The task list loads with the demo tasks; try the search box and the
**Overdue** filter. If you see "Can't reach the server", the backend (step 4) isn't running.

Other shared run configurations in WebStorm:

| Configuration | What it does |
|---|---|
| **Build production** | `ng build` → optimised files in `frontend/dist/` |
| **Serve production build (8081)** | Serves `dist/` on http://localhost:8081, like a real host. **Needed for the PWA and for Lighthouse.** |
| **Mock API (no Java needed)** | A fake API on port 8080 with in-memory data, to test the web app without the backend. Don't run it at the same time as the real backend (same port). |

The API address the web app uses is in `frontend/src/app/core/api-url.ts`.

---

## 6. Android app (Android Studio)

### First time only: SDK and emulator
1. **Tools → SDK Manager → SDK Platforms:** tick **Show Package Details** (bottom right), then under the newest Android
   version tick **Android SDK Platform 37.1** (Compose 1.13 needs it to compile) → Apply.
2. **Tools → Device Manager → Create Virtual Device:** any phone (e.g. Pixel 8) with a recent system image
   (API 34 or newer is fine; the app runs on **Android 7.0 / API 24** and up).

### Run
1. **File → Open…** → choose the `mobile/` folder. Wait for **Gradle sync** to finish (first time it downloads
   Gradle 9.5 and the libraries, several minutes).
2. Choose the emulator in the device menu and press **Run 'app'** (green ▶).

**✔ Check:** the logo animation plays, then the sign-in screen. Sign in with **demo / demo1234**: you see the same tasks
as in the web app. Tick a task on the phone, refresh the web app: it is ticked there too (same backend, same database).

### On a real phone instead of the emulator
The emulator reaches your PC at the special address `10.0.2.2` (already configured). A real phone needs your PC's IP:

1. Find the PC's local IP: `ipconfig` → *IPv4 Address* of your Wi-Fi adapter (e.g. `192.168.1.20`).
2. `mobile/app/build.gradle.kts`: change `API_BASE_URL` to `"http://192.168.1.20:8080/api/"` (keep the final `/`).
3. `mobile/app/src/main/res/xml/network_security_config.xml`: uncomment the example `<domain>` line and put your IP in it
   (Android blocks plain HTTP except for the addresses listed there).
4. Phone and PC on the **same Wi-Fi**. Allow Java through the Windows firewall on private networks when Windows asks
   (or later: *Windows Security → Firewall → Allow an app*).
5. Phone: enable **Developer options → USB debugging**, connect it by USB, accept the prompt, and pick it in Android Studio.

Remember to undo steps 2–3 (back to `10.0.2.2`) before committing, or the emulator stops working for everyone else.

---

## 7. Production build, PWA and Lighthouse

The service worker (offline mode, installable app) only exists in a production build:

1. WebStorm: run **Build production**, then **Serve production build (8081)**.
2. Open http://localhost:8081 in Chrome (port 8081 is already allowed by the backend).

**✔ Check the PWA:** DevTools (F12) → **Application** → *Manifest* (name, icons, no errors) and *Service workers*
(`ngsw-worker.js` activated). Tick **Offline** in the Network tab and reload: the app still opens and shows the last loaded tasks.
Chrome's address bar also shows an **Install** icon.

**Lighthouse:** DevTools → **Lighthouse** → mode *Navigation*, device *Mobile* and then *Desktop* → Analyze.
Always measure the **8081** production build, never `ng serve` (4200), which is unoptimised and scores far lower.
Run it in an Incognito window so browser extensions don't affect the score.

---

## 8. Secrets (optional on your own PC)

The defaults work out of the box for development. Outside your PC, set these environment variables instead of
editing `application.properties` (IntelliJ: **Run → Edit Configurations… → TaskApplication → Environment variables**):

| Variable | Meaning |
|---|---|
| `DB_PASSWORD` | Password of the `tasktioner` database user |
| `JWT_SECRET` | Base64 key of at least 32 bytes that signs the login tokens. Generate one with `openssl rand -base64 32` |

Changing `JWT_SECRET` signs everyone out (old tokens stop being valid), which is expected.

---

## 9. Reading the code documentation

All code is documented in English: **Javadoc** in the backend, **KDoc** in the Android app and **TSDoc** in the web app.
In any of the IDEs, hover over a class or method (or press **Ctrl+Q**) to read its documentation in place.

**Generate the backend's Javadoc as a website** (for the delivery, if asked):

- IntelliJ: **Tools → Generate JavaDoc…** → *Whole project*, choose an output folder (e.g. `backend/javadoc`),
  move the visibility slider to *private* if private members should appear too → **Generate**.
  It opens `index.html` in the browser when finished. (The docs were checked with the `javadoc` tool of JDK 25: no warnings.)
- Or with Maven: **Maven tool window (right side) → Execute Maven Goal (m icon)** → `javadoc:javadoc`.
  The result is in `backend/target/reports/apidocs/index.html`.

Each package has a `package-info.java` describing what it contains, so the generated site starts with an overview.

---

## 10. Troubleshooting

| Problem | Cause → Fix |
|---|---|
| Backend: `Access denied for user 'tasktioner'@'localhost'` | `docs/database.sql` wasn't run, or ran only partly → run it again as root (step 3). |
| Backend: `Access denied for user 'tasktioner'@'127.0.0.1'` | Your MariaDB doesn't treat 127.0.0.1 as "localhost" → in DataGrip as root run: `CREATE USER 'tasktioner'@'127.0.0.1' IDENTIFIED BY 'tasktioner'; GRANT ALL PRIVILEGES ON tasktioner.* TO 'tasktioner'@'127.0.0.1';` |
| Backend: `Communications link failure` / `Connection refused` on 3306 | MariaDB isn't running → Windows: *Services* → **MariaDB** → Start. |
| Backend: `Port 8080 was already in use` | Another backend or the **Mock API** is running → stop it (red ■ in the IDE). Or find it: `netstat -ano \| findstr :8080`. |
| Backend: `release version 25 not supported` / red `java.*` imports | Project SDK isn't JDK 25 → step 4.2. Also **File → Settings → Build, Execution, Deployment → Build Tools → Maven → Runner → JRE**: *Use Project JDK*. |
| IntelliJ shows red imports right after opening | Maven is still importing → wait for the progress bar, or Maven tool window → **Reload All Maven Projects** (⟳). |
| Web: `npm install` fails or `ng` says the Node version is unsupported | Node too old → install Node 22.22+ or 24.15+ LTS, restart WebStorm. |
| Web: "Can't reach the server" | Backend not running, or not on 8080 → step 4. |
| Web: the browser console shows **CORS** errors | The page's address isn't allowed → use http://localhost:4200 or :8081 (not 127.0.0.1), or add the address to `app.cors.allowed-origins`. |
| Web: changes don't appear on 8081 | The service worker serves the cached version → run **Build production** again, then reload twice (or DevTools → Application → Service workers → *Update on reload*). |
| Web: suddenly back on the sign-in page with "Your session has expired" | Tokens last 8 hours (or the backend was restarted with a new `JWT_SECRET`) → sign in again. This is the intended behaviour. |
| Android: sync fails, "Android Gradle Plugin requires a newer Android Studio" | Help → **Check for Updates** and update Android Studio. |
| Android: "SDK Platform 37.1 not found" / "Failed to find target android-37.1" | Step 6, SDK Manager → *Show Package Details* → install **Android SDK Platform 37.1**. |
| Android: "Dependency 'androidx.compose…:1.13.0' requires … compile against version 37.1" | `compileSdk` is still 37.0 → `app/build.gradle.kts` must have `compileSdk { version = release(37) { minorApiLevel = 1 } }` (already in this version), then **File → Sync Project with Gradle Files**. |
| Android: install fails with `INSTALL_FAILED_OLDER_SDK` | The phone is older than Android 7.0 (API 24), the oldest version the app supports. |
| Android: "Can't reach the server" on the emulator | Backend not running on the PC → step 4. The emulator uses `10.0.2.2`, never `localhost`. |
| Android: "Can't reach the server" on a real phone | Wrong IP, different Wi-Fi, IP missing from `network_security_config.xml`, or Windows firewall → section 6, real phone. |
| Sign in fails with demo / demo1234 | The demo account is only created when the database has **no users** → register a new account, or empty the tables and restart the backend. |

---

## 11. Daily start order

1. MariaDB is running (it starts with Windows if installed as a service).
2. IntelliJ → **TaskApplication**.
3. WebStorm → **Start (ng serve)** → http://localhost:4200.
4. Android Studio → **Run 'app'**.

Stop them in the opposite order when you finish.
