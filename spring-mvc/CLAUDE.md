# spring-mvc - "Places I'd Like to Visit"

A collaborative travel wishlist. Users search for cities, pick one, and add it to a shared list. All connected users see new destinations appear in real time via WebSocket.

## Tech Stack

- **Java 21**, **Spring Boot 4.0.6**, **Gradle 9.4.1**
- **Spring MVC** - blocking servlet stack; a 1-1 port of `spring-reactive` with the same API, so the same frontends work against either
- **Spring Data JDBC + MySQL** - `JdbcClient` for hand-written SQL; Flyway runs migrations on the same datasource
- **Spring WebSocket** - servlet WebSocket; `DestinationEvent`s arrive via `ApplicationEventPublisher`
- **Spring for GraphQL** - query/mutation API alongside REST; GraphiQL at `/graphiql`
- **Spring Security OAuth2 Client** - M2M client credentials for outbound authenticated calls
- **Lombok** - `@Data`, `@Builder`, `@Slf4j` on all components
- **SpringDoc OpenAPI** - Swagger UI at `/swagger-ui.html`, spec at `/v3/api-docs`
- **Spring AI MCP Server (WebMVC, SYNC)** - exposes app features as MCP tools at `/mcp`
- **Spring AI Anthropic + ChatClient** - powers the in-app AI assistant at `POST /api/assistant/chat`

## Code Standards

- Don't add comments unless there is something that needs further explanation as to why something was done. Stay as terse as possible.
- Use var when allowed
- Don't use special characters in the code. For example: ← should just be <-, - would just be -.

## Package Structure

```
com.tiltedev.springmvc/
├── config/         WebSocketConfig, RestClientConfig, SecurityConfig, JdbcConfig, JacksonConfig, OpenApiConfig
├── controller/     REST controllers + GlobalExceptionHandler
├── filter/         RequestLoggingFilter, GatewayAuthenticationFilter
├── graphql/        GraphQL controller (@QueryMapping, @MutationMapping)
├── mcp/            TravelMcpTools - wraps services as MCP tools (@McpTool)
├── websocket/      LiveUpdateWebSocketHandler
├── service/        Business logic (incl. AuthService) + external API services + BlockingHttpClient (only place that calls RestClient)
├── repository/     DestinationRepository, CountryRepository (Spring Data JDBC), UserRepository, RoleRepository, LocationRepository (Spring Data JDBC aggregates), DestinationCountryRepository (JdbcClient join)
├── model/          every data type; the folder is chosen by where its data comes from or goes to
│   ├── entity/     Destination, Country, User, Role, Location (+ child rows UserRole, UserLocation, RolePermission) - one class per table (Spring Data JDBC)
│   ├── request/    *Request - validated inbound objects from our clients
│   ├── response/   *Response - outbound objects to our clients (the API contract)
│   ├── projection/ DestinationWithCountry, AppUser - read from our DB but not a table (joins, assembled principals)
│   ├── result/     *Result - raw response shapes from third-party APIs
│   └── event/      DestinationEvent, PendingDeleteConfirmation - pushed to subscribers (WebSocket, SSE)
└── exception/      ApiException hierarchy (9 typed exceptions)
```

## Database

Flyway migrations in `src/main/resources/db/migration/`:

## External APIs (all free, no key required)

| API                  | Base URL                               | Used by                                                        |
| -------------------- | -------------------------------------- | -------------------------------------------------------------- |
| Open-Meteo Geocoding | `https://geocoding-api.open-meteo.com` | `CitySearchService`, `WeatherService`                          |
| Open-Meteo Forecast  | `https://api.open-meteo.com`           | `WeatherService`                                               |
| REST Countries       | `https://restcountries.com`            | `CitySearchService`, `CountryApiService`, `CountrySyncService` |
| Open Notify (ISS)    | `http://api.open-notify.org`           | `IssService`                                                   |

### Sequential API call patterns

**City search** (`CitySearchService.search`): geocode the query on Open-Meteo, then fetch each result's country from REST Countries (falls back to the geocoding data if enrichment fails).

**Weather** (`WeatherService.getWeatherByCity`): geocode the city, then fetch the forecast for its coordinates.

## WebSocket

**Endpoint:** `ws://localhost:8080/ws/destinations`

Every connected session receives:

1. **CRUD events** - `DestinationService` publishes a `DestinationEvent` on every create/delete; `LiveUpdateWebSocketHandler` broadcasts it
2. **ISS position** - a `@Scheduled` task polls Open Notify every `app.iss.poll-interval` (`application.yml`, default 30s) and broadcasts it while at least one session is connected

Event JSON shape:

```json
{ "action": "CREATED", "destination": { "id": 1, "cityName": "Tokyo", ... } }
```

Controllers have no knowledge of WebSocket.

