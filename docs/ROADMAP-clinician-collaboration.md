# Clinician Collaboration Roadmap

Persona: Licensed mental health clinician collaborating with other providers to gain insight on difficult patients while securely sharing clinical information.

Guiding principles

- Patient privacy and consent first; least-privilege, auditability, and revocability.
- Simple, incremental UX; secure-by-default backend.
- Standards-friendly (FHIR), cloud-ready, testable.

## Phase 0 – Foundations (Pre-MVP)

- Roles & orgs
  - Roles: CLINICIAN, SUPERVISOR, ORG_ADMIN. Optional: EXTERNAL_CONSULT.
  - Organizations & membership model; user belongs to zero or more orgs.
- Security baseline
  - Hardened prod security (done). Add 2FA/TOTP and optional SSO (OIDC) later.
  - CORS via property (done). CSRF enabled for session UI; disabled for stateless APIs.
- PII classification & data handling policy
  - Define fields considered PHI/PII. Encrypt at rest where appropriate (db/file store). Size/type limits.

Deliverables

- Entities: Organization, Membership, Role.
- Docs: Data handling policy, threat model sketch.

## Phase 1 – Collaboration MVP (Private Case Rooms)

Goal: Create a private, consented "Case" with a shareable care team, notes, and attachments.

Epics

1. Case management
   - Create Case: id, title, patient alias/pseudonym, tags, status.
   - Care team: invite by email/username; accept/decline; roles per case (OWNER, MEMBER, VIEWER).
   - Case visibility strictly ACL-based; owners can revoke access.
2. Consent tracking
   - Record consent artifact (who/when/scope); upload signed doc or structured consent.
   - Per-case access requires active consent or documented exception ("break-glass" with audit reason).
3. Secure notes
   - Rich-text clinical notes with minimal formatting; version history.
   - Private vs team-visible notes; redaction support.
4. Attachments
   - Upload/download PDFs/images with antivirus scan; content type/size limits; server-side encryption.
   - Metadata only in db; files in object storage (local/dev: disk; prod: S3-compatible).

Acceptance

- Only case members can access a case; invites required.
- Consent status gates read/write; break-glass requires reason and is audited.
- All access writes an AuditEvent.

## Phase 2 – Collaboration UX & Messaging

Epics

1. Case activity feed
   - Aggregated timeline: notes, files, members, consent changes.
2. Mentions and notifications
   - @mention team members in notes/comments; email notifications.
3. Direct messages (case-scoped)
   - Lightweight asynchronous comments with read receipts.
4. Tasks
   - Simple checklist per case (assignee, due date, status).

Acceptance

- Mentions notify only case members.
- Activity feed filters (notes/files/members).

## Phase 3 – Compliance, Audit, and Governance

Epics

1. Audit & reporting
   - Immutable AuditEvent: who, what, when, where (IP), why (reason), object refs.
   - Admin export (CSV/JSON) per case/org/date range.
2. Data lifecycle
   - Retention policies; legal hold; soft delete with purge windows.
3. Break-glass workflow
   - Elevated, time-bound access with mandatory justification and supervisor notification.
4. E-signature for consent
   - Basic e-sign capture for consent documents.

Acceptance

- Every access to PHI writes an audit record.
- Admin exports are filtered by org and time and require ORG_ADMIN.

## Phase 4 – Interop & Patient Identity

Epics

1. Patient identity & linking
   - PatientIdentifier: MRN, phone, email, external IDs; allow pseudonyms.
   - Optional verification via patient-provided code or file.
2. FHIR artifacts
   - Map Case to FHIR CareTeam/Consent; Notes to DocumentReference; Attachments to Binary/DocumentReference; Provenance for audit.
3. Import/Export
   - Export case bundle (FHIR/ZIP); import limited bundles.

Acceptance

- Exported bundles omit non-consented data; include minimal necessary.

## Phase 5 – Insights & Analytics (Privacy-Preserving)

Epics

1. De-identified sharing mode
   - One-click de-identify note/document; automated redaction patterns (names, phones, MRNs) with review.
2. Case summaries
   - Generate structured summaries (risk factors, interventions, outcomes) with manual review.
3. Metrics
   - Case counts by tag/status, activity rates; no patient identifiers in dashboards.

Acceptance

- De-identified exports pass redaction checks; PHI leakage tests included.

## Architecture & Implementation Notes

