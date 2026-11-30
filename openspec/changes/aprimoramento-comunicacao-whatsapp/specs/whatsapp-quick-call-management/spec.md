# Spec Delta

## Purpose

Provide Secretariat users with an operational view of quick-call vacancies and compatible queue candidates while preserving the existing eligibility, priority, and transactional acceptance behavior.

## ADDED Requirements

### Requirement: Show quick-call vacancy and offer state
The Quick Call view SHALL show available vacancy, procedure, date, shift, offer state, first accepted candidate, and the persisted outcome when available.

#### Scenario: Vacancy has an active offer
- **WHEN** the Secretariat opens a vacancy with a persisted quick-call offer
- **THEN** the view shows the vacancy details and whether the offer is pending, accepted, expired, or unavailable according to stored state

#### Scenario: Candidate has accepted
- **WHEN** a valid acceptance has been persisted for the offer
- **THEN** the first accepted candidate and resulting consultation state are shown from persisted data

### Requirement: Show compatible candidates in queue priority order
The system SHALL show only candidates that meet the existing quick-call compatibility rules and SHALL preserve the queue's established priority order and waiting-time information.

#### Scenario: Candidate list
- **WHEN** compatible candidates exist for a vacancy
- **THEN** the Secretariat sees their existing priority, wait duration, and offer status in the order determined by current queue rules

#### Scenario: No compatible candidates
- **WHEN** no candidate satisfies current eligibility rules
- **THEN** the view reports that no compatible candidate is available and does not broaden eligibility

### Requirement: Preserve atomic acceptance and vacancy uniqueness
Quick-call acceptance SHALL remain transactional and SHALL use existing vacancy concurrency and active-consultation protections.

#### Scenario: Single valid acceptance
- **WHEN** one eligible candidate accepts an available offer
- **THEN** the system applies the existing transactional acceptance flow and records its result

#### Scenario: Concurrent acceptance
- **WHEN** two or more candidates accept the same vacancy concurrently
- **THEN** at most one candidate obtains the active consultation and all others receive an unavailable outcome

#### Scenario: Ineligible acceptance
- **WHEN** a candidate no longer meets the offer's eligibility or priority rules
- **THEN** the acceptance is rejected without changing the vacancy assignment

### Requirement: Restrict quick-call operational data
Quick-call candidate and contact information SHALL be available only through authorized Secretariat operations.

#### Scenario: Non-Secretariat request
- **WHEN** an unauthenticated or non-SECRETARIA user requests Secretariat quick-call candidate data
- **THEN** the system denies access and does not disclose candidate contact information