## GraphQL

GraphiQL: http://localhost:8080/graphiql

Queries: `destinations`, `destination(id)`
Mutations: `addDestination(cityName, countryCode, latitude, longitude, addedBy)`, `removeDestination(id)`

## MCP Server

`mcp/TravelMcpTools` wraps existing services (not controllers) as `@McpTool` methods, so an MCP client (e.g. Claude) can drive the app directly. Server type is `SYNC`, so tools return plain values - configured via `spring.ai.mcp.server.*` in `application.yml`.

Tools: `search_cities`, `get_weather`, `get_country`, `get_iss_position`, `list_destinations`, `add_destination`, `remove_destination`.

Endpoint: `http://localhost:8080/mcp` (streamable HTTP transport).

## AI Assistant

`POST /api/assistant/chat` - `{ conversationId, message, apiKey }` in, `text/event-stream` out.
Backs the chat widget in vue-app. **Bring-your-own-key**: there is no server-side default
Anthropic key. `apiKey` comes from the caller's browser (`useUserStore.aiApiKey` on the frontend)
and is required on every request (`@NotBlank`) - the app has no auth/sessions to hang a
per-user server-stored key off of, so this follows the same pattern as `addedBy`: a
client-remembered value, not an account. `AnthropicChatAutoConfiguration` is excluded via
`spring.autoconfigure.exclude` in `application.yml` so no dangling keyless `AnthropicChatModel`
bean gets created at startup.

- `ai/AssistantTools.java` - `@Tool`-annotated methods Spring AI's `ChatClient` calls directly. Same services as `mcp/TravelMcpTools`, called synchronously.
- `remove_destination` is deliberately **not** a directly-callable tool here (unlike the MCP
  server, which does expose a real one for trusted external clients). `propose_remove_destination`
  only looks up the destination and stashes a `PendingDeleteConfirmation` onto a `ToolContext`
  map keyed by `AssistantTools.PENDING_DELETE_CONFIRMATIONS_KEY` - `AiChatService` reads that
  list back after the model's turn and emits it as a `confirm-delete` SSE event. The frontend
  renders a confirm button that calls `DELETE /api/destinations/{id}` directly; the AI never
  performs the delete itself.
- `ai/AssistantChatClientFactory.java` - builds a fresh `ChatClient` **per request**, not a
  singleton bean: `forApiKey(String)` constructs `AnthropicChatOptions` + `AnthropicChatModel`
  straight from the caller's key (`ChatClient.builder(chatModel)` - no dependency on any
  autoconfigured `ChatClient.Builder`), then wires in the system prompt, `AssistantTools`, and a
  `MessageChatMemoryAdvisor` (using the `ChatMemory` bean auto-configured by
  `spring-ai-autoconfigure-model-chat-memory`, in-process/non-persistent, unrelated to the
  per-request model).
- `service/AiChatService.java` - Spring AI's streaming API is Reactor-based regardless of web stack, so `chatClient.prompt()...stream().content()` is bridged onto an `SseEmitter` (subscribed on `boundedElastic`): `event: token` frames, then any pending delete confirmations as `event: confirm-delete` (JSON `PendingDeleteConfirmation`). A failure emits an `event: error` frame instead of an HTTP error, since headers are already sent. A bad/expired key surfaces the same way.
- `ChatRequest.apiKey` is `@ToString.Exclude` so it can never leak into a stray `log.debug("{}",
  request)`-style call; `RequestLoggingFilter` only ever logs method/URI/status, never bodies.

## OpenAPI / Swagger

Swagger UI: http://localhost:8080/swagger-ui.html
OpenAPI spec: http://localhost:8080/v3/api-docs

Metadata (title/description) is set in `config/OpenApiConfig`. Controllers need no extra annotations to show up - springdoc scans `@RestController` beans automatically.

## HTTP Client - BlockingHttpClient

`service/BlockingHttpClient` is the **only** place that calls `RestClient.get/post/put/delete`. All services inject and use it. It provides:

- Per-call `DEBUG` request/response logging
- `WARN` on 4xx, `ERROR` on 5xx and connection failures
- Typed exception mapping per status code, timeouts and malformed bodies
- Exponential backoff retry on transient failures (`app.http-client.retry.*`)
- Request id propagated from `RequestLoggingFilter` through the SLF4J MDC (`requestId`)
- Timeouts come from the `RestClient` request factory in `RestClientConfig` (`app.http-client.timeout`)

```bash
./gradlew bootRun
```

Requires a local MySQL on `localhost:3306` (`docker compose up`). The `spring_mvc` database is created on first start (`createDatabaseIfNotExist`) and Flyway builds the schema. Override with `SPRING_DATASOURCE_URL`.

Port 8080 and the API are identical to `spring-reactive`, so run one backend at a time against the same frontends.
