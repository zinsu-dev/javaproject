# Campus Courier Frontend

React + TypeScript + Vite customer/rider/admin web app for the
Campus Courier backend. Talks to the Spring Boot API over JSON —
no mock data anywhere; every screen reads from / writes to the backend.

## Prerequisites

- Node.js 20+
- The backend running locally (default `http://localhost:8080`;
  in this sandbox the backend runs on `:8090` — point the env var there)

## Setup

```bash
cd campus-courier-frontend
cp .env.example .env   # then set VITE_API_BASE_URL to your backend
npm install
npm run dev            # http://localhost:5173
```

| Variable | Purpose |
|---|---|
| `VITE_API_BASE_URL` | Backend base URL **including** `/api`, e.g. `http://localhost:8080/api` |

> `VITE_*` values ship to the browser. Only public config here —
> never secrets, passwords or JWT keys.

## Accounts & roles

- Customers self-register in the app (`/register`).
- Riders and admins are provisioned by an admin (backend `/api/admin/*`;
  first admin via `ADMIN_EMAIL`/`ADMIN_PASSWORD` env on the backend).
- Login stores the JWT in `sessionStorage` (tab-scoped). Tokens live 1h;
  on 401 the app logs out and returns to `/login`.

## Deploying the frontend (Render example)

Render auto-detects only one service per repo — declare the frontend
explicitly (or use the repo-root `render.yaml` Blueprint, which sets up
backend + database + frontend together):

- **New → Static Site**, Root Directory: `campus-courier-frontend`
- **Build Command:** `npm ci && npm run build`
- **Publish Directory:** `dist`
- **Environment variable:** `VITE_API_BASE_URL=https://<your-api>.onrender.com/api`
  (must be the *public* backend URL — a backend on `localhost` is not
  reachable from a hosted frontend; redeploy after changing it, since
  Vite inlines env vars at build time).

If you see an amber "Backend not configured" screen instead of the app,
the build ran without `VITE_API_BASE_URL` — set it and redeploy.

## Scripts
| Command | What |
|---|---|
| `npm run dev` | Local dev server with hot reload |
| `npm run build` | Type-check (`tsc -b`) + production bundle to `dist/` |
| `npm run preview` | Serve the production bundle locally |

## Structure

`src/` is organized by feature: `components/` (common, layout,
dashboard, parcels, riders, tracking), `pages/` (public, auth,
customer, admin, rider), plus `services/` (one Axios module per
backend area), `hooks/` (TanStack Query), `contexts/` (auth, toasts),
`schemas/` (Zod forms), `types/` (backend DTO mirrors), `utils/`,
`routes/` (paths + role guards).

## Notes & known gaps

- Tracking requires login: the backend exposes no public tracking
  endpoint (privacy by design), so the landing-page tracker redirects
  to login first.
- Parcel lists show backend order (the API returns no timestamps).
- Availability is read-only: only assignment/delivery flows change it.
- Charts derive from the loaded parcel list (no aggregate endpoints).
