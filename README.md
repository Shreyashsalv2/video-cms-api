# video-cms-api

A REST API for a video content-management system, the kind of backend behind a streaming app's admin panel. Built with **Java 21, Spring Boot 3, Spring Data JPA (Hibernate) and MySQL**.

**API docs (live):** https://video-cms-api.vercel.app · **Postman collection:** [`postman/video-cms-api.postman_collection.json`](postman/video-cms-api.postman_collection.json)

[![CI](https://github.com/Shreyashsalv2/video-cms-api/actions/workflows/ci.yml/badge.svg)](https://github.com/Shreyashsalv2/video-cms-api/actions/workflows/ci.yml)

## Features
- **Videos and categories.**
  - Videos have a title, description, duration, HLS stream URL, release date and category.
  - Categories have unique names.
- **Draft → published workflow.**
  - New videos start as drafts.
  - A video can only be published when it has an `.m3u8` HLS URL and a positive duration.
  - Editing a published video can't remove what it needs.
- **Public endpoints** return only published videos, with title search, category filter and pagination (page size capped at 50).
- **Admin endpoints** (`/api/admin/**`) need a JWT from `POST /api/auth/login`.
  - The admin password is set by an environment variable and kept only as a BCrypt hash.
  - Tokens are HS256-signed and expire after 60 minutes.
- **Errors** come back as consistent JSON (RFC 7807 problem details), with per-field validation messages.
- **Swagger UI** at `/swagger-ui.html` when running; OpenAPI spec at `/v3/api-docs`.

## Endpoints
| Method | Path | Access |
|---|---|---|
| POST | `/api/auth/login` | public: returns a JWT |
| GET | `/api/videos?q=&categoryId=&page=&size=` | public: published only |
| GET | `/api/videos/{id}` | public: published only |
| GET | `/api/categories` | public |
| GET / POST | `/api/admin/videos` | admin: list (any status, filters) / create draft |
| GET / PUT / DELETE | `/api/admin/videos/{id}` | admin |
| POST | `/api/admin/videos/{id}/publish`, `/unpublish` | admin |
| POST | `/api/admin/categories` | admin |

## Project structure
```
src/main/java/com/shreyash/videocms/
  video/      Video entity, VideoStatus, repository (JPQL search), service (business rules), controller, DTOs
  category/   Category entity, repository, controller
  auth/       login endpoint, admin credential check
  security/   JWT issue/verify, filter that reads the Bearer token, Spring Security rules
  common/     exception handler, page response, demo data on first start
```
The layers are kept separate on purpose. Controllers only handle HTTP, `VideoService` holds the rules (what may be published, what the public may see), and repositories handle MySQL through JPA. Tables are created from the entity classes (`ddl-auto: update`).

## Run it
```bash
docker compose up --build          # MySQL 8.4 + the API on http://localhost:8080
```
Then open http://localhost:8080/swagger-ui.html, or import the Postman collection and run it top to bottom: login, create, publish, search, validation error, delete.

Without Docker: start MySQL, set `DB_URL`, `DB_USER` and `DB_PASSWORD`, then run `mvn spring-boot:run`.

## Tests
```bash
mvn verify          # needs MySQL reachable via DB_URL (CI starts one as a service)
```
21 tests:
- **`VideoServiceTest`** (JUnit 5 + Mockito, 9 tests): publish rules, unknown category, drafts hidden from public, editing a published video.
- **`JwtServiceTest`** (5 tests): round trip, tampered token, wrong secret, expired token, short secret refused.
- **`ApiFlowTest`** (MockMvc + Spring Security + JPA + real MySQL, 7 tests): 401 without a token, wrong password, the full draft → publish → search → unpublish → delete flow, per-field validation errors, duplicate category, page-size cap. It also writes the OpenAPI spec used by the docs page.

GitHub Actions runs `mvn verify` against a MySQL 8.4 service container and builds the Docker image on every push.

## Not included
- A frontend
- Video upload or transcoding: the API stores HLS URLs from a CDN
- Multiple user accounts

## License
MIT
