# Spec Delta

## Purpose

Give authorized Secretariat users a responsive communication workspace that brings persisted WhatsApp notification records, reminder state, quick-call context, and related appointment notices into one place.

## ADDED Requirements

### Requirement: Navigate communication areas
The communication workspace SHALL provide Messages, Automations, and Quick Call views within the Secretariat area while retaining the institutional navigation and visual identity.

#### Scenario: Open each view
- **WHEN** an authenticated SECRETARIA user selects one of the three communication views
- **THEN** the selected view is shown and its data is loaded from persisted application services

#### Scenario: Narrow viewport
- **WHEN** the workspace is displayed at desktop, tablet, or 390px mobile widths
- **THEN** navigation, message content, and actions remain readable and usable without horizontal page overflow

### Requirement: Maintain readable visual hierarchy and alignment
The communication workspace SHALL use a consistent, readable type scale and aligned headers, tabs, controls, cards, and actions across Messages, Automations, and Quick Call while preserving the UniCatólica palette and appropriate left alignment for tabular and list content.

#### Scenario: Desktop presentation
- **WHEN** the workspace is displayed at a desktop width
- **THEN** the page title is 24–28px, card headings are 17–19px, primary content is 15–16px, labels and actions are 14–15px, and the page title block and primary action are vertically centered in their header

#### Scenario: Tablet and mobile presentation
- **WHEN** the workspace is displayed at tablet or 390px mobile widths
- **THEN** cards and controls reflow without overlap or page-level horizontal scrolling, the tabs keep consistent alignment and usable hit areas, and important labels and state text remain at least 13px

### Requirement: Show persisted message records and delivery state
The Messages view SHALL present notification records with recipient, masked telephone, communication type, creation time, and the persisted status, and SHALL distinguish pending, confirmed sent, and failed delivery states.

#### Scenario: Load notifications
- **WHEN** the Secretariat opens Messages
- **THEN** the list shows records returned by the existing notification data and clearly shows loading, empty, and request-error states

#### Scenario: Status reflects delivery evidence
- **WHEN** a notification is pending, failed, or has no provider-confirmed delivery
- **THEN** the interface does not label it as sent and offers contact review or retry only when the underlying operation is permitted

#### Scenario: Mask contact information
- **WHEN** a notification with a patient telephone is shown in the list
- **THEN** only a masked telephone is shown in the summary and full contact data remains available only to authorized Secretariat operations

### Requirement: Present reminder and related communication cards
The workspace SHALL show reminder, rescheduling, cancellation, and treatment-completion information from persisted notification and consultation records, without inventing appointment or provider details.

#### Scenario: Reminder with consultation data
- **WHEN** a persisted 24-hour reminder is selected
- **THEN** the detail view shows available patient, appointment date and time or shift, responsible professional when available, message preview, response instructions 1/2, and the current consultation confirmation state

#### Scenario: Related notification cards
- **WHEN** persisted rescheduling, cancellation, or satisfaction notifications exist
- **THEN** the corresponding cards show patient, relevant appointment date, communication status, and response state or send date from those records

#### Scenario: Missing optional data
- **WHEN** a source record has no time, professional, or other optional field
- **THEN** the workspace identifies that information as unavailable instead of fabricating a value

### Requirement: Preserve manual WhatsApp and simulated reply semantics
The workspace SHALL preserve manual `wa.me` links and the existing reply webhook while identifying simulations as tests and never treating opening a link or invoking a simulation as proof of real delivery or patient response.

#### Scenario: Open a message manually
- **WHEN** the Secretariat opens a notification with a usable patient telephone
- **THEN** the system opens the prefilled WhatsApp conversation and leaves the persisted delivery status unchanged

#### Scenario: Simulate a reply
- **WHEN** the Secretariat invokes the existing test action for reply 1 or 2
- **THEN** the action is labeled as a simulation, uses the existing webhook, and refreshes the persisted consultation/notification state

#### Scenario: No provider confirmation
- **WHEN** no approved outbound provider confirms delivery
- **THEN** the workspace identifies the integration as manual or pending and does not claim automatic sending

### Requirement: Preserve quick-call priority and acceptance safeguards
The Quick Call view SHALL use existing compatible-demand and queue-priority rules and existing transactional vacancy acceptance protections.

#### Scenario: Show compatible candidates
- **WHEN** an available vacancy has compatible queue demands
- **THEN** the view shows the vacancy, procedure, date, shift, candidate priority and waiting time in the order returned by the existing queue rules

#### Scenario: Show accepted offer
- **WHEN** a candidate has accepted the offer
- **THEN** the view identifies the first persisted accepted candidate and communicates that the vacancy is unavailable to competing offers

#### Scenario: Competing acceptance
- **WHEN** multiple candidates accept the same vacancy concurrently
- **THEN** existing transaction and uniqueness protections allow at most one active consultation to occupy that vacancy
