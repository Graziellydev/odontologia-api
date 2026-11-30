# Design

## Context

The RF009 change already provides the Secretariat communication page, filtered notification listing, persisted notification content/status, encoded `wa.me` links, a 24-hour reminder job, webhook reply processing, quick-call acceptance protections, and frontend tests. `templates_mensagem` already stores code, description, content, and active state; V10/V15 seed supported templates, and notification rows keep a content snapshot. V17 and V18 add deduplication indexes for reminders and satisfaction notifications. Existing V19 and V20 migrations seed users and restore procedures. Template lookup exists in agenda and notification services, but there is no Secretariat template-management API or persistent automation configuration/execution history. The current page is a two-column notification table, quick-call summary, and conversation preview; it does not have the three requested operational tabs or editable templates.

The reference screen is a UI target, not a source for patient data. The project rule prohibits a paid WhatsApp API and requires notification flags to register or simulate internal notices only. The current `wa.me` action opens a prepared conversation; no official outbound provider is present in the inspected code.

## Goals / Non-Goals

**Goals:**
- Extend the existing Secretariat page and service layer without removing RF009 behavior.
- Make templates and automation settings durable, SECRETARIA-only, validated, and auditable.
- Preserve per-notification content snapshots, migration compatibility, queue priority, and vacancy concurrency safeguards.

**Non-Goals:**
- Sending WhatsApp messages automatically or adding a paid/official external provider.
- Marking `wa.me` opens or simulated webhook replies as provider-confirmed sends or real patient replies.
- Changing queue eligibility, clinical appointment rules, or existing webhook correlation semantics.

## Decisions

1. **Extend the RF009 workspace.** Refactor `ComunicacaoWhatsapp.jsx` into the three requested views while reusing existing notification, reminder-processing, and simulation service calls. Keep table filters, pagination, message preview, manual `wa.me` action, and explicit test wording. Add new service calls for template and automation CRUD. Separate request/data state by view so changing tabs does not imply delivery.
2. **Keep the template catalog in `templates_mensagem`.** Add only the missing update audit metadata and the required template capabilities. Use existing template codes and seed definitions from V10/V15; map user-friendly variable names to the project’s established placeholders (`{{nome_paciente}}`, `{{data}}`, `{{turno}}`, and other explicitly supported fields). Validate variables on the backend, whitelist codes, reject unknown placeholders and invalid content, and render real values at notification creation time. Keep notification content immutable after insertion so edits affect only future records.
3. **Persist automation configuration and execution history separately.** Add an additive Flyway migration for supported automation settings (trigger, lead time, template code, active state, audit fields) and execution outcomes. Adapt the scheduled/manual processing services to consult persisted active configuration before creating records. A disabled automation creates no new records. Execution records describe preparation, counts, and failures, never WhatsApp delivery. Preserve the current daily America/Fortaleza reminder schedule as its initial configuration.
4. **Enforce authorization in the backend.** Protect list, edit, activation, and automation endpoints with the existing session/CSRF and `SessaoAluno.exigirSecretaria` pattern. Validate request DTOs server-side. Record the authenticated Secretariat user and timestamp for template/config changes; do not expose full contact data or message bodies in error logs.
5. **Reuse existing quick-call behavior.** Source vacancy and candidate information from existing queue and notification services, retaining their compatibility and ordering. Reuse the RF009 webhook/transaction path for acceptance and its unique active-consultation/locking protections. Add only read/query support needed for the new tab/cards; do not introduce a competing acceptance algorithm.
6. **Use additive database evolution.** The repository has migrations through V20, despite the OpenSpec context saying V15. Add V21 only for missing audit/config/history fields, preserve seeded templates and rows, and verify PostgreSQL/Flyway plus Hibernate validation. No migration edits to already applied versions.
7. **Keep provider delivery pending.** Do not add credentials or outbound provider calls. The UI may offer contact review by opening the prepared `wa.me` message, but it must leave delivery status unchanged; an explicit provider integration requires a separate authorized change consistent with project policy.
8. **Use one readable visual system across the three views.** Set the page title to 24–28px, card and section headings to 17–19px, primary text to 15–16px, and labels, controls, and buttons to 14–15px, with supporting text at 13px or larger. Center the title/action pair and page-section headers vertically, give tabs consistent 44px-plus hit areas, and reflow the grids before the app shell leaves cards too narrow. Keep table and list content left-aligned. The shared Secretariat top bar already centers its contents, so its layout remains owned by the shell stylesheet.

