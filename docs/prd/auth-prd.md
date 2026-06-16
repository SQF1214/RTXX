# Auth PRD

## 1. Document Purpose

This PRD describes the current implemented state of authentication and the
current-user endpoint. It is a simple JWT (RS256) login system with a single
seeded admin account.

When Auth requirements change, this document must be updated in the same change
set so it continues to describe the actual product behavior.

## 2. Product Scope

### In Scope

- Email + password login that returns a JWT access token.
- A current-user endpoint (`/users/me`).
- Server-side enforcement of the configured JWT algorithm (RS256).
- A seeded admin account on startup.
- Frontend login flow with token persistence and automatic logout on 401.

### Out of Scope in Current Implementation

- User self-registration.
- Refresh tokens (access token expiry requires re-login).
- Password change / reset.
- A server-side logout / token-revocation endpoint.
- Multiple roles or permission levels (only `admin` exists).
- MFA / two-factor authentication.

## 3. Endpoints

| Method | Path | Request | Response |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/login` | `email` (EmailStr), `password` (1–128 chars) | `access_token`, `token_type` (`bearer`), `expires_in` (seconds) |
| GET | `/api/v1/users/me` | (Authorization: Bearer) | `id`, `email`, `full_name`, `role`, `is_active` |

- Login returns a generic "Invalid email or password" error and does not
  distinguish between an unknown email and a wrong password.
- Both login and token validation check `is_active`.

## 4. JWT Configuration

| Item | Value | Source |
| --- | --- | --- |
| Algorithm | RS256 (explicitly pinned on verify) | `core/config.py`, `core/security.py` |
| Private key path | `/app/secrets/jwt_private.pem` (env-configurable) | `core/config.py` |
| Public key path | `/app/secrets/jwt_public.pem` (env-configurable) | `core/config.py` |
| Access token expiry | 60 minutes | `core/config.py` |

Token payload: `sub` (user id), `iat`, `exp`, and an optional `role` claim added
by the login endpoint. The verify path pins RS256 to reject `alg=none` attacks.

## 5. Password Storage

- Passwords are hashed with bcrypt via passlib (`hash_password` / `verify_password`
  in `core/security.py`).

## 6. User Model

| Field | Type | Notes |
| --- | --- | --- |
| `id` | int PK | |
| `email` | string(255) | unique, indexed, not null |
| `hashed_password` | string(255) | not null |
| `full_name` | string(255), nullable | |
| `role` | string(32) | default `admin` (no other roles defined) |
| `is_active` | bool | default true |
| `created_at` | datetime(tz) | server default now() |

There are no permission fields; access is gated by authentication only.

## 7. Seed Admin

On startup `scripts/seed.py` creates an admin account if the email does not
already exist:

- Email: `SEED_ADMIN_EMAIL` (default `admin@example.com`).
- Password: `SEED_ADMIN_PASSWORD` (default `admin12345`), stored hashed.
- Full name: `Administrator`; role: `admin`; active: true.

> SECURITY: the default seed password is for local/dev only and must be overridden
> via environment variables in any shared or production environment.

## 8. Frontend Flow

- Token + minimal user (`id`, `email`, `role`) are stored in a Zustand `persist`
  store (`localStorage` key `auth-store`).
- `lib/api.ts` attaches `Authorization: Bearer <token>` to requests.
- On a `401` response, `lib/api.ts` calls `logout()` to clear the local token and
  user.
- Login page: submit email + password → `POST /auth/login` → then `GET /users/me`
  → `setAuth(token, user)` → redirect to `/dashboard`.
- Logout is frontend-only (clears `localStorage`); there is no server-side logout.

## 9. Current Limitations

- No registration, refresh token, password change, or server-side logout.
- Single `admin` role; no granular authorization across modules or business scope.
- Access token expiry (60 min) forces re-login with no silent refresh.
