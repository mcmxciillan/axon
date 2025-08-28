# Development Roadmap to Production Readiness

This roadmap lists prioritized epics with Gherkin-style user stories and testable acceptance criteria.

## Epic 1: Provider Search and Discovery (MVP)

- Story: Search providers by NPI
  - Given a valid NPI
  - When I open the app and search by that NPI
  - Then I see the matching provider’s details
- Acceptance:

  - Backend: GET /providers/{npi} returns 200 with Provider or 404 when not found
  - Frontend: NPI search form requests /providers/{npi} and renders a card

- Story: Filter providers by name, ZIP, city+state, or state (case-insensitive)
  - Given first/last name and/or location filters
  - When I submit the search
  - Then I see a paged list matching the criteria
- Acceptance:
  - Backend: GET /providers accepts case-insensitive filters and returns a Page JSON
  - Frontend: displays total count, supports page size, next/prev

## Epic 2: Authentication and Roles

- Story: View my account info
  - Given I’m authenticated
  - When I request /auth/me
  - Then I see my username and roles
- Acceptance:

  - Backend: /auth/me requires auth and returns {authenticated, username, roles}
  - Frontend: shows login/logout and a badge with username + roles

- Story: Login form
  - Given I’m unauthenticated
  - When I navigate to /login and sign in
  - Then I’m redirected to the app and my role is displayed
- Acceptance:
  - Backend: Spring Security form login configured, logout enabled
  - Frontend: Login/Logout links toggle based on session

## Epic 3: Clinician Profiles (CRUD)

- Story: Clinician can claim and edit profile
  - Given I’m a user with CLINICIAN role
  - When I navigate to My Profile and edit my details
  - Then they are saved and visible on my public card
- Acceptance:
  - Backend: endpoints secured by ROLE_CLINICIAN; validation and persistence
  - Frontend: profile form with optimistic UI and error toasts

## Epic 4: Taxonomy & Specialty Filters

- Story: Filter by taxonomy/specialty
  - Given I choose a specialty
  - When I search
  - Then I see clinicians matching that taxonomy
- Acceptance:
  - Backend: repository query joins provider taxonomy
  - Frontend: multi-select filter and tags in cards

## Epic 5: Observability & Ops

- Story: Health/metrics endpoints
  - Given the app is running
  - When I access /actuator/health and /actuator/prometheus
  - Then I see status and metrics
- Acceptance:
  - Backend: proper actuator exposure, basic metrics present

## Epic 6: Security Hardening

- Story: Secure defaults
  - Given a production environment
  - When the app starts
  - Then sensitive endpoints are protected, CSRF policy set, and CORS configured
- Acceptance:
  - Backend: hardened SecurityConfig, secrets via env/secret manager

# Test Plan

- Backend: Spring Boot tests (unit + slice + integration with H2/Testcontainers)
- Frontend: smoke and basic DOM tests with HTML rendering (static resources), e2e plan later

# Milestones

1. MVP Search + Auth (current)
2. Clinician Profiles CRUD
3. Specialty Filters + UX polish
4. Observability + Production security configs
5. Peer Support & Resilience Hub (approve-by-default + report)
6. Clinician AI Assistant v1

## Delivered (current iteration)

- Forum: approve-by-default policy, report endpoints (POST /forum/threads/{id}/report, POST /forum/posts/{id}/report), public reads of approved content only, bookmarks pagination, “Most engaged” sort, accurate streaks; DB indexes; security updated; tests updated.
- AI Assistant v1: /ai/sessions list/create/get/send + rename/delete; 404 mapping for missing sessions; per-user JSON store with pinned summarization and auto trim; gated to CLINICIAN/MODERATOR; static clinician-assistant UI and dashboard card; tests green (AI disabled in tests).

## Next up

- Forum: moderator review queue UI + reports dashboard; expand PII stripping patterns + tests.
- AI assistant: add rename/delete actions in UI; consider streaming responses and audit trail.
