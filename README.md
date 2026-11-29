# Campus Courier & Dispatch Tracking System (Backend)

Spring Boot 4.0.x · Java 21 · Maven · PostgreSQL · JPA · REST · Swagger.

**Frontend integration starts here: [`docs/API_INTEGRATION.md`](docs/API_INTEGRATION.md)**
— endpoints, auth flow, roles, fetch/Axios examples, env vars.

## Prerequisites

| Tool | Version | Check |
|------|---------|-------|
| Java (JDK) | 21 | `java -version` |
| Maven | 3.9+ (or use `./mvnw`) | `./mvnw -version` |
| PostgreSQL | 14+ | `psql --version` |
| Git | any | `git --version` |

Install JDK 21 (Ubuntu):

```bash
sudo apt update && sudo apt install -y openjdk-21-jdk
java -version   # must say 21
```

## Quick start (no Postgres installed?)

Run with the in-memory H2 fallback — zero setup, data resets on restart:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## Standard start (PostgreSQL)

```bash
# 1. Copy env template and start Postgres (Docker option)
cp .env.example .env   # then set DB_PASSWORD inside .env
docker compose up -d

# ...or create the DB manually:
# createdb campus_courier

# 2. Run the app. Flyway migrates the schema automatically on startup
#    (Hibernate only VALIDATES — it never creates tables).
#    Defaults read DB_URL / DB_USERNAME / DB_PASSWORD, else localhost.
./mvnw spring-boot:run

# 3. Same, but with SQL logging to learn what Hibernate is doing:
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

App: http://localhost:8080 · Swagger UI: http://localhost:8080/swagger-ui.html

## API cheat sheet (Phase 3: parcel management)

```bash
# Register a parcel → 201 Created + Location header
curl -X POST http://localhost:8081/api/parcels \
  -H 'Content-Type: application/json' \
  -d '{"parcelType":"DOCUMENT","senderName":"Ama","recipientName":"Kofi",
       "pickupLocation":"Hall A","destination":"Library","weight":2.0}'

# List all parcels
curl http://localhost:8081/api/parcels

# Get one by UUID
curl http://localhost:8081/api/parcels/<uuid>

# Track by code
curl http://localhost:8081/api/parcels/track/CC-XXXXXXXX

# Update editable delivery details
curl -X PUT http://localhost:8081/api/parcels/<uuid> \
  -H 'Content-Type: application/json' \
  -d '{"senderName":"Yaw","recipientName":"Esi","pickupLocation":"Gate",
       "destination":"Faculty","weight":3.0}'

# Delete → 204 No Content
curl -X DELETE http://localhost:8081/api/parcels/<uuid>

# Assign a rider → 200 (parcel becomes ASSIGNED, rider unavailable)
curl -X POST http://localhost:8081/api/parcels/<parcelUuid>/assign/<riderUuid>
```

## Tracking & status cheat sheet (Phase 5)

Lifecycle: `PENDING → ASSIGNED → PICKED_UP → IN_TRANSIT → DELIVERED`,
with `CANCELLED` allowed from any non-terminal state. `DELIVERED` and
`CANCELLED` are terminal. Assignment happens only via the endpoint
above; every other move goes through the status endpoint (each move
writes one history row; terminal moves free the rider when idle).

```bash
# Advance status (description optional, max 500 chars)
curl -X PATCH http://localhost:8081/api/parcels/<uuid>/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"PICKED_UP","description":"Collected from Hall A"}'

# Full history, oldest first
curl http://localhost:8081/api/parcels/<uuid>/history

# Tracking view: parcel + rider (if any) + full history
curl http://localhost:8081/api/parcels/track/CC-XXXXXXXX \
  -H 'Authorization: Bearer <token>'
```

## Security & roles cheat sheet (Phase 7)

JWT bearer auth. Public: `POST /api/auth/register` (always CUSTOMER),
`POST /api/auth/login`, Swagger. Everything else needs a token; roles
are enforced with `@PreAuthorize` plus service-level ownership checks
(customers see only their own parcels — others get 404 so IDs cannot
be probed; riders touch only assigned parcels).

| Role | Can |
|---|---|
| CUSTOMER | create parcels, list/track own parcels + history, request pricing |
| RIDER | view own profile + own parcels, advance assigned-parcel statuses |
| ADMIN | everything: parcels, riders, assignments, users, rider provisioning |

```bash
# Register + log in (save the accessToken)
curl -X POST http://localhost:8081/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Ama Serwaa","email":"ama@example.com","password":"password123"}'
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ama@example.com","password":"password123"}' | python3 -c "import json,sys; print(json.load(sys.stdin)['accessToken'])")

