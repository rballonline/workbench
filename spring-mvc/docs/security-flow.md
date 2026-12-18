# Security flow (gateway-supplied identity)

Stateless: identity is re-derived from gateway headers on every request. No session, no token.

```mermaid
sequenceDiagram
    participant UI as Angular app
    participant F as GatewayAuthenticationFilter
    participant R as GatewayHeaders
    participant D as AuthService (MySQL)
    participant C as Controller (@RequirePermission)

    UI->>F: GET /api/me
    F->>R: read(request)
    R-->>F: "alice" (X-User-Id header)
    F->>D: findPermissions("alice")
    D-->>F: AppUser(roles -> permissions, from DB)
    F->>C: continue, SecurityContext = alice + authorities
    C-->>UI: 200 { id, name, roles, permissions }

    UI->>F: DELETE /api/destinations/1
    F->>R: read(request)
    R-->>F: "bob"
    F->>D: findPermissions("bob")
    D-->>F: AppUser(VIEWER)
    F->>C: continue, SecurityContext = bob
    Note over C: needs destination:delete, bob lacks it
    C-->>UI: 403
```

Outcomes: no user-id header or unknown user -> 401 on `/api/**`; known user without the permission -> 403.

## Where the identity comes from

In the real deployment a gateway authenticates the smart card and adds headers to every request: `X-User-Id` (required), `X-First-Name`, `X-Last-Name`, `X-Display-Name`, `X-Email`, `X-Roles` (JSON string array, e.g. `["ADMIN"]`; anything else means no roles). Roles are informational; permissions are looked up in the DB by user id. The browser never
sets it, which is why it is absent in the dev tools Network tab. Here the dev proxies play the gateway:

- Vite (`vue-app/vite.config.*`), Angular (`angular-app/proxy.conf.js`): `USER_ID=bob npm run dev` / `USER_ID=bob npm start`
- Docker (`vue-app/nginx.conf`): `proxy_set_header X-User-Id alice;`

A proxy-set header replaces whatever the browser sent. Header names are under `app.auth.headers.*`; user id is `app.auth.headers.user-id` (`X-User-Id`).

**Demo-only weakness:** the backend trusts the header, so anyone who can reach `:8080` directly can send
`X-User-Id: alice`. That is safe only if the gateway is the sole way in and strips client-supplied copies.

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

Restart the front end with `USER_ID=bob` (alice = ADMIN, bob = VIEWER, carol = EDITOR). Direct calls: `curl -H 'X-User-Id: bob' localhost:8080/api/me`.

## Pieces

| Piece | Role |
| --- | --- |
| `GatewayHeaders` / `GatewayUser` | Reads the gateway headers into one identity record |
| `AuthService` | Reads users/roles/permissions/locations; admin edits |
| `GatewayAuthenticationFilter` | Builds the Spring Security `Authentication` per request |
| `@RequirePermission(permission = ...)` | Meta-annotation over `@PreAuthorize`; enforced per endpoint |
| `GET /api/me` | Current user's roles/permissions for the UI |
| `/api/admin/**` | Edit screen backend; requires `PERMISSIONS_MANAGE` |