Alternatives rejected: storing drafts only in React loses changes on reload; creating a parallel message-template catalog duplicates existing seeded data; rewriting old notification content breaks history; using frontend-only authorization is bypassable; treating a prepared link as a send creates false delivery records; changing quick-call eligibility risks violating RF009 priorities.

## Risks / Trade-offs

- **Legacy templates contain different variable sets** → define an explicit code-to-variable contract and validate all seeded rows before enabling edits.
- **Migration may encounter existing template/status differences** → inspect live migration definitions, use additive guarded SQL, and test against an isolated PostgreSQL database before deployment.
- **Automation history adds writes and retained error data** → store bounded, sanitized outcomes and avoid credentials, phone numbers, and message content.
- **Current schedule is fixed in code** → migrate its initial enabled state and keep schedule/time-zone behavior unchanged until the persisted configuration is verified.
- **The reference depicts sample names/data** → render only database-backed records; use empty/loading states when no records exist.
- **No outbound provider exists and project policy forbids paid API use** → keep messages pending/manual and report this dependency clearly; do not claim automatic sending.

## Migration Plan

1. Verify the checked-in Flyway history and current `templates_mensagem` columns/seed rows in an isolated PostgreSQL database.
2. Add V21 for template update audit metadata, supported automation configuration, and execution history; seed defaults without overwriting existing template edits.
3. Deploy backend code that reads the new configuration, while preserving existing endpoint contracts and initialized values.
4. Deploy the UI and verify SECRETARIA access, template round trips, variable validation, automation disable behavior, actual persisted message status, and responsive layout at 1440px and 390px.
5. Roll back application code first if needed. Use a reviewed forward migration for data changes; do not drop or rewrite notification history as part of rollback.

## Open Questions

None for this scope. Automatic provider delivery remains explicitly out of scope under current project policy.

## Implementation and Verification Record

- Migration: `V21__whatsapp_template_audit_and_automations.sql`, additive to the existing V1–V20 history.
- Template API: `GET /api/notificacoes/modelos`, `PUT /api/notificacoes/modelos/{codigo}`, and `PATCH /api/notificacoes/modelos/{codigo}/ativo`.
- Automation API: `GET /api/notificacoes/automacoes`, `PUT /api/notificacoes/automacoes/{codigo}`, and `GET /api/notificacoes/automacoes/{codigo}/historico`.
- Quick-call query API: `GET /api/notificacoes/chamadas-rapidas`; existing notification listing and reminder processing remain under `/api/notificacoes` and `/api/notificacoes/processar-lembretes-24h`. Existing webhook behavior remains under `/api/webhooks/whatsapp`.
- The header's “Nova chamada rápida” control opens the Quick Call tab. Offers are prepared only by existing vacancy-release/queue behavior; this change adds no competing manual offer or acceptance path.
- Local startup from the project root: backend `cd backend; .\mvnw.cmd spring-boot:run` with the application's existing database configuration; frontend `cd frontend; npm run dev`.
- Verified: V1–V21 Flyway history on an isolated PostgreSQL 17 database; focused backend suite (18 tests) plus RF009 PostgreSQL integration suite (43 tests), with 0 failures/errors; RF009 frontend suite (8 tests, 0 failures); Vite production build; OpenSpec validation; Hibernate `ddl-auto=validate` at isolated-test context startup.
- The isolated integration suite covers authorized template editing with CSRF through MockMvc, database read-after-write, future reminder rendering from the saved text, immutable prior message snapshots, priority ordering, and concurrent one-winner acceptance.
- The complete frontend suite produced 76 passing and 14 failing tests (existing agenda/cadastro scenarios outside this change). The complete backend suite was not run because other Supabase integration tests may write fixtures to configured external databases; the RF009 webhook integration class was explicitly pointed at the isolated local PostgreSQL database.
- The browser access host was unavailable for screenshot capture in this session. CSS includes desktop, tablet, and 390px responsive breakpoints, but no visual QA claim is made.
- No real WhatsApp provider is configured or called. `wa.me` remains a user-initiated manual link, and prepared records remain pending until an external provider is separately approved and configured.
