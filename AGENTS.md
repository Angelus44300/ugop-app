# AGENTS.md

This repository is a Spring Boot 3.3.5 application for the UGOP app. The root `AGENTS.md` was missing in the current checkout, so this file documents the project as it exists today.

## 1. Project structure

The application is organized by responsibility:

- `src/main/java/org/ugop/app/api/` — REST controllers, DTOs, and exception handling.
  - `api/controller/*Controller.java` exposes the HTTP API under `/api/v1/...`.
  - `api/exception/GlobalExceptionHandler.java` centralizes validation and business exceptions.
  - `api/dto/` contains request/response DTOs; many are Java records.
- `src/main/java/org/ugop/app/application/service/` — business logic services.
  - Services are Spring `@Service` beans and are injected into controllers using Lombok `@RequiredArgsConstructor`.
- `src/main/java/org/ugop/app/infrastructure/` — infrastructure concerns.
  - `persistence/` contains JPA entities and `JpaRepository` interfaces.
  - `security/` contains JWT and Spring Security config.
- `src/main/resources/` — YAML config and database migration setup.
- `src/test/java/` — Spring MVC and integration-style tests.

The app entry point is `org.ugop.app.UgopApplication` with a standard `@SpringBootApplication`.

## 2. Runtime architecture and data flow

Follow the project’s current layering pattern:

1. HTTP layer: `api/controller` classes expose endpoints.
2. Application layer: `application/service` classes contain business logic and transactions.
3. Persistence layer: `infrastructure/persistence` repositories persist entities.
4. Security layer: `infrastructure/security` handles JWT issuance and HTTP security rules.

Examples:

- `AuthController` -> `AuthService` -> `UserRepository`
- `MemberController` -> `MemberService` -> `MemberRepository` / `FamilyRepository`
- `RegistrationController` / `PlanningController` / `SubscriptionController` follow the same controller -> service -> repository pattern.

Do not introduce a new persistence layer or bypass service classes unless the change is explicitly required.

## 3. Security and auth conventions

Security is configured in `infrastructure/security/SecurityConfig.java`.

- JWT is used for authentication; the app exposes a stateless security filter chain.
- Public endpoints are explicitly whitelisted in `SecurityConfig`:
  - `/`
  - `/api/v1/auth/**`
  - `/error`
  - `/swagger-ui/**`
  - `/swagger-ui.html`
  - `/v3/api-docs/**`
- All other routes require authentication.
- Passwords are encoded with `BCryptPasswordEncoder`.

`JwtService` issues JWTs using `application.security.jwt.secret-key` and `application.security.jwt.expiration` from `application-dev.yaml`/`application.yaml`.

Auth-related business rules are implemented in `AuthService` and are intentionally domain-specific:

- external-user registration creates an activation token and marks the account inactive
- collaborator creation also uses activation tokens
- annual password renewal is enforced in September
- admin-only actions are guarded with `@PreAuthorize("hasRole('ADMIN')")` or `hasAnyRole(...)`

If you change auth behavior, keep the current token + activation model and role names consistent with `Role.java`.

## 4. Configuration and environment

Use the Spring profiles already in the repository:

- `application.yaml` sets the default profile to `dev` and server port `8080`.
- `application-dev.yaml` is the main local development config and sets PostgreSQL connectivity and Swagger UI.
- `application-local.yaml` disables Spring AI OpenAI auto-configuration for local usage.

Important runtime values:

- datasource defaults: PostgreSQL at `localhost:5432`, database `app_db`, user `app_user`
- JWT secret is read from `JWT_SECRET_KEY`
- Docker Compose defines a Postgres service and a backend service in `docker-compose.yml`

Common dev setup:

```bash
./gradlew bootRun
```

Or, if using Dockerized local infrastructure:

```bash
docker compose up --build
```

The repo also includes `.env.example` for local environment variables.

## 5. Build, test, and verification

Use Gradle from the project root:

```bash
./gradlew test
./gradlew build
./gradlew bootRun
```

The build file is `build.gradle.kts` and the project targets Java 21.

The test suite is JUnit 5-based and already includes controller tests such as:

- `src/test/java/org/ugop/app/api/controller/HomeControllerTest.java`

This project has a lightweight MVC testing style, often with `@WebMvcTest` + `MockMvc` and security filters disabled when not relevant.

## 6. Persistence and database conventions

The project uses Spring Data JPA with PostgreSQL and Flyway.

Key patterns:

- Entity classes are in `infrastructure/persistence` and annotated with `@Entity`.
- Repositories extend `JpaRepository<..., Long>`.
- Entities use Lombok `@Getter`, `@Setter`, `@Builder`, and `@NoArgsConstructor` / `@AllArgsConstructor`.
- `@PrePersist` is used to set fields such as `createdAt` and default membership status.

Examples:

- `MemberEntity` defines `@ManyToOne` to `FamilyEntity`
- `RegistrationEntity` / `SubscriptionEntity` / `PaymentEntity` follow the same JPA mapping approach

When adding persistence changes, keep the naming and table/column conventions aligned with the existing entity classes.

## 7. Controller and DTO conventions

The API layer follows a simple, explicit pattern:

- controller classes are annotated with `@RestController` and `@RequestMapping("/api/v1/...")`
- they use `@Tag` and `@Operation` for Swagger/OpenAPI metadata
- request validation is done with `@Valid` and DTO validation annotations
- response types are DTO records or plain Java objects

Examples:

- `MemberController` and `AuthController` are the clearest patterns for CRUD + auth endpoints
- `GlobalExceptionHandler` returns structured `ErrorResponse` payloads for validation and business errors

## 8. Spring AI integration status

This repository includes Spring AI dependencies and a commented-out AI controller:

- `build.gradle.kts` includes `org.springframework.ai:spring-ai-openai-spring-boot-starter`
- `application-local.yaml` disables the OpenAI/Spring AI auto-configuration locally
- `AiAssistantController.java` is currently commented out and not active in the running API

Do not assume the AI feature is enabled unless the code and profile configuration explicitly re-enable it.

## 9. Practical guidance for AI coding agents

- Prefer editing within the existing package boundaries: controller logic in `api/controller`, business logic in `application/service`, persistence in `infrastructure/persistence`.
- Keep API endpoints under the existing `/api/v1/...` hierarchy.
- Reuse the existing `@RequiredArgsConstructor` injection style and Lombok-based entity patterns.
- When adding validation or business rules, mirror the current pattern exposed by `GlobalExceptionHandler`.
- For auth-related features, respect the existing JWT + activation-token flow and admin restrictions.
- For database changes, keep JPA mappings consistent with the current repository/entity conventions instead of introducing a different persistence style.
- The Swagger UI entry point is `/swagger-ui/index.html`; `HomeController` redirects `/` to that page.

## 10. Key files to inspect when making changes

- `build.gradle.kts` — dependencies and Java 21 toolchain
- `src/main/resources/application.yaml` and `application-dev.yaml` — runtime config
- `src/main/java/org/ugop/app/api/controller/*Controller.java` — API shape
- `src/main/java/org/ugop/app/application/service/*Service.java` — business logic
- `src/main/java/org/ugop/app/infrastructure/security/SecurityConfig.java` — auth rules
- `src/main/java/org/ugop/app/infrastructure/persistence/*.java` — entity/repository model
- `src/main/java/org/ugop/app/api/exception/GlobalExceptionHandler.java` — response/error conventions

