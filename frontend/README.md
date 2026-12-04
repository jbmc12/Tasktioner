# Tasktioner web app (Angular 22)

See the [main README](../README.md#3-web-app--webstorm--httplocalhost4200).

Open this folder in **WebStorm**; the shared run configurations (`.run/`) appear in the run menu:

| Configuration | npm script | What it does |
|---|---|---|
| Start (ng serve) | `npm start` | Dev server on http://localhost:4200 (needs the backend on :8080) |
| Build production | `npm run build:prod` | Production build with the service worker |
| Serve production build (8081) | `npm run serve:dist` | Serves the build with gzip — use it for PWA tests and Lighthouse |
| Mock API (no Java needed) | `npm run mock-api` | In-memory imitation of the API on :8080, for testing the frontend alone |
