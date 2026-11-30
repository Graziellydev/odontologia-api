# Tasks

## 1. Persisted template management

- [x] 1.1 Confirm checked-in schema assumptions against V7, V10, V15, V17, V18, V19, V20 and current entity/repository mappings; record missing template audit metadata and persisted automation configuration/history before writing a new additive Flyway migration.
- [x] 1.2 Add V21 for template audit metadata and supported automation/configuration history; verify the complete V1–V21 migration history applies to isolated PostgreSQL and keeps the seeded templates/notification schema intact.
- [x] 1.3 Implement SECRETARIA-only template list/update/activation services with backend content, code, and variable validation; verify valid edits persist and invalid/unauthorized changes are rejected in backend tests.
- [x] 1.4 Implement safe template rendering for supported patient/clinic/appointment/professional/procedure fields and preserve notification content snapshots; verify supported variables, missing-value behavior, and snapshot immutability in tests.
- [x] 1.5 Add authorized REST endpoints and DTO validation for template list, update, and activation; provide a client-side draft preview and verify session-role and response contracts in controller tests.

## 2. Automation configuration and history

- [x] 2.1 Implement persisted automation settings and sanitized execution history using the migration from task 1.2; verify defaults, updates, and read-after-write behavior against isolated PostgreSQL.
- [x] 2.2 Update scheduled and manual notification preparation to consult active configuration and selected active templates; verify disabled automations create no notification and enabled ones still honor idempotency in service tests.
- [x] 2.3 Add SECRETARIA-only automation query/update/history endpoints; verify role denial, DTO contracts, and execution outcomes in service and controller tests.

## 3. Quick-call and communication queries

- [x] 3.1 Expose the persisted vacancy, offer, candidate priority, waiting-time, and accepted-candidate data needed by the Quick Call view; verify values and ordering reuse existing queue rules in isolated PostgreSQL integration tests.
- [x] 3.2 Reuse existing transactional acceptance and vacancy concurrency protections without changing RF009 behavior; verify one-winner concurrency, priority order, and ineligible-candidate rejection in isolated integration tests.
- [x] 3.3 Restrict new operational query routes to SECRETARIA and avoid exposing unmasked contact data outside authorized responses; verify authorization and masked DTO fields in controller tests.

## 4. Secretariat communication interface

- [x] 4.1 Refactor the existing communication page into Messages, Automations, and Quick Call views while preserving RF009 filters, pagination, preview, manual `wa.me`, reminder processing, and labeled webhook simulations; verify navigation and existing RF009 frontend tests.
- [x] 4.2 Build template editing with draft preview, variable reference, validation feedback, save, activation, and update metadata; verify read/edit/save/reload and rejected invalid templates in frontend tests against API mocks.
- [x] 4.3 Build persisted automation controls and execution history, including disabled/loading/error states; verify configuration refresh and that a disabled automation cannot be triggered from the UI.
- [x] 4.4 Build notification, reminder, quick-call, rescheduling, cancellation, and treatment-completion cards from real API responses; verify empty, loading, failure, status, and masked-phone states in frontend tests.
- [ ] 4.5 Match the supplied screenshot while retaining UniCatólica branding; apply the shared readable type scale and aligned headers/tabs/cards/actions across all three views, then inspect desktop 1440px and mobile 390px layouts.

## 5. Integration verification and documentation

- [x] 5.1 Verify template updates flow through the UI request contract and authorized API into isolated PostgreSQL, and are used only by subsequently prepared notifications; confirm prior notification content is unchanged in isolated integration tests.
- [x] 5.2 Verify no UI action or backend preparation marks `wa.me` or simulated replies as real provider delivery; confirm no outbound WhatsApp provider call is made.
- [x] 5.3 Run relevant backend, frontend, Flyway, and Hibernate validation checks against isolated test data; confirm no test writes to production Supabase and no real WhatsApp message is sent.
- [x] 5.4 Validate the OpenSpec change and update implementation documentation with actual endpoints, migration version, setup commands, test results, and the pending outbound-provider limitation.
