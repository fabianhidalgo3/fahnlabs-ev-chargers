# Feature Specification: Electric vehicle charging station management

**Feature Branch**: `001-ev-charger-management`

**Created**: 2026-12-09

**Status**: Draft

**Input**: User description (translated from the original Spanish): "I want a REST API to manage electric vehicle charging stations. An operator can register, list, view, update and decommission chargers. Each charger has a unique code, name, location, power in kW, connector type and status (available, charging, out of service). A user can start and complete a charging session on an available charger. On completion, the delivered energy in kWh and the duration are recorded. A session cannot be started on a charger that is not available. There are two roles: ADMIN can manage chargers; OPERATOR can only query chargers and manage sessions. Errors must return clear messages and correct HTTP status codes. It must be possible to query a charger's session history with pagination."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Manage the charger catalog (Priority: P1)

An administrator registers the network's chargers with their unique code, name, location, power, connector type and status; they can list them, view a single charger, update its data and decommission it when it stops operating.

**Why this priority**: Without registered chargers there is nothing to operate on; it is the foundation of the whole system and on its own already provides an inventory of the network.

**Independent Test**: An ADMIN creates a charger, lists it, views it, edits it and decommissions it; each step returns the expected result without depending on charging sessions.

**Acceptance Scenarios**:

1. **Given** an authenticated ADMIN, **When** they register a charger with valid data and an unused code, **Then** the charger is created with status "available" (unless another is given) and returned with its identifier.
2. **Given** a charger with code "CHG-001" already registered, **When** an ADMIN tries to register another one with the same code, **Then** the operation is rejected stating that the code already exists (conflict).
3. **Given** an authenticated ADMIN, **When** they send invalid data (zero or negative power, empty name, unknown connector type), **Then** the operation is rejected listing each invalid field and the reason.
4. **Given** registered chargers, **When** an ADMIN or OPERATOR lists the chargers, **Then** they get a paginated list of active (not decommissioned) chargers.
5. **Given** an existing charger, **When** an ADMIN updates its name, location, power, connector or status, **Then** the changes are saved and returned.
6. **Given** a charger with no session in progress, **When** an ADMIN decommissions it, **Then** it no longer appears in the list and accepts no new sessions, but its session history is kept.
7. **Given** a non-existent identifier, **When** it is queried, updated or decommissioned, **Then** the response states that the charger was not found.

---

### User Story 2 - Start and complete charging sessions (Priority: P1)

An operator starts a charging session on an available charger; while it lasts, the charger is in "charging" status. When the session is completed, the delivered energy (kWh) and the duration are recorded, and the charger goes back to "available".

**Why this priority**: It is the core business operation of the charging network and the system's reason to exist.

**Independent Test**: With an available charger, an OPERATOR starts a session, checks that the charger switches to "charging", completes it with the kWh delivered, and checks the recorded duration and that the charger is "available" again.

**Acceptance Scenarios**:

1. **Given** a charger with status "available", **When** an OPERATOR starts a session, **Then** an "in progress" session is created with a start time and the charger switches to "charging".
2. **Given** a charger with status "charging" or "out of service", **When** someone tries to start a session, **Then** the operation is rejected stating that the charger is not available (conflict).
3. **Given** a session in progress, **When** the OPERATOR completes it with the delivered energy in kWh, **Then** the session becomes "completed" with an end time, energy and computed duration, and the charger goes back to "available".
4. **Given** an already completed session, **When** someone tries to complete it again, **Then** the operation is rejected stating that the session is already completed (conflict).
5. **Given** a session in progress, **When** someone tries to complete it with negative or missing energy, **Then** the operation is rejected as invalid data.

---

### User Story 3 - Role-based access control (Priority: P1)

The system distinguishes two roles. ADMIN manages chargers (create, update, decommission) and can do everything an OPERATOR can. OPERATOR only queries chargers and manages charging sessions.

**Why this priority**: It prevents unauthorized staff from altering the network inventory; it is an explicit business requirement.

**Independent Test**: With OPERATOR credentials, try to create, update and decommission a charger (all rejected for lack of permissions) and query a charger (allowed). Without credentials, every operation is rejected for lack of authentication.

**Acceptance Scenarios**:

1. **Given** an unauthenticated user, **When** they call any protected operation, **Then** it is rejected stating that authentication is required.
2. **Given** an authenticated OPERATOR, **When** they try to create, update or decommission a charger, **Then** it is rejected stating that they lack permissions.
3. **Given** an authenticated OPERATOR, **When** they list or view chargers, or start or complete sessions, **Then** the operation is allowed.
4. **Given** wrong credentials, **When** someone tries to obtain an access token, **Then** it is rejected stating that the credentials are invalid.

---

### User Story 4 - Paginated session history of a charger (Priority: P2)

An ADMIN or OPERATOR views the session history of a specific charger, paginated and sorted from the most recent to the oldest.

**Why this priority**: It provides traceability and a basis for reporting, but the system is useful without it.

**Independent Test**: With a charger that has several sessions, request page 0 with size 2 and get 2 sessions, the total number of items and the total number of pages.