# Authenticated call
curl http://localhost:8081/api/parcels -H "Authorization: Bearer $TOKEN"

# Own profile
curl http://localhost:8081/api/auth/me -H "Authorization: Bearer $TOKEN"

# First admin (local dev only): set ADMIN_EMAIL/ADMIN_PASSWORD in .env,
# start the app once — an ADMIN is created if none exists. Then, as admin:
curl -X POST http://localhost:8081/api/admin/riders \
  -H "Authorization: Bearer $ADMIN_TOKEN" -H 'Content-Type: application/json' \
  -d '{"fullName":"Yaw Mensah","phoneNumber":"0244123456",
       "email":"yaw@example.com","password":"riderpass123"}'
# → creates the RIDER login AND links it to a dispatch profile.
# No public endpoint can create ADMIN/RIDER accounts (register ignores roles).
```

Environment: `JWT_SECRET` (required in production, ≥32 chars; dev
default logs a warning), `ADMIN_EMAIL`/`ADMIN_PASSWORD` (local bootstrap
only). Tokens live 1h (`jwt.expiration-ms`); there are no refresh
tokens in this MVP — recommended follow-up is short access tokens +
rotating, revocable refresh tokens stored hashed server-side. In
Swagger UI: Authorize button → paste the raw access token.

> Security-limitation notes: ownership checks compare the account email
> (stable unique identity); history rows are immutable; deletes of
> riders with live parcels/history return 409 instead of touching data.

## Pricing cheat sheet (Phase 6)

Formula (all BigDecimal, 2dp HALF_UP): `base = handling + weight×₦200/kg +
distance×₦100/km`; express adds `25% × base`; standard adds nothing.
The handling fee always comes from the parcel's polymorphic
`calculateHandlingFee()` — never duplicated, never sent by the client.

```bash
# Itemized quote for a stored parcel
curl -X POST http://localhost:8081/api/pricing/calculate \
  -H 'Content-Type: application/json' \
  -d '{"parcelId":"<uuid>","distanceInKm":8.0,"express":true}'

# Current rates (same values the calculator uses)
curl http://localhost:8081/api/pricing/rates
```

Example — BULK parcel (handling ₦3000), 2.5 kg, 8 km, express:
weight 2.5×200 = ₦500, distance 8×100 = ₦800 → base ₦4300,
surcharge 25% = ₦1075 → **total ₦5375** (standard: ₦4300).

> Pricing-limitation note: quotes are computed live and are NOT stored.
> If rates change later, old quotes cannot be reconstructed. The
> recommended follow-up is persisting `quotedTotal + quotedAt + a rate
> snapshot` on the parcel at assignment time.

## Rider & dispatch cheat sheet (Phase 4)

```bash
# Register a rider → 201 (always starts available)
curl -X POST http://localhost:8081/api/riders \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Yaw Mensah","phoneNumber":"0244123456"}'

# List riders / only free riders
curl http://localhost:8081/api/riders
curl http://localhost:8081/api/riders/available

# Rider details, update, parcels of a rider
curl http://localhost:8081/api/riders/<uuid>
curl -X PUT http://localhost:8081/api/riders/<uuid> \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Yaw Mensah","phoneNumber":"0277777777"}'
curl http://localhost:8081/api/riders/<uuid>/parcels

