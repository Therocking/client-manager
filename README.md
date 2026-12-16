# User Management App

Full-stack app to manage users and their addresses.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 25, Spring Framework 6.2, Jersey 3.1 (JAX-RS), Spring Data JPA/Hibernate, Maven |
| Database | PostgreSQL 16 + Flyway migrations |
| API docs | Swagger UI + OpenAPI (swagger-core) |
| Runtime | Tomcat 10.1 (`ROOT.war`) |
| External services | Zippopotam (REST), CountryInfoService (SOAP) |
| Frontend | SvelteKit 2 + TypeScript (Vite), pnpm |
| Tests | JUnit 5 + Mockito, Testcontainers (real PostgreSQL) |
| Infra | Docker, Docker Compose |
| CI | GitHub Actions |

## Architecture

The backend follows **Clean Architecture** with a code-only **CQRS** split:

```
domain/        → entities (User, Address) + repository and gateway interfaces
application/
  command/     → write operations (@Transactional)
  query/       → read operations (readOnly)
infrastructure/
  persistence/ → Spring Data JPA adapters
  external/    → REST and SOAP clients for external services
  web/         → Jersey resources, DTOs, exception mappers
```

Controllers call either a `*CommandService` or a `*QueryService`, never both in one handler.

## API

Base URL: `http://localhost:8080`  
Swagger UI: `http://localhost:8080/swagger-ui.html`  
OpenAPI document: `http://localhost:8080/api/openapi.json`

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/users` | List all users |
| POST | `/api/v1/users` | Create a user |
| GET | `/api/v1/users/{id}` | Get user with addresses |
| PUT | `/api/v1/users/{id}` | Update a user |
| DELETE | `/api/v1/users/{id}` | Delete a user (cascades addresses) |
| POST | `/api/v1/users/{id}/addresses` | Add an address |
| PUT | `/api/v1/users/{id}/addresses/{addrId}` | Update an address |
| DELETE | `/api/v1/users/{id}/addresses/{addrId}` | Delete an address |
| GET | `/api/v1/countries/{isoCode}` | Country data from the public SOAP service CountryInfoService (HTTP only) |
| GET | `/api/v1/countries/{isoCode}/postal-codes/{postalCode}` | Places for a postal code from the public REST API Zippopotam |

The SOAP client is generated at build time by `wsimport` from the bundled WSDL.

Errors are returned as JSON `{status, error, message, timestamp}`: `400` validation or malformed/missing body, `404` not found, `409` conflicting data (e.g. duplicate email), `502` external service failure, `500` anything else.

### Configuration

Set in `backend/src/main/resources/application.properties` via environment variables:

| Variable | Default |
|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `usersdb` |
| `DB_USER` / `DB_PASSWORD` | `postgres` / `postgres` |
| `CORS_ALLOWED_ORIGINS` | none, required |
| `POSTAL_CODE_API_URL` | `https://api.zippopotam.us` |
| `COUNTRY_INFO_URL` | CountryInfoService endpoint at `webservices.oorsprong.org` |

## Running locally

### With Docker Compose

```bash
docker compose up --build
```

- Frontend: http://localhost:8081
- Backend / Swagger: http://localhost:8080/swagger-ui.html

### Backend only (needs a running PostgreSQL)

```bash
cd backend
CORS_ALLOWED_ORIGINS=http://localhost:5173 mvn jetty:run
```

### Frontend only

Run on Linux or WSL — pnpm requires symlink support not available on Windows NTFS mounts.

```bash
cd frontend
pnpm install
pnpm dev
```

## Running tests

Unit tests (JUnit 5 + Mockito) stub the external services locally. Integration tests spin up a real PostgreSQL container via Testcontainers and are skipped without Docker. `mvn verify` runs both.

```bash
cd backend
mvn verify
```

## Frontend pages

| Route | View |
|---|---|
| `/` | User list with Edit and Delete per row |
| `/users/new` | Create user |
| `/users/:id` | User detail with address list (Edit/Delete per address) |
| `/users/:id/edit` | Edit user |
| `/users/:id/addresses/new` | Add address |
| `/users/:id/addresses/:addrId/edit` | Edit address |
