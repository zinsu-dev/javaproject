# Campus Courier — API Integration Guide (for the React frontend)

Backend: Spring Boot 4 + Java 21, PostgreSQL, JWT auth.
Base URL (local dev): **`http://localhost:8080/api`**
(Swagger UI: `http://localhost:8080/swagger-ui.html` — use it to try every
endpoint below with the Authorize button.)

> Source of truth: this document mirrors the controllers and DTOs in
> `src/main`. If code and doc ever disagree, the code wins — please
> report the mismatch.

---

## 1. Connecting the frontend

```bash
# .env (Vite project root)
VITE_API_BASE_URL=http://localhost:8080/api
```

```ts
const API = import.meta.env.VITE_API_BASE_URL; // "http://localhost:8080/api"
fetch(`${API}/parcels`, { headers: authHeaders(token) });
```

⚠️ `VITE_*` variables are **bundled into the browser JavaScript** — anyone
can read them. They must contain only public config (URLs). **Never put
JWT secrets, passwords or API keys in `VITE_*` variables.**

CORS: the backend accepts `http://localhost:3000` and
`http://localhost:5173` by default (override with the
`CORS_ALLOWED_ORIGINS` env var, comma-separated — never `*` in
production). Allowed methods: GET, POST, PATCH, PUT, DELETE, OPTIONS.
Allowed headers: `Content-Type`, `Authorization`.

---

## 2. Authentication workflow

| Step | Call | Result |
|---|---|---|
| Register | `POST /api/auth/register` | `201` + token (always a CUSTOMER) |
| Log in | `POST /api/auth/login` | `200` + token |
| Call API | `Authorization: Bearer <accessToken>` header | — |
| Who am I | `GET /api/auth/me` | own safe profile |
| Expired/bad token | any secured call | `401`, same JSON shape as all errors |

**Register** (`201`; `400` invalid, `409` email taken):
```json
POST /api/auth/register
{ "fullName": "Ama Serwaa", "email": "ama@example.com", "password": "password123" }
```
(password: 8–100 chars; there is **no `role` field** — sending one does
nothing; registration can only ever create CUSTOMERs.)

**Login** (`200`; `401` for wrong email OR password — deliberately the
same message so attackers cannot probe which half was wrong):
```json
POST /api/auth/login
{ "email": "ama@example.com", "password": "password123" }
```

**Auth response** (both endpoints):
```json
{
  "accessToken": "eyJhbGciOi...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": { "id": "uuid", "fullName": "Ama Serwaa",
            "email": "ama@example.com", "role": "CUSTOMER",
            "createdAt": "2026-11-29T10:15:30" }
}
```
Tokens live **1 hour** (`jwt.expiration-ms`). There are **no refresh
tokens** in this MVP: on `401`, send the user back to login. Never log
tokens (frontend or backend).

**Frontend handling:** store the token in memory (or `sessionStorage`;
`localStorage` survives XSS — prefer memory + re-login). Attach it to
every secured call; on `401` clear it and redirect to login; on `403`
show "not allowed for your role".

---

## 3. Role permissions

| Capability | CUSTOMER | RIDER | ADMIN |
|---|---|---|---|
| Register / login / `/me` | ✅ | ✅ | ✅ |
| Create parcels, list **own** parcels, view/track **own** | ✅ | ❌ | ✅ (all) |
| Pricing calculate + rates | ✅ | ❌ | ✅ |
| Update / delete parcels | ❌ 403 | ❌ 403 | ✅ |
| Register/list/update/delete riders, rider parcels | ❌ 403 | ❌ 403 | ✅ |
| Assign rider (`POST .../assign/...`) | ❌ 403 | ❌ 403 | ✅ |
| Change parcel status | ❌ 403 | ✅ own assigned only | ✅ any |
| View own rider profile + own parcels (`/me/...`) | ❌ 403 | ✅ | ✅* |
| Manage users, provision riders (`/api/admin/...`) | ❌ 403 | ❌ 403 | ✅ |

\* Admins have no linked rider profile, so `/me` returns `404` for them.