# Delete → 204 (refused with 409 while the rider owns active
# parcels or protected parcel history)
curl -X DELETE http://localhost:8081/api/riders/<uuid>
```

`parcelType` is `DOCUMENT`, `FRAGILE` or `BULK` (anything else → 400).
New parcels start `PENDING`; `trackingId`, `status` and fees are set by
the backend. Every response carries `handlingFee` + `totalFee` (flat
₦500 / ₦1500 / ₦3000 per type — runtime polymorphism, no if/else).
Status transitions and rider assignment arrive in later phases.
Errors always look like
`{"timestamp":"...","status":404,"error":"Not Found","message":"...","path":"..."}`.

## Fee formulas (runtime polymorphism)

`Parcel.calculateFee()` is abstract; each subclass overrides it:

| Type | Formula |
|------|---------|
| DocumentParcel | 500 flat |
| FragileParcel | 1500 flat |
| BulkFreight | 3000 flat |

Calling `parcel.calculateFee()` / `calculateHandlingFee()` executes the
subclass version — no `if/else` in the service (type selection for
*construction* lives in the dedicated `ParcelFactory`).

## Project layout

```
com.campuscourier
├── config/          # OpenAPI (Swagger), CORS for React
├── parcel/
│   ├── model/       # Parcel (abstract entity) + 3 subclasses + enums
│   ├── dto/         # Request/response JSON shapes (validation lives here)
│   ├── repository/  # Spring Data JPA interface (no SQL written by hand)
│   ├── service/     # Business logic (fee, tracking numbers, status)
│   └── controller/  # REST endpoints under /api/v1/parcels
└── common/exception # ApiError + 404/400 handler (clean JSON errors)
```

Why DTOs? Entities map to the database; DTOs map to JSON. Keeping them
separate means you can change the DB without breaking the React app.

## Tests

```bash
./mvnw test   # H2 in PostgreSQL mode: runs the REAL Flyway migrations,
              # then Hibernate validates entities against them.
```

### Testing against REAL PostgreSQL (recommended before production)

The automated suite uses H2 in PostgreSQL-compatibility mode — portable,
but not proof of PostgreSQL compatibility (no Docker here, so
Testcontainers cannot run in this environment). Run this repeatable
procedure on any machine with Docker before shipping:

```bash
# 1. Start the real database
cp .env.example .env   # set a strong DB_PASSWORD inside
docker compose up -d && sleep 8

# 2. Boot the app against it (Flyway migrates, Hibernate validates)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
#    Expect: "Successfully applied N migration(s)" and no validation errors.
#    Swagger: http://localhost:8080/swagger-ui.html

# 3. Exercise the full workflow (register → parcel → admin → rider →
#    assign → pickup → transit → delivered → track), e.g. with the
#    curl recipes in the cheat sheets above, plus one negative case
#    per status code (400 invalid body, 401 no token, 403 wrong role,
#    404 unknown id, 409 double-assign).

# 4. Shut down cleanly (data persists in the pgdata volume)
docker compose down
```

Covers: fee polymorphism (`ParcelTest`), constructor validation, rider
defaults, repository persistence + discriminators + rider link + tracking
uniqueness (`ParcelRepositoryTest`, `DispatchRiderRepositoryTest`),
service logic with Mockito (`ParcelServiceTest`), HTTP layer with
MockMvc (`ParcelControllerTest`), Spring context
(`CampusCourierApplicationTests`).

## Deploying to Render (monorepo: backend + DB + frontend)

Render auto-detects only ONE service per repo, and it has **no native
Java runtime** — so the backend must be an explicit Docker service.
`render.yaml` at the repo root declares all three resources; `Dockerfile`
builds the API (`server.port` follows Render's `$PORT`, `/actuator/health`
is the health check).

```bash
# Easiest: Dashboard → New → Blueprint → select this repo, then fill the
# prompted secrets (DB_URL as a jdbc: URL — see render.yaml comments).
```

Manual alternative (no Blueprint):
1. **PostgreSQL**: New → PostgreSQL. Copy the External Database URL,
   convert `postgres://…` → `jdbc:postgresql://…?sslmode=require`.
2. **Backend**: New → Web Service → *Docker* runtime, Root Directory `.`.
   Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (generate),
   `CORS_ALLOWED_ORIGINS=https://<frontend>.onrender.com`.
3. **Frontend**: New → Static Site, Root Directory
   `campus-courier-frontend`, Build `npm ci && npm run build`,
   Publish `dist`, with `VITE_API_BASE_URL=https://<api>.onrender.com/api`.
4. After the API URL is known, update the frontend env var and redeploy
   the frontend once (Vite bakes env vars in at build time).

## React integration

All endpoints return JSON. CORS allows `http://localhost:3000` (CRA)
and `http://localhost:5173` (Vite) by default; override with the
`CORS_ALLOWED_ORIGINS` env var in production (comma-separated, no `*`).
Errors always look like
`{"timestamp":"...","status":404,"error":"Not Found","message":"...","path":"/api/..."}`.
