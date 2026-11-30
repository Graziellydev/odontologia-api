# Spec Delta

## Purpose

Let the Secretariat inspect and control persisted notification-generation automations, their associated active message templates, and their execution outcomes without representing internal preparation as WhatsApp delivery.

## ADDED Requirements

### Requirement: List automation configuration and history
The system SHALL expose each supported automation's name, triggering event, lead time, associated template, active state, last execution, and most recent failure when available.

#### Scenario: Open automations
- **WHEN** an authorized SECRETARIA user opens Automations
- **THEN** the system returns persisted configuration and execution information for supported automations

#### Scenario: No execution history
- **WHEN** an automation has not run or has no recorded failure
- **THEN** the interface identifies the corresponding history as unavailable without inventing an execution result

### Requirement: Persist automation changes
The system SHALL allow only an authenticated SECRETARIA user to activate or deactivate a supported automation and associate it with a valid active template.

#### Scenario: Update configuration
- **WHEN** a SECRETARIA user saves an automation configuration with a valid active template
- **THEN** the configuration persists and is returned on subsequent reads

#### Scenario: Invalid association
- **WHEN** a configuration references an unsupported or inactive template
- **THEN** the system rejects the change and preserves the prior persisted configuration

#### Scenario: Unauthorized configuration
- **WHEN** a non-SECRETARIA or anonymous user reads or changes automation configuration
- **THEN** the system denies the operation

### Requirement: Honor disabled automations
An inactive automation SHALL NOT create new notification records for its trigger, whether invoked by a schedule or a manual processing action.

#### Scenario: Disabled scheduled automation
- **WHEN** a scheduled trigger occurs while its automation is inactive
- **THEN** no new notification is created by that automation

#### Scenario: Disabled manual processing
- **WHEN** the Secretariat requests processing for an inactive automation
- **THEN** the system reports that processing is disabled and creates no notification

### Requirement: Report execution outcomes truthfully
Automation history SHALL distinguish a prepared notification record from provider-confirmed delivery and SHALL retain the latest execution outcome or failure for authorized review.

#### Scenario: Prepare notifications
- **WHEN** an active automation successfully creates eligible notification records
- **THEN** its execution result records the preparation outcome and does not report WhatsApp delivery

#### Scenario: Processing failure
- **WHEN** an automation execution fails
- **THEN** its failure state is recorded for authorized review without exposing credentials, full phone numbers, or message bodies in error details