**Acceptance Scenarios**:

1. **Given** a charger with 5 sessions, **When** page 0 with size 2 is requested, **Then** the 2 most recent sessions are returned, with 5 total items and 3 total pages.
2. **Given** a charger without sessions, **When** its history is requested, **Then** an empty page is returned (not an error).
3. **Given** a non-existent charger, **When** its history is requested, **Then** the response states that the charger was not found.
4. **Given** invalid pagination parameters (negative page or size above 100), **When** the history is requested, **Then** it is rejected naming the invalid parameter.

---

### Edge Cases

- Two requests try to start a session on the same available charger at the same time: only one must succeed; the other gets a conflict.
- Someone tries to decommission a charger with a session in progress: rejected (conflict) until the session is completed.
- An ADMIN manually sets the status to "charging": not allowed; that status is only set by the system when a session starts.
- An ADMIN sets a charger with a session in progress to "out of service": rejected (conflict).
- Someone tries to start a session on a decommissioned charger: the response states that it was not found.
- Malformed request body (invalid JSON): rejected as an invalid request with a clear message.
- Someone tries to register a charger reusing the code of a decommissioned one: rejected; codes are unique forever.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST allow an ADMIN to register a charger with: unique code, name, location, power in kW, connector type and optional initial status ("available" by default; "charging" is not accepted).
- **FR-002**: The system MUST reject a charger code that already exists (including decommissioned chargers).
- **FR-003**: The system MUST validate: non-empty code (max. 50 characters, letters, digits and hyphens), non-empty name (max. 100), non-empty location (max. 255), power > 0 and ≤ 1000 kW, connector type within a closed catalog (Type 1, Type 2, CCS1, CCS2, CHAdeMO, GB/T, Tesla/NACS).
- **FR-004**: The system MUST allow ADMIN and OPERATOR to list active chargers with pagination and view a charger's details by its identifier.
- **FR-005**: The system MUST allow an ADMIN to update a charger's name, location, power, connector type and status ("available" or "out of service"). The code cannot be changed.
- **FR-006**: The system MUST allow an ADMIN to decommission (soft delete) a charger with no session in progress, keeping its history.
- **FR-007**: The system MUST allow ADMIN and OPERATOR to start a charging session only on an "available" and active charger; the charger switches to "charging".
- **FR-008**: The system MUST allow completing a session in progress by giving the delivered energy in kWh (≥ 0, max. 3 decimal places); it records the end time and duration, and the charger goes back to "available".
- **FR-009**: The system MUST guarantee at most one session in progress per charger, even under concurrent requests.
- **FR-010**: The system MUST allow querying a charger's session history, paginated (default size 20, max. 100), sorted by start time descending, including the total number of items and pages.
- **FR-011**: The system MUST require authentication for every business operation and issue an access token carrying the user's role after validating their credentials.
- **FR-012**: The system MUST restrict creating, updating and decommissioning chargers to the ADMIN role.
- **FR-013**: The system MUST answer every error with a uniform format that includes the status code, a title, a human-readable detail and, for validation errors, the list of invalid fields. Codes: 400 invalid data, 401 unauthenticated, 403 forbidden, 404 not found, 409 status conflict or duplicate, 500 unexpected error (without exposing internal details).
- **FR-014**: The system MUST offer interactive documentation for all its operations, with descriptions and examples.

### Key Entities

- **Charger**: A charging point in the network. Attributes: identifier, unique code, name, location, power (kW), connector type, status (available, charging, out of service), active/decommissioned flag, creation and update timestamps.
- **Charging session**: A use of a charger. Attributes: identifier, associated charger, status (in progress, completed), start time, end time, delivered energy (kWh), duration. A charger has many sessions; at most one in progress.
- **User**: A person who accesses the system with a role (ADMIN or OPERATOR).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: An ADMIN can register a new charger in under 1 minute using the interactive documentation.
- **SC-002**: 100% of attempts to start a session on an unavailable charger are rejected; there are never two sessions in progress for the same charger.
- **SC-003**: 100% of charger management operations performed by an OPERATOR are rejected for lack of permissions.
- **SC-004**: 100% of errors return the uniform format with a message that lets the user understand and fix the problem without contacting the technical team.
- **SC-005**: Querying a page of history responds in under 1 second for chargers with up to 10,000 sessions.
- **SC-006**: Every available operation appears in the interactive documentation with a description and at least one example.

## Assumptions

- The "user" who starts and completes sessions is staff with the OPERATOR or ADMIN role; drivers do not access the system directly in this version.
- ADMIN has all OPERATOR permissions plus charger management.
- User management (creation, password changes) is out of scope: the system starts with preloaded users (one ADMIN and one OPERATOR) configurable through the environment.
- "Decommission" is a soft delete: the charger stops being operational and visible in lists, but its history is kept for auditing.
- The delivered energy is reported by whoever completes the session (no integration with metering hardware in this version).
- The duration is computed as the difference between end and start time, in seconds; all times are recorded in UTC.
- There is no billing or cost calculation in this version.
