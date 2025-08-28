# Copilot instructions for this repo

Goal: make AI coding agents immediately productive in this Spring Boot + Gradle project by capturing concrete architecture, workflows, and patterns, and align work with the broader product vision, design system, and deployment plan.

## Product vision & context

Mission: support mental health professionals by reducing admin friction, fostering collaboration, and strengthening resilience.

Challenges addressed

- Clinician burnout & vicarious trauma due to high emotional loads
- Professional isolation and limited peer support
- Administrative overload (billing, insurance, paperwork)

Positioning: a secure, professional utility (not a casual social network) with auditable sharing and consent.

## Architecture at a glance

- Stack: Spring Boot 3.5, Gradle, Java toolchain 24 (see `build.gradle`).
- Packages (`com.mcmxciillan.axon`):
  - `AxonApplication` – app entrypoint.
  - `model/` – JPA entities with Lombok: `Provider` (id: `npi`), `Taxonomy` (id: `code`), `ProviderTaxonomy` (fields: `providerNpi`, `taxonomyCode`, `primary`).
  - `repository/` – Spring Data JPA: `ProviderRepository extends JpaRepository<Provider,String>`.
  - `controller/`, `service/` – standard layering (controller → service → repository → entity).
- Resources: `src/main/resources/` contains `provider.json`, `nc-zipcodes.json` and `application.properties`.
- Starters: Web, Data JPA, Security, Batch, Actuator, Micrometer Prometheus, Spring AI (Ollama).

Frontend/UI today

- Static HTML/CSS/JS under `src/main/resources/static` for search, auth status, cases (members, notes, consent, attachments, audit), organizations, and tasks.

Design system & UI/UX (Calm Harmony)

- Colors: background `#f8fafc`, text `#1e293b`, primary `#4f46e5`, cards/borders subtle slate-200.
- Typography: sans-serif (Inter-friendly).
- Layout: responsive; container similar to `max-w-7xl` with `px-4 sm:px-6 lg:px-8` spacing.
- Interaction: toast feedback, accessible controls, progressive disclosure.

## Build, run, test (use the wrapper)

- Build: `./gradlew build`
- Run app: `./gradlew bootRun`
- Tests: `./gradlew test`
  Notes:
- Gradle will provision JDK 24 via toolchains.
- No datasource configured; JPA autoconfig may fail at runtime. For dev/tests, either run a local Postgres container (see "Local test database (Docker)"), add H2 deps + properties, or use Testcontainers.
- Spring Security is on; endpoints are secured by default until configured.

Containerization & deployment (plan)

- Container: Docker image from Spring Boot jar.
- Cloud: Google Cloud preferred.
  - Cloud Run: build/push image to Artifact Registry, deploy revision; set env vars (profile, datasource, CORS, security).
  - GKE: Deployment + Service (+ Ingress); ConfigMap/Secret for configuration; HPA; probes to `/actuator/health`.
- Observability: actuator health everywhere; metrics in dev/test; Prometheus gated in prod.

## Conventions and patterns

- Entities use Lombok `@Getter/@Setter/@NoArgsConstructor/@AllArgsConstructor`; prefer constructor injection elsewhere.
- Repositories: extend `JpaRepository<Domain,Id>` and keep in `repository/`.
- Composite keys: prefer `@IdClass` for `ProviderTaxonomy` with `(providerNpi, taxonomyCode)`.
- JSON data: load via classpath from `src/main/resources` (Spring Batch or startup runner when seeding).

### Spring Security: lightweight dev config

- Permit GET `/actuator/health`, `/actuator/info`.
- Optionally permit `/providers/**` during early dev; remove later.
- Disable CSRF for stateless JSON APIs.
- Use HTTP Basic or permitAll for quick local testing.
- Future JWT option: add login/register endpoints issuing JWTs in HttpOnly cookies; keep session auth for static UI.

## Integrations

- Actuator + Prometheus: expose `/actuator/prometheus` via properties when needed.
- Spring AI (Ollama) is included but unconfigured.

## Local test database (Docker)

- Use Postgres for a realistic local dev/test DB.
- Container defaults to: DB `axon`, user `axon`, password `axon`, port `5432`.
- Spring properties:
  - `spring.datasource.url=jdbc:postgresql://localhost:5432/axon`
  - `spring.datasource.username=axon`
  - `spring.datasource.password=axon`
  - `spring.jpa.hibernate.ddl-auto=update`
  - `spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect`
- Add dependency when persisting to Postgres: `runtimeOnly 'org.postgresql:postgresql'`.

MongoDB option (future)

- If forum/knowledge base benefits from document storage, consider a companion service using MongoDB for `threads`, `posts`, and `navigatorEntries` with HTTP integration to this app.

## Typical additions (concrete examples)

- REST endpoint for providers:
  - `controller/ProviderController` with `GET /providers/{npi}` and `GET /providers` for paging.
  - Optional `service/ProviderService` for validation/aggregation logic.
- Batch import from `provider.json` with Spring Batch.

### Collaboration features present today

- Cases: create, ACL, members, consent (grant/revoke), break-glass, notes, attachments, audit trail.
- Tasks: per-case checklist (assignee, due date, status; owner-delete), consent-gated.
- Organizations: create, join/invite, roles, governance; admin protections.

### Proposed MVP additions (EPIC 1: Foundation & Launch)

1. User onboarding & secure authentication

