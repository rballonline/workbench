# Security flow (simulated smart card)

Stateless: identity is re-derived from the "card" on every request. No session, no token.

```mermaid
sequenceDiagram
    participant UI as Angular app
    participant F as CardAuthenticationFilter
    participant R as CardReader (simulated)
    participant D as AccessService (MySQL)
    participant C as Controller (@RequirePermission)

    UI->>F: GET /api/me
    F->>R: readCardId(exchange)
    R-->>F: "alice" (app.auth.simulated-card-id)
    F->>D: findByCardId("alice")
    D-->>F: AppUser(roles -> permissions, from DB)
    F->>C: continue, SecurityContext = alice + authorities
    C-->>UI: 200 { id, name, roles, permissions }

    UI->>F: DELETE /api/destinations/1
    F->>R: readCardId(exchange)
    R-->>F: "bob"
    F->>D: findByCardId("bob")
    D-->>F: AppUser(VIEWER)
    F->>C: continue, SecurityContext = bob
    Note over C: needs destination:delete, bob lacks it
    C-->>UI: 403
```

Outcomes: no card or unknown card -> 401 on `/api/**`; known user without the permission -> 403.

## Swapping in a real card

Replace `SimulatedCardReader` with a `CardReader` that reads the client certificate subject from the mTLS
connection (or from a header set by a trusted reverse proxy that strips client-supplied copies).
Nothing else changes.

## Where the data lives

| Thing | Where | Editable at runtime |
| --- | --- | --- |
| Permissions (`DESTINATION_READ`, ...) | `Permission` enum in code | No - annotations reference them |
| Roles, role -> permission | `app_role`, `role_permission` tables | Yes, admin screen |
| Users, user -> role | `app_user`, `user_role` tables | Roles yes; users are seeded (V3 migration) |

Permissions are looked up from the DB on every request (stateless, no cache), so an admin edit takes effect on the
next request. Add a short-TTL cache if that query load matters.

Guards: `ADMIN` cannot lose `PERMISSIONS_MANAGE`, and nobody can change their own roles.

## Trying other users

`SIMULATED_CARD_ID=bob ./gradlew bootRun` (alice = ADMIN, bob = VIEWER, carol = EDITOR).

## Pieces

| Piece | Role |
| --- | --- |
| `CardReader` | Where the card id comes from (simulated by config) |
| `AccessService` | Reads users/roles/permissions; admin edits |
| `CardAuthenticationFilter` | Builds the Spring Security `Authentication` per request |
| `@RequirePermission(permission = ...)` | Meta-annotation over `@PreAuthorize`; enforced per endpoint |
| `GET /api/me` | Current user's roles/permissions for the UI |
| `/api/admin/**` | Edit screen backend; requires `PERMISSIONS_MANAGE` |
