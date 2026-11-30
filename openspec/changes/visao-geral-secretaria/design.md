# Design

## Context

See `proposal.md` for motivation. The Secretaria shell and menu live in `frontend/src/FilaEspera.jsx`; the “Visão geral” menu item currently has no active-panel branch and the initial view is the queue. Existing service modules provide same-day consultations, queue entries, administrative solicitations and the official chair/shift grid. The official grid distinguishes `LIVRE`, `OCUPADA` and `BLOQUEADA`; consultation statuses include `AGENDADO` and `CONFIRMADA_24H`. There is no existing Secretaria dashboard metrics endpoint or dashboard capability spec.

## Goals / Non-Goals

**Goals:**

- Add the overview as the initial Secretaria view and correctly mark its menu item active.
- Compose a responsive dashboard from existing data sources, with independent loading/error states and real navigation callbacks into existing areas.
- Keep uncertain metrics out of the UI until their data source and calculation are reliable.
- Preserve the existing app shell and other views.

**Non-Goals:**

- Adding dashboard endpoints, database changes or fabricated/demo data.
- Showing clinical details beyond what the authorized Secretaria needs for the day’s schedule.
- Creating or linking a “Novo agendamento” action from this page.
- Implementing patient-aging metrics (such as patients without a visit for 30 days), since no inspected source currently provides them.

## Decisions

1. **Keep the dashboard as a view within the existing Secretaria shell.** Use the current `telaAtiva` navigation state and the existing authenticated `usuario`; do not introduce another route or duplicate the sidebar/topbar. Include `Visão geral` in the selected-state logic and make it the initial view.

2. **Reuse existing service contracts.** Request today’s consultations with `listarAgendamentos({ data })`, queue entries with `listarFilaEspera()`, administrative solicitations with `listarSolicitacoesAdministrativas(signal)`, and today’s chair/shift records with `listarGradeSemanal(data, data)`. Use local calendar components to format the date passed as ISO `YYYY-MM-DD`; do not derive the date by converting a UTC timestamp.

3. **Load sections independently.** Run each source as an independent request (for example, settled promises) so an unavailable solicitations endpoint does not hide a successful agenda response. Track per-source errors and retry failed/all sources from a visible refresh control. Retain prior successful data while a refresh is in progress.

4. **Derive only supported values.** Count queue entries by the urgency values returned by `listarFilaEspera`, respecting the repository's official order `ALTA > PNE > MEDIA > BAIXA`; count administrative requests only when their API status is `PENDENTE_APROVACAO`; group current-day consultations by shift (morning before afternoon) and display only a bounded preview. The consultation DTO contains no individual appointment time, so the dashboard must not invent one. Compute chair availability only from grade rows with a real `vagaId` and recognized `LIVRE`, `OCUPADA` and `BLOQUEADA` states, labeling the displayed date and excluding blocked rows from free capacity. A confirmation rate may be shown only for a complete same-day consultation list with a nonzero denominator and the documented open statuses (`AGENDADO`, `CONFIRMADA_24H`); otherwise omit it. “Agendamentos em triagem” is omitted because no equivalent consultation state was found. Do not substitute queue entries or administrative requests for it.

5. **Make actions navigate through the shell.** Provide callbacks from the dashboard to select the existing Agenda, Fila, Solicitações, Agendamentos or Pacientes views as appropriate. Only expose actions with a real destination. Do not add a dashboard link or button that creates an appointment.

6. **Use a dedicated component and scoped stylesheet.** Add a Secretaria overview component and stylesheet, keeping the dashboard markup/styles out of `FilaEspera.jsx` except for its import, active-view selection and render/navigation wiring. Match the reference card hierarchy and color language while preserving current shell dimensions; collapse cards/columns at smaller breakpoints.

## Risks / Trade-offs

- [Existing endpoints may have different access/error behavior or incomplete datasets] → Load independently, display section-level errors, and never render missing data as zero.
- [The sample screenshot includes unsupported metrics and synthetic data] → Keep only metrics justified by observed API contracts; visibly explain omitted/unavailable metrics when needed.
- [Local date differs across browser timezone and clinic timezone] → Use local date components as currently observed in the client and avoid `toISOString()`; timezone policy can be revisited if the API later defines the clinic timezone explicitly.
- [Changing the initial active view may affect the expected landing state] → Keep every existing menu branch and component intact; only change which existing view is selected first.

## Migration Plan

No data or API migration is required. Add the overview component and its shell wiring; rollback consists of removing that view wiring and restoring the previous initial view without changing persisted data.