**Ownership rule (backend-enforced, never just UI):** customers asking
for someone else's parcel get `404` (not `403`) so IDs cannot be probed.
Riders touching unassigned/other parcels get `404` (lookup) or `403`
(status change on a known parcel).

---

## 4. Parcels

Parcel types: `DOCUMENT` (fee ₦500) · `FRAGILE` (₦1500) · `BULK` (₦3000).
Statuses: `PENDING → ASSIGNED → PICKED_UP → IN_TRANSIT → DELIVERED`,
with `CANCELLED` allowed from any non-terminal state. `DELIVERED` and
`CANCELLED` are terminal. Only assignment creates `ASSIGNED`
(`PATCH .../status` refuses it — assign via the assign endpoint).

**Create** — `POST /api/parcels` (CUSTOMER, ADMIN) → `201` + `Location`:
```json
{ "parcelType": "DOCUMENT", "senderName": "Ama", "recipientName": "Kofi",
  "pickupLocation": "Hall A", "destination": "Library", "weight": 2.5 }
```
Backend generates `id`, `trackingId` (`CC-XXXXXXXX`), `status: PENDING`
and fees. `weight` must be > 0; all text fields non-blank.
(`400` invalid incl. unknown `parcelType`, `401` anonymous, `403` RIDER.)

**ParcelResponse** (every parcel endpoint returns this shape):
```json
{ "id": "uuid", "trackingId": "CC-19B87379",
  "senderName": "Ama", "recipientName": "Kofi",
  "pickupLocation": "Hall A", "destination": "Library",
  "weight": 2.500, "parcelType": "DOCUMENT", "status": "PENDING",
  "handlingFee": 500.00, "totalFee": 500.00 }
```
`GET /api/parcels` → `200` JSON array (possibly `[]`; ADMIN: all,
CUSTOMER: own only). `GET /api/parcels/{id}` → `200` / `400` bad UUID /
`404`. `PUT /api/parcels/{id}` (ADMIN) replaces the five editable fields
→ `200`. `DELETE /api/parcels/{id}` (ADMIN) → `204`.

**Assign** — `POST /api/parcels/{parcelId}/assign/{riderId}` (ADMIN):
parcel must be `PENDING`, rider must be free → `200` with status
`ASSIGNED`; `409` busy rider / non-PENDING parcel; `404` unknown ids.

**Status** — `PATCH /api/parcels/{id}/status` (ADMIN any, RIDER own only):
```json
{ "status": "PICKED_UP", "description": "Collected from Hall A" }  // description optional, ≤500 chars
```
`GET /api/parcels/{id}/history` → chronological trail, oldest first:
```json
[ { "id": "uuid", "status": "PENDING",
    "description": "Parcel registered",
    "changedAt": "2026-11-29T10:15:30" }, ... ]
```

**Track** — `GET /api/parcels/track/{trackingId}` (authenticated + owner):
```json
{ "parcel": { ...ParcelResponse... },
  "rider": { "id": "uuid", "fullName": "Yaw Mensah",
             "phoneNumber": "0244123456", "available": false },   // or null
  "history": [ ...StatusHistoryResponse... ] }
```
Rider contact details appear only here, only for authorized viewers —
anonymous tracking does not exist by design.

---

## 5. Riders & admin

**RiderResponse:** `{ id, fullName, phoneNumber, available }`
(password hashes never appear in ANY response — there is no such field).

- `POST /api/riders` (ADMIN, `201`): `{ fullName, phoneNumber }` → profile starts `available: true`.
- `GET /api/riders`, `GET /api/riders/available`, `GET /api/riders/{id}`, `GET /api/riders/{id}/parcels` (ADMIN).
- `PUT /api/riders/{id}` (ADMIN, name/phone only — availability is never set directly).
- `DELETE /api/riders/{id}` (ADMIN → `204`; `409` with active parcels or protected history).
- `GET /api/riders/me`, `GET /api/riders/me/parcels` (RIDER own profile/parcels; `404` when unlinked).
- `GET /api/admin/users` (ADMIN): safe user list.
- `POST /api/admin/riders` (ADMIN, `201`): trusted provisioning —
  `{ fullName, phoneNumber, email, password, dispatchRiderId? }` creates a RIDER login **and** links a dispatch profile atomically.

---