- Registration: name, email, password (bcrypt), state of licensure, license number.
- License verification placeholder endpoint to mark `isVerified=true`.
- Profile basics with bio.
- JWT option: issue JWTs in HttpOnly cookies (alt to session auth) for API clients.

2. Peer Support & Resilience Hub

- Anonymous, moderated forums: threads list; posts list per thread; create threads/replies.
- "Post Anonymously" option; server strips PII from anon payloads.

3. Practice Operations Toolkit – Insurance Navigator

- Filterable by state and insurance company.
- Verified users submit entries; stored as `status='pending'` until admin approval.

Status: proposed; not yet implemented in this repo.

## Testing guidance here

- Existing test: `AxonApplicationTests.contextLoads()`.
- For JPA tests, add H2 or Testcontainers and configure a test datasource.
- For upcoming features: add ITs for registration/login/verification, anonymous forum posts (assert no PII), and navigator moderation (pending vs approved visibility).

## Files to study first

- `build.gradle`, `src/main/java/.../model/*`, `src/main/java/.../repository/*`, and `src/main/resources/*.json`.

Keep PRs aligned with this structure and reference these concrete classes/paths when generating code or examples. Update the roadmap as needed.

## Roadmap execution checklist (agent-facing)

- [x] Epic 1: Provider Search and Discovery (MVP)

  - [x] Backend: GET `/providers/{npi}` 200/404
  - [x] Backend: GET `/providers` with case-insensitive filters
  - [x] Frontend: Search form, pagination, total count, validation

- [x] Epic 2: Authentication and Roles

  - [x] Backend: Spring Security basic+form; `/auth/me` returns {authenticated, username, roles}
  - [x] Frontend: Login/logout; user badge

- [x] Epic 3: Clinician Profiles (CRUD)

  - [x] Backend: public GET; write requires ROLE_CLINICIAN
  - [x] Tests: role-gated endpoints
  - [x] Frontend: minimal My Profile page

- [x] Epic 4: Taxonomy & Specialty Filters

  - [x] Backend: taxonomy filters with optional state
  - [x] Frontend: taxonomy CSV input
  - [x] Tests: integration tests

- [x] Epic 5: Observability & Ops

  - [x] Backend: health; metrics dev; docs updated

- [x] Epic 6: Security Hardening
  - [x] Prod SecurityConfig; API 401 JSON; CORS via property

- [x] Epic 7: Peer Support & Resilience Hub (approve-by-default + report flow)

  - [x] Public GETs return approved content only; authenticated create
  - [x] Report endpoints: POST /forum/threads/{id}/report, POST /forum/posts/{id}/report
  - [x] UI: kebab menu “Report” action; removed public approve/reject controls
  - [x] Security: allow report for any authenticated user; public static forum pages
  - [x] Performance/UX: bookmarks pagination; “Most engaged” sort; accurate streaks; DB indexes
  - [x] Tests updated for approve-by-default policy
  - [ ] Moderator review queue UI + reports dashboard
  - [ ] Expand PII stripping patterns + tests

- [x] Epic 8: Clinician AI Assistant v1

  - [x] Backend: /ai/sessions list/create/get/send
  - [x] Error handling: 404 mapping for missing sessions
  - [x] Session management: PUT rename, DELETE remove
  - [x] Persistence: per-user JSON store with pinned summarization; summarize/trim after threshold
  - [x] Security: /ai/** gated to CLINICIAN/MODERATOR
  - [x] Frontend: clinician-assistant page; dashboard card; unified navbar link
  - [x] Tests: AI disabled in tests via properties; suite green
  - [ ] UI: expose rename/delete actions in assistant page
  - [ ] Optional: streaming responses + AI audit trail

Notes for ops

- To enable Prometheus metrics in prod temporarily, set:
  - `management.endpoints.web.exposure.include=health,info,prometheus`
  - `management.metrics.export.prometheus.enabled=true`
  - Restrict access at the edge and revert after use.

Guidance to pick “what’s next”

- Prefer writing/expanding tests for new features before moving on.
- If tests are done, prioritize production-readiness: observability, then security.
- Keep changes small and incremental. After 3–5 edits, run tests and fix regressions.
- Keep dev/test profiles developer-friendly; harden prod.

Next epics (proposed)

- Onboarding & JWT option (register/login, verification flag, profile basics)
- Insurance Navigator (submission + admin approval; filterable listing)
- Forum moderator queue + reports dashboard; PII pattern expansion
- AI assistant streaming + UI polish + audit of interactions

## Deployment plan (GCP quickstart)

Cloud Run (recommended to start)

1. Build jar: `./gradlew bootJar`
2. Build/push image: `gcloud builds submit --tag REGION-docker.pkg.dev/PROJECT/REPO/axon:$(git rev-parse --short HEAD)`
3. Deploy: `gcloud run deploy axon --image REGION-docker.pkg.dev/PROJECT/REPO/axon:TAG --region=REGION --platform=managed --allow-unauthenticated`
4. Configure: env vars for Spring profile, datasource, CORS, security

GKE (when you need more control)

- Create Deployment/Service; add Ingress if public. Mount ConfigMap/Secret for app properties. Use HPA and liveness/readiness probes to `/actuator/health`.

Security/ops

- Restrict actuator in prod; expose health/info only; gate `/actuator/prometheus` via properties and edge.
- Rotate secrets; prefer workload identity and GCP Secret Manager.
