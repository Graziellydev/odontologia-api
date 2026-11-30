# Spec Delta

## Purpose

Allow Secretariat staff to manage the content of supported WhatsApp message templates through the application, with validated variables, durable persistence, and an audit record for future notifications.

## ADDED Requirements

### Requirement: List supported message templates
The system SHALL list the supported reminder, rescheduling, cancellation, quick-call, and treatment-completion/satisfaction templates with their type, content, active state, and last update information.

#### Scenario: Load templates
- **WHEN** an authorized SECRETARIA user opens template management
- **THEN** the system returns persisted templates and their current active state and update metadata

#### Scenario: Template not configured
- **WHEN** a supported template has not yet been persisted
- **THEN** the system provides the defined initial template without reporting an unsaved default as a persisted edit

### Requirement: Edit and persist a template
The system SHALL allow only an authenticated SECRETARIA user to update a supported template, and SHALL persist the content and audit identity/time for use by future notifications.

#### Scenario: Save valid template
- **WHEN** a SECRETARIA user saves valid content for a supported template
- **THEN** the change is persisted, the user and update time are recorded, and subsequent reads return the updated content

#### Scenario: Unauthorized edit
- **WHEN** an anonymous, ALUNO, or other non-SECRETARIA user reads or changes template management data
- **THEN** the system denies access without exposing editable template content

#### Scenario: Existing notification
- **WHEN** a template is edited after a notification has been created
- **THEN** the notification's already persisted message content remains unchanged and only future message generation uses the updated template

### Requirement: Validate template content and variables
The system SHALL validate template content on the backend and SHALL reject unsupported or malformed variables before saving or activating the template.

#### Scenario: Supported variables
- **WHEN** content uses supported variables for patient, clinic, consultation date, consultation time/shift, professional, or procedure
- **THEN** the system accepts the variables and substitutes available real record values when generating a future notification

#### Scenario: Unsupported variable
- **WHEN** content contains an unknown, malformed, or unresolved variable
- **THEN** the system returns a validation error and does not save or activate the invalid content

#### Scenario: Optional data is absent
- **WHEN** a supported variable has no value in the source patient or consultation record
- **THEN** generation follows a defined safe fallback and never inserts fabricated patient or appointment data

### Requirement: Preview and control template activation
Template management SHALL provide a preview, a save action, and activation controls; a template SHALL NOT become active until its content passes validation.

#### Scenario: Preview unsaved content
- **WHEN** the Secretariat edits a template
- **THEN** the UI previews the current draft and shows the variables available for that template before saving

#### Scenario: Activate valid template
- **WHEN** the Secretariat activates a valid saved template
- **THEN** future generation may use that template

#### Scenario: Deactivate template
- **WHEN** the Secretariat deactivates a template
- **THEN** future generation does not use it and the system does not silently claim a notification was sent

#### Scenario: Activate invalid content
- **WHEN** a template fails validation
- **THEN** activation is rejected and the active persisted version remains unchanged

### Requirement: Preserve manual delivery constraints
Template changes SHALL affect message content only and SHALL NOT initiate WhatsApp delivery or mark a notification as sent.

#### Scenario: Use updated active template
- **WHEN** a future notification is prepared from an active updated template
- **THEN** its persisted content contains substituted values and its delivery status remains truthful until an approved delivery confirmation exists