## 6. Pricing

`POST /api/pricing/calculate` (CUSTOMER, ADMIN) → `200`:
```json
// request: {"parcelId": "uuid", "distanceInKm": 8.0, "express": true}
// handling comes from the parcel itself — never send it.
{ "trackingId": "CC-462B93C8", "parcelType": "BULK", "weight": 2.500,
  "distanceInKm": 8.0, "handlingFee": 3000.00, "weightCharge": 500.00,
  "distanceCharge": 800.00, "expressSurcharge": 1075.00,
  "totalFee": 5375.00, "currency": "NGN" }
```
Formula (BigDecimal, 2dp HALF_UP): `base = handling + weight×₦200/kg +
distance×₦100/km`; `express ? base×25% : 0`; `total = base + surcharge`.
`GET /api/pricing/rates` →
`{ weightRatePerKg: 200, distanceRatePerKm: 100, expressSurchargePercentage: 25 }`.
Unknown parcel → `404`; bad distance → `400`.

---

## 7. Errors (one shape everywhere)

```json
{ "timestamp": "2026-11-29T10:15:30",
  "status": 404, "error": "Not Found",
  "message": "Parcel not found with id: ...",
  "path": "/api/parcels/..." }
```
`400` invalid input (message names the fields), `401` missing/bad/
expired token, `403` valid login but wrong role, `404` missing — or
hidden — resource, `409` business conflict (busy rider, bad transition,
duplicate), `500` generic safe message. **Responses never contain stack
traces, exception class names, SQL, passwords, tokens or keys.**

Empty lists are `200` with `[]` (never `404`).

---

## 8. Frontend examples

```ts
// shared helpers
const API = import.meta.env.VITE_API_BASE_URL;
const auth = (token: string) => ({
  "Content-Type": "application/json",
  Authorization: `Bearer ${token}`,
});
async function api<T>(path: string, token: string | null, init: RequestInit = {}): Promise<T> {
  const res = await fetch(`${API}${path}`, {
    ...init,
    headers: { ...(token ? auth(token) : { "Content-Type": "application/json" }), ...init.headers },
  });
  if (res.status === 401) { clearTokenAndGoToLogin(); throw new Error("Session expired — please log in again."); }
  if (!res.ok) { const body = await res.json().catch(() => ({})); throw new Error(body.message ?? `Request failed (${res.status})`); }
  return res.status === 204 ? (undefined as T) : res.json();
}

// login → token
const { accessToken } = await api<{ accessToken: string }>("/auth/login", null,
  { method: "POST", body: JSON.stringify({ email, password }) });

// create a parcel (CUSTOMER)
const parcel = await api("/parcels", token,
  { method: "POST", body: JSON.stringify({ parcelType: "DOCUMENT", senderName: "Ama", recipientName: "Kofi", pickupLocation: "Hall A", destination: "Library", weight: 2.0 }) });

// list mine → track it
const mine = await api("/parcels", token);
const tracking = await api(`/parcels/track/${mine[0].trackingId}`, token);
// tracking.parcel.status, tracking.rider, tracking.history[]

// rider advances an assigned parcel
await api(`/parcels/${id}/status`, riderToken,
  { method: "PATCH", body: JSON.stringify({ status: "PICKED_UP", description: "Collected" }) });
```

Axios equivalent: `axios.create({ baseURL: API })` + request
interceptor setting `Authorization: Bearer …`, response interceptor
mapping `401 → logout`, `err.response.data.message → toast`.

---

## 9. Environment variables (backend)

| Variable | Required | Purpose |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | prod | PostgreSQL connection (`docker-compose.yml` provides the DB) |
| `JWT_SECRET` | prod (≥32 chars) | Token signing key (`openssl rand -base64 48`); dev default logs a warning |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | local-dev only | One-time bootstrap of the first ADMIN (skipped when set empty or an admin exists) |
| `CORS_ALLOWED_ORIGINS` | prod | Comma-separated frontend origins (default `http://localhost:3000,http://localhost:5173`) |
| `jwt.expiration-ms` | no (default 3600000) | Access-token lifetime, milliseconds |

Copy `.env.example` → `.env` (git-ignored; never commit real values).