- Backend: Spring Boot (current), Spring Security, Data JPA, Postgres (dev via Docker), Test H2/Testcontainers.
- Domain additions (entities)
  - Case(id, title, status, tags, owner, createdAt)
  - CaseMember(caseId, userId, role)
  - CaseConsent(caseId, grantedBy, scope, effectiveAt, revokedAt, artifactUrl)
  - CaseNote(id, caseId, author, content, visibility, version, createdAt)
  - CaseAttachment(id, caseId, filename, contentType, size, storageKey, checksum)
  - AuditEvent(id, actor, action, objectType, objectId, reason, ip, at)
  - PatientIdentifier(id, caseId, system, value, verified)
- API surface (v1)
  - POST/GET /cases, GET/PUT /cases/{id}
  - POST/DELETE /cases/{id}/members, POST /cases/{id}/invites
  - POST/DELETE /cases/{id}/consents, POST /cases/{id}/break-glass
  - POST/GET /cases/{id}/notes, GET /cases/{id}/notes/{noteId}
  - POST/GET /cases/{id}/attachments, GET /cases/{id}/attachments/{attId}
  - GET /cases/{id}/audit
- Security & authZ
  - Method security with pre/post annotations; case-scoped ACL checks.
  - API-friendly 401/403 (prod) with clear error bodies (in place).
  - Per-case roles enforced at service layer; avoid controller bloat.
- Storage
  - DB: Postgres; files: S3 (dev: local filesystem). Virus scan hook on upload.
  - Server-side encryption; per-object checksums; signed URLs for download.

## Testing Strategy

- Unit tests for ACL and consent checks.
- Integration tests per API (happy paths + unauthorized/forbidden + revocation).
- Security tests for break-glass workflow and audit emission.
- Redaction tests for de-identified mode.

## Incremental Milestones (3–6 weeks each)

1. MVP: Case + Members + Notes + Attachments + Consent (basic) + Audit
2. UX & Messaging: Activity feed, mentions, notifications, tasks
3. Compliance: Retention, break-glass, report exports, e-sign
4. Interop: Patient identity, FHIR bundle export/import
5. Insights: De-identified mode, summaries, metrics

## Risks & Mitigations

- PHI leakage: rigorous access controls, audits, DLP patterns in CI.
- File malware: AV scan, type/size validation, content-disposition hardening.
- Over-permissioning: default VIEWER; require explicit escalation; time-box break-glass.
- Data residency: parameterize storage regions; document deployment constraints.

## Nice-to-haves

- Case templates (e.g., suicidality, SUD) with structured fields.
- External consult links with expiring, scoped access.
- Mobile-friendly read-only views.

## Appendix – Peer Support & Resilience Hub (Delivered in this iteration)

Scope

- Threads and replies with anonymous posting option.
- Server-side PII stripping (emails, phone, URLs, simple name-like) for anonymous submissions.
- Moderation policy: approve-by-default; any authenticated user can report content for review; clinicians/moderators review reports.
- Public read endpoints (approved content only); authenticated create.
- Minimal static UI: `/forum.html` (list with pagination) and `/forum-thread.html?id=...` (detail, replies, pagination, reply form). Kebab menus include “Report”; public approve/reject controls removed.
- Performance/UX: bookmarks pagination, “Most engaged” sort, accurate streaks; DB indexes added.

APIs

- GET /forum/threads (public, paginated)
- GET /forum/threads/{id} (public; approved only)
- GET /forum/threads/{id}/posts (public; approved only, paginated)
- GET /forum/threads/{id}/posts/all (ROLE_CLINICIAN; all statuses, paginated)
- POST /forum/threads (auth required)
- POST /forum/threads/{id}/posts (auth required)
- POST /forum/threads/{id}/report (auth required)
- POST /forum/posts/{id}/report (auth required)

Security

- Dev/Test/Prod configs permit public reads and static forum pages; writes require auth; report endpoints open to any authenticated user; moderation pages gated to clinicians/moderators.
- Optional JWT auth supported via AXON_JWT cookie or Bearer; integration test added.

Follow-ups

- UI improvements: moderator review queue and reports dashboard, status badges, error toasts.
- PII patterns: expand coverage (international numbers, handles) and add unit tests.
- Roles: introduce dedicated MODERATOR role distinct from CLINICIAN.
- AI assistant: expose session rename/delete in UI; optional streaming; audit of AI interactions.
