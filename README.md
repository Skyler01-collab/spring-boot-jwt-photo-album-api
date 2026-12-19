# 📸 Photo Album REST API — Spring Boot, Spring Security & JWT

A stateless REST API built with **Spring Boot 4** where users register, log in, and manage their own private photo albums. Access is protected with **JWT bearer tokens (RS256)** using Spring Security's **OAuth2 Resource Server**, with **role-based authorization** and **per-user data ownership checks**. Fully documented and testable through **Swagger UI**.

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen)
![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT%20%7C%20OAuth2%20Resource%20Server-blue)
![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D)
![Tests](https://img.shields.io/badge/Tests-67%20Passing-success)
![CI](https://github.com/Skyler01-collab/spring-boot-jwt-photo-album-api/actions/workflows/ci.yml/badge.svg)

<!-- Add a Swagger UI screenshot here, e.g. ![Swagger UI](docs/swagger-ui.png) -->

---

## 🔐 Security Overview

Security is the core of this project. Here is exactly what is implemented.

### Authentication flow

```mermaid
sequenceDiagram
    participant C as Client (Swagger UI)
    participant A as POST /auth/token
    participant S as AccountService
    participant T as TokenService
    participant R as Protected endpoint

    C->>A: email + password
    A->>S: loadUserByUsername(email)
    S-->>A: user + BCrypt hash + authorities
    A->>A: AuthenticationManager verifies password
    A->>T: generateToken(authentication)
    T-->>C: signed JWT (RS256, 1 hour)
    C->>R: Authorization: Bearer JWT
    R->>R: Signature, expiry and scope validated
    R-->>C: 200 OK / 401 / 403
```

### What is implemented

| Area | Implementation |
|---|---|
| **Token type** | JWT, signed with **RS256** (RSA 2048-bit key pair) using Nimbus JOSE |
| **Token issuing** | `TokenService` builds claims: `iss`, `iat`, `exp` (1 hour), `sub` (email) and `scope` (the user's authorities) |
| **Token validation** | Spring Security **OAuth2 Resource Server** validates the signature and expiry on every request through a `JwtDecoder` |
| **Password storage** | **BCrypt** hashing via `BCryptPasswordEncoder`. Plain-text passwords are never stored |
| **Session handling** | **Stateless** (`SessionCreationPolicy.STATELESS`). No server-side sessions, and CSRF is disabled because the API does not use cookies |
| **Authorization** | Role-based rules in `SecurityConfig`. Authorities in the token become `SCOPE_ADMIN` and `SCOPE_USER` |
| **Data ownership** | Album and photo endpoints compare the token's user with the album owner and return **403 Forbidden** when they differ |
| **Input validation** | Bean Validation (`@Valid`, `@Email`, `@Size`, `@NotBlank`) on request DTOs |
| **API docs auth** | Swagger UI has an **Authorize** button (HTTP bearer scheme), so protected endpoints can be tested with a real token |

> **A note on "OAuth":** this project uses Spring Security's OAuth2 *Resource Server* support, meaning the API validates signed JWT bearer tokens the way an OAuth2-protected API does. The tokens are issued by the app itself. It is not a standalone OAuth2 Authorization Server and does not include social login.

### Endpoint access rules

| Endpoint | Access |
|---|---|
| `POST /auth/token` | Public. Returns a JWT for valid credentials |
| `POST /auth/users/add` | Public. Registers a new account with the `USER` role |
| `GET /auth/users` | `ADMIN` or `USER` |
| `GET /auth/profile` | Any authenticated user |
| `PUT /auth/users/{id}/update-authorities` | `ADMIN` only |
| `DELETE /auth/profile/delete` | Any authenticated user |
| `/album/**` (all album and photo endpoints) | Authenticated **and** must own the album |
| `/swagger-ui/**`, `/v3/api-docs/**`, `/db-console/**` | Open, for local development only |

---

## ✨ Features

- User registration and login with JWT
- Role-based access control (`USER`, `ADMIN`)
- Create, read, update and delete **albums**
- **Upload multiple photos** to an album (multipart, up to 10 MB)
- **Automatic thumbnail generation** (300 px wide, using imgscalr)
- Download original photos and thumbnails
- Layered architecture: Controller → Service → Repository → JPA entities
- DTO payloads that keep entities out of the API
- Centralized success and error message constants
- File logging with daily rolling (`appLog.log`)
- Spring Boot Actuator included
- Interactive API documentation with **Swagger UI (springdoc-openapi)**
- **Automated unit, slice, security, and end-to-end integration test suite (67 tests)**

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Language / Build | Java 17, Maven |
| Framework | Spring Boot 4.1.1 (Web MVC) |
| Security | Spring Security, OAuth2 Resource Server, Nimbus JOSE + JWT |
| Persistence | Spring Data JPA, Hibernate, H2 (file-based for dev, in-memory for tests) |
| API docs | springdoc-openapi 3.1.0 (Swagger UI) |
| Testing | JUnit 5, Mockito, MockMvc, Spring Security Test, `@DataJpaTest`, `@WebMvcTest`, `@SpringBootTest` |
| Utilities | Lombok, imgscalr, Bean Validation |

---

## 🚀 Getting Started

**Prerequisites:** JDK 17+ (Maven wrapper included, so Maven is not required).

```bash
git clone https://github.com/Skyler01-collab/spring-boot-jwt-photo-album-api.git
cd spring-boot-jwt-photo-album-api

# Linux / macOS
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

The app starts on **http://localhost:8080**.

| URL | Purpose |
|---|---|
| http://localhost:8080/swagger-ui/index.html | Swagger UI |
| http://localhost:8080/v3/api-docs | OpenAPI JSON |
| http://localhost:8080/db-console | H2 console (JDBC URL: `jdbc:h2:file:./db/db`) |

### Try it in Swagger UI

1. Open Swagger UI and call **`POST /auth/token`** with a seeded user:

   ```json
   { "email": "julian@gmail.com", "password": "password" }
   ```

2. Copy the `tokenString` value from the response.
3. Click **Authorize** (top right) and paste the token.
4. Call protected endpoints such as `GET /auth/profile` or `POST /album/albums/add`.

**Seeded demo accounts** (created on startup, demo use only):

| Email | Password | Roles |
|---|---|---|
| `skyler@gmail.com` | `password` | `USER` |
| `julian@gmail.com` | `password` | `ADMIN`, `USER` |

### Example with curl

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/token \
  -H "Content-Type: application/json" \
  -d '{"email":"skyler@gmail.com","password":"password"}' | jq -r .tokenString)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/auth/profile
```

---

## 🧪 Testing

The project includes **67 automated tests** organized across all application layers—unit tests, Spring slice tests, security tests, and full end-to-end integration tests.

### Test isolation & configuration

Tests activate the `test` profile (`@ActiveProfiles("test")`) using `src/test/resources/application-test.properties` so they never touch your local `./db/db` file or pollute `appLog.log`:

| Setting | Value | Purpose |
|---|---|---|
| `spring.datasource.url` | `jdbc:h2:mem:photoalbum_test;DB_CLOSE_DELAY=-1` | Fresh in-memory H2 database per test run |
| `spring.jpa.hibernate.ddl-auto` | `create-drop` | Schema built and torn down automatically |
| `spring.h2.console.enabled` | `false` | Disables web console during tests |
| `logging.file.name` | `target/test-appLog.log` | Keeps test logs inside `target/` |

### Test suite breakdown

| Layer | Annotation / Tooling | Test Classes | What Is Verified |
|---|---|---|---|
| **Security** | JUnit 5 + Nimbus JOSE | `JwtRoundTripTest` | RSA key pair generation, RS256 token signing, decoding, claims integrity, and expiry round-trips |
| **Repository** | `@DataJpaTest` | `AccountRepositoryTest`, `AlbumRepositoryTest`, `PhotoRepositoryTest` | Derived JPA queries, entity relationships, and persistence against in-memory H2 |
| **Service** | Mockito (`@ExtendWith`) | `AccountServiceTest`, `AlbumServiceTest`, `PhotoServiceTest`, `TokenServiceTest` | Business rules, password encoding, repository delegation (`save`, `findById`, `delete`), and JWT generation |
| **Controller** | `@WebMvcTest` + MockMvc + Spring Security Test | `AuthControllerTest`, `AlbumControllerTest` | HTTP status codes, JSON serialization/deserialization, Bean Validation errors, authentication, and authorization |
| **Integration** | `@SpringBootTest` + MockMvc | `ApiFlowIntegrationTest` | Full end-to-end request flow: login/register → obtain JWT → create album → access/delete resources |
| **Smoke Test** | `@SpringBootTest` | `SpringDemoWithRestApplicationTests` | Verifies the Spring application context loads cleanly |

### Running the tests

```bash
# Run the full test suite (Linux / macOS)
./mvnw test

# Run the full test suite (Windows)
mvnw.cmd test

# Run a single test class
./mvnw test -Dtest=AlbumControllerTest

# Run a single test method
./mvnw test -Dtest=AlbumServiceTest#delete_delegatesToRepository
```

**In IntelliJ IDEA:**
Right-click `src/test/java/com.example.springDemoWithRest` and select **Run 'Tests in 'com.example.springDemoWithRest''**.

### Bugs caught & fixed by the test suite

- **Unimplemented service methods:** Implemented missing repository delegations in `AlbumService.delete()`, `PhotoService.delete()`, and `AccountService.deleteByID()` / `findById()` that previously threw `UnsupportedOperationException`.
- **Null primitive deserialization on album creation:** Changed `AlbumViewDTO.id` from primitive `long` to wrapper `Long` so `POST /album/albums/add` accepts payloads without an `id` field under Spring Boot 4's strict Jackson settings (previously returned `400 Bad Request` instead of `201 Created`).
- **Logback 1.5.x pattern incompatibility:** Updated `logging.pattern.console` and `logging.pattern.file` in `application.properties` from `%c{1.}` to `%c{1}` to prevent `NumberFormatException` on startup in Spring Boot 4.1.1.

---

## 🗂️ Project Structure

```
src/
├── main/
│   ├── java/com/example/springDemoWithRest
│   │   ├── Controller/     REST controllers (Auth, Album, Home)
│   │   ├── Service/        Business logic (Account, Album, Photo, Token)
│   │   ├── Repository/     Spring Data JPA repositories
│   │   ├── Model/          JPA entities (Account, Album, Photo)
│   │   ├── Payload/        Request and response DTOs
│   │   ├── Security/       SecurityConfig, RSA key and JWKS setup
│   │   ├── config/         OpenAPI definition, seed data
│   │   └── util/           Constants and file/thumbnail helpers
│   └── resources/          application.properties, certs, static assets
└── test/
    ├── java/com/example/springDemoWithRest
    │   ├── Controller/     MockMvc controller slice tests
    │   ├── Repository/     @DataJpaTest persistence tests
    │   ├── Security/       JWT round-trip tests
    │   ├── Service/        Mockito unit tests
    │   ├── integration/    End-to-end API flow integration tests
    │   └── SpringDemoWithRestApplicationTests.java
    └── resources/
        └── application-test.properties
```

---

## 🛣️ Roadmap

Planned improvements, tracked honestly:

- [x] Unit, slice, security, and integration tests with Spring Security Test (`@WithMockUser`, JWT test support)
- [ ] Load the RSA signing key from external config or a secret store so tokens survive restarts (it is currently generated in memory at startup)
- [ ] Refresh tokens and token revocation
- [ ] Return `401` (instead of `400`) for failed logins, plus a global exception handler
- [ ] Restrict `GET /auth/users` to `ADMIN` only
- [ ] Rate limiting / lockout on `/auth/token`
- [ ] Configurable upload directory (currently inside `src/main/resources`)
- [ ] Dockerfile and `docker-compose`
- [ ] GitHub Actions CI (build and test)
- [ ] Optional: OAuth2 login with Google/GitHub, or Spring Authorization Server

---

<img width="7899" height="8400" alt="diagram" src="https://github.com/user-attachments/assets/08f42ca0-29c1-49ac-ad5c-d61b488b2239" />

## 📄 License

This is a personal portfolio project created for learning and demonstration purposes. No formal license is attached.
