-- Kids Check-In: MySQL 8 schema (v6)
-- v5: migrated from Oracle. v6: soft delete (deactivation with audit), family merge,
--     and the Removal Request work request.
-- Run as the kidscheckin user against the kidscheckin database (see README).
-- Table names are lowercase: MySQL on Linux (Docker) treats table names as case-sensitive.
-- Safety rules are CHECK constraints (enforced by MySQL 8.0.16 and later).

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS work_request, incident, volunteer_attendance, attendance, household_code,
    service, room, authorized_pickup, child, volunteer, user_account, person_role, person,
    household, organization, enterprise;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------------
-- Ecosystem hierarchy: enterprise (church, police service) -> organization -> roles
-- ------------------------------------------------------------------
CREATE TABLE enterprise (
    enterprise_id    INT            NOT NULL AUTO_INCREMENT,
    name             VARCHAR(100)   NOT NULL,
    enterprise_type  VARCHAR(20)    NOT NULL,
    police_org_code  VARCHAR(20),
    CONSTRAINT pk_enterprise PRIMARY KEY (enterprise_id),
    CONSTRAINT ck_enterprise_type CHECK (enterprise_type IN ('Church', 'Police Service')),
    -- Only a church holds the code its volunteers use when requesting police checks.
    CONSTRAINT ck_enterprise_code CHECK (police_org_code IS NULL OR enterprise_type = 'Church')
);

CREATE TABLE organization (
    org_id           INT            NOT NULL AUTO_INCREMENT,
    enterprise_id    INT            NOT NULL,
    name             VARCHAR(100)   NOT NULL,
    org_type         VARCHAR(30)    NOT NULL,
    CONSTRAINT pk_organization PRIMARY KEY (org_id),
    CONSTRAINT uq_org_type UNIQUE (org_type),
    CONSTRAINT ck_org_type CHECK (org_type IN ('Kids Ministry', 'Pastoral Office', 'Records Check Unit')),
    CONSTRAINT fk_org_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise (enterprise_id)
);

-- ------------------------------------------------------------------
-- Families and people
-- ------------------------------------------------------------------
CREATE TABLE household (
    household_id     INT            NOT NULL AUTO_INCREMENT,
    household_name   VARCHAR(100)   NOT NULL,
    address          VARCHAR(200),
    status           VARCHAR(20)    NOT NULL DEFAULT 'Active',
    merged_into      INT,
    CONSTRAINT pk_household PRIMARY KEY (household_id),
    CONSTRAINT ck_household_status CHECK (status IN ('Active', 'Pending', 'Inactive', 'Merged')),
    -- A merged duplicate must point to the family it was merged into.
    CONSTRAINT ck_household_merged CHECK (status <> 'Merged' OR merged_into IS NOT NULL),
    CONSTRAINT fk_household_merged FOREIGN KEY (merged_into) REFERENCES household (household_id)
);

CREATE TABLE person (
    person_id        INT            NOT NULL AUTO_INCREMENT,
    household_id     INT,
    fname            VARCHAR(50)    NOT NULL,
    lname            VARCHAR(50)    NOT NULL,
    dob              DATE,
    email            VARCHAR(100),
    phone            VARCHAR(20)    NOT NULL,
    is_active        CHAR(1)        NOT NULL DEFAULT 'Y',
    deactivated_by   INT,
    deactivated_at   DATETIME,
    deactivation_reason VARCHAR(300),
    CONSTRAINT pk_person PRIMARY KEY (person_id),
    CONSTRAINT ck_person_active CHECK (is_active IN ('Y', 'N')),
    -- Soft delete is never anonymous.
    CONSTRAINT ck_person_deactivation CHECK (is_active = 'Y' OR (deactivated_by IS NOT NULL AND deactivated_at IS NOT NULL)),
    CONSTRAINT fk_person_household FOREIGN KEY (household_id) REFERENCES household (household_id),
    CONSTRAINT fk_person_deactivated_by FOREIGN KEY (deactivated_by) REFERENCES person (person_id)
);

CREATE TABLE person_role (
    person_id        INT            NOT NULL,
    role             VARCHAR(20)    NOT NULL,
    org_id           INT            NOT NULL,
    CONSTRAINT pk_person_role PRIMARY KEY (person_id, role),
    CONSTRAINT ck_person_role CHECK (role IN ('Guardian', 'Volunteer', 'Admin', 'Police Clerk', 'Police Supervisor')),
    CONSTRAINT fk_role_person FOREIGN KEY (person_id) REFERENCES person (person_id),
    CONSTRAINT fk_role_org FOREIGN KEY (org_id) REFERENCES organization (org_id)
);

CREATE TABLE user_account (
    person_id        INT            NOT NULL,
    username         VARCHAR(50)    NOT NULL,
    password_hash    VARCHAR(255)   NOT NULL,
    CONSTRAINT pk_user_account PRIMARY KEY (person_id),
    CONSTRAINT uq_user_account_username UNIQUE (username),
    CONSTRAINT fk_account_person FOREIGN KEY (person_id) REFERENCES person (person_id)
);

CREATE TABLE volunteer (
    person_id        INT            NOT NULL,
    clearance_status VARCHAR(20)    NOT NULL DEFAULT 'Pending',
    check_date       DATE,
    reviewed_by      INT,
    CONSTRAINT pk_volunteer PRIMARY KEY (person_id),
    CONSTRAINT ck_volunteer_status CHECK (clearance_status IN ('Pending', 'Approved', 'Rejected', 'Inactive')),
    CONSTRAINT fk_volunteer_person FOREIGN KEY (person_id) REFERENCES person (person_id),
    CONSTRAINT fk_volunteer_reviewer FOREIGN KEY (reviewed_by) REFERENCES person (person_id)
);

CREATE TABLE child (
    child_id         INT            NOT NULL AUTO_INCREMENT,
    household_id     INT            NOT NULL,
    fname            VARCHAR(50)    NOT NULL,
    lname            VARCHAR(50)    NOT NULL,
    dob              DATE           NOT NULL,
    school           VARCHAR(100),
    is_walking       CHAR(1)        NOT NULL DEFAULT 'Y',
    allergies        VARCHAR(500),
    disability       VARCHAR(500),
    care_notes       VARCHAR(1000),
    consent_given    CHAR(1)        NOT NULL DEFAULT 'N',
    entered_by       INT            NOT NULL,
    is_active        CHAR(1)        NOT NULL DEFAULT 'Y',
    deactivated_by   INT,
    deactivated_at   DATETIME,
    deactivation_reason VARCHAR(300),
    CONSTRAINT pk_child PRIMARY KEY (child_id),
    CONSTRAINT ck_child_active CHECK (is_active IN ('Y', 'N')),
    CONSTRAINT ck_child_deactivation CHECK (is_active = 'Y' OR (deactivated_by IS NOT NULL AND deactivated_at IS NOT NULL)),
    CONSTRAINT fk_child_deactivated_by FOREIGN KEY (deactivated_by) REFERENCES person (person_id),
    CONSTRAINT ck_child_walking CHECK (is_walking IN ('Y', 'N')),
    CONSTRAINT ck_child_consent CHECK (consent_given IN ('Y', 'N')),
    CONSTRAINT fk_child_household FOREIGN KEY (household_id) REFERENCES household (household_id),
    CONSTRAINT fk_child_entered_by FOREIGN KEY (entered_by) REFERENCES person (person_id)
);

CREATE TABLE authorized_pickup (
    pickup_id        INT            NOT NULL AUTO_INCREMENT,
    household_id     INT            NOT NULL,
    full_name        VARCHAR(100)   NOT NULL,
    relationship     VARCHAR(50),
    phone            VARCHAR(20),
    is_restricted    CHAR(1)        NOT NULL DEFAULT 'N',
    CONSTRAINT pk_authorized_pickup PRIMARY KEY (pickup_id),
    CONSTRAINT ck_pickup_restricted CHECK (is_restricted IN ('Y', 'N')),
    CONSTRAINT fk_pickup_household FOREIGN KEY (household_id) REFERENCES household (household_id)
);

-- ------------------------------------------------------------------
-- Services, rooms, codes, attendance
-- ------------------------------------------------------------------
CREATE TABLE room (
    room_id          INT            NOT NULL AUTO_INCREMENT,
    name             VARCHAR(50)    NOT NULL,
    capacity         INT            NOT NULL,
    min_age          INT            NOT NULL,
    max_age          INT            NOT NULL,
    CONSTRAINT pk_room PRIMARY KEY (room_id),
    CONSTRAINT ck_room_capacity CHECK (capacity > 0),
    CONSTRAINT ck_room_ages CHECK (min_age >= 1 AND max_age <= 12 AND min_age <= max_age)
);

CREATE TABLE service (
    service_id       INT            NOT NULL AUTO_INCREMENT,
    name             VARCHAR(100)   NOT NULL,
    start_datetime   DATETIME       NOT NULL,
    status           VARCHAR(20)    NOT NULL DEFAULT 'Scheduled',
    CONSTRAINT pk_service PRIMARY KEY (service_id),
    CONSTRAINT ck_service_status CHECK (status IN ('Scheduled', 'Open', 'Closed'))
);

CREATE TABLE household_code (
    code_id          INT            NOT NULL AUTO_INCREMENT,
    household_id     INT            NOT NULL,
    service_id       INT            NOT NULL,
    code             VARCHAR(10)    NOT NULL,
    status           VARCHAR(20)    NOT NULL DEFAULT 'Active',
    CONSTRAINT pk_household_code PRIMARY KEY (code_id),
    CONSTRAINT uq_code_per_service UNIQUE (service_id, code),
    CONSTRAINT uq_household_per_service UNIQUE (household_id, service_id),
    CONSTRAINT ck_code_status CHECK (status IN ('Active', 'Expired', 'Void')),
    CONSTRAINT fk_code_household FOREIGN KEY (household_id) REFERENCES household (household_id),
    CONSTRAINT fk_code_service FOREIGN KEY (service_id) REFERENCES service (service_id)
);

CREATE TABLE attendance (
    attendance_id         INT            NOT NULL AUTO_INCREMENT,
    child_id              INT            NOT NULL,
    room_id               INT            NOT NULL,
    code_id               INT            NOT NULL,
    checkin_time          DATETIME       NOT NULL,
    checkin_volunteer_id  INT            NOT NULL,
    checkout_time         DATETIME,
    checkout_volunteer_id INT,
    status                VARCHAR(20)    NOT NULL DEFAULT 'Checked In',
    override_flag         CHAR(1)        NOT NULL DEFAULT 'N',
    override_approver_id  INT,
    room_override_reason  VARCHAR(200),
    released_to           VARCHAR(100),
    override_note         VARCHAR(500),
    cancelled_by          INT,
    cancelled_at          DATETIME,
    CONSTRAINT pk_attendance PRIMARY KEY (attendance_id),
    CONSTRAINT ck_attendance_status CHECK (status IN ('Checked In', 'Checked Out', 'Cancelled')),
    CONSTRAINT ck_attendance_override CHECK (override_flag IN ('Y', 'N')),
    CONSTRAINT ck_override_needs_approver CHECK (override_flag = 'N' OR override_approver_id IS NOT NULL),
    -- An override must record who the child was released to.
    CONSTRAINT ck_override_release CHECK (override_flag = 'N' OR released_to IS NOT NULL),
    -- Two-person rule: nobody approves their own override.
    CONSTRAINT ck_no_self_approval CHECK (override_approver_id IS NULL OR override_approver_id <> checkout_volunteer_id),
    -- Undo is never anonymous: a cancelled row must say who cancelled it and when.
    CONSTRAINT ck_cancel_audit CHECK (status <> 'Cancelled' OR (cancelled_by IS NOT NULL AND cancelled_at IS NOT NULL)),
    CONSTRAINT fk_att_child FOREIGN KEY (child_id) REFERENCES child (child_id),
    CONSTRAINT fk_att_room FOREIGN KEY (room_id) REFERENCES room (room_id),
    CONSTRAINT fk_att_code FOREIGN KEY (code_id) REFERENCES household_code (code_id),
    CONSTRAINT fk_att_checkin_vol FOREIGN KEY (checkin_volunteer_id) REFERENCES volunteer (person_id),
    CONSTRAINT fk_att_checkout_vol FOREIGN KEY (checkout_volunteer_id) REFERENCES volunteer (person_id),
    CONSTRAINT fk_att_override_approver FOREIGN KEY (override_approver_id) REFERENCES person (person_id),
    CONSTRAINT fk_att_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES person (person_id)
);

CREATE TABLE volunteer_attendance (
    vol_att_id       INT            NOT NULL AUTO_INCREMENT,
    service_id       INT            NOT NULL,
    person_id        INT            NOT NULL,
    room_id          INT,
    duty             VARCHAR(20)    NOT NULL,
    checkin_time     DATETIME       NOT NULL,
    CONSTRAINT pk_volunteer_attendance PRIMARY KEY (vol_att_id),
    CONSTRAINT ck_vol_duty CHECK (duty IN ('Room', 'Hallway', 'Counter')),
    CONSTRAINT ck_vol_room_duty CHECK (duty <> 'Room' OR room_id IS NOT NULL),
    CONSTRAINT fk_volatt_service FOREIGN KEY (service_id) REFERENCES service (service_id),
    CONSTRAINT fk_volatt_volunteer FOREIGN KEY (person_id) REFERENCES volunteer (person_id),
    CONSTRAINT fk_volatt_room FOREIGN KEY (room_id) REFERENCES room (room_id)
);

CREATE TABLE incident (
    incident_id      INT            NOT NULL AUTO_INCREMENT,
    service_id       INT            NOT NULL,
    room_id          INT,
    child_id         INT,
    reported_by      INT            NOT NULL,
    type             VARCHAR(30)    NOT NULL,
    description      VARCHAR(2000)  NOT NULL,
    reported_at      DATETIME       NOT NULL,
    CONSTRAINT pk_incident PRIMARY KEY (incident_id),
    CONSTRAINT fk_incident_service FOREIGN KEY (service_id) REFERENCES service (service_id),
    CONSTRAINT fk_incident_room FOREIGN KEY (room_id) REFERENCES room (room_id),
    CONSTRAINT fk_incident_child FOREIGN KEY (child_id) REFERENCES child (child_id),
    CONSTRAINT fk_incident_reporter FOREIGN KEY (reported_by) REFERENCES person (person_id)
);

-- ------------------------------------------------------------------
-- Work requests. Single-table inheritance: request_type says which Java subclass
-- the row is; type-specific columns are NULL for other types.
-- ------------------------------------------------------------------
CREATE TABLE work_request (
    request_id         INT            NOT NULL AUTO_INCREMENT,
    request_type       VARCHAR(30)    NOT NULL,
    status             VARCHAR(20)    NOT NULL,
    sender_id          INT            NOT NULL,
    receiver_org_id    INT            NOT NULL,
    assigned_to        INT,
    subject_id         INT            NOT NULL,
    related_request_id INT,
    message            VARCHAR(1000),
    resolution         VARCHAR(1000),
    check_result       VARCHAR(20),
    fee_paid           CHAR(1)        NOT NULL DEFAULT 'N',
    org_code           VARCHAR(20),
    scheduled_at       DATETIME,
    interview_outcome  VARCHAR(20),
    created_at         DATETIME       NOT NULL,
    updated_at         DATETIME,
    resolved_at        DATETIME,
    target_child_id    INT,
    target_person_id   INT,
    CONSTRAINT pk_work_request PRIMARY KEY (request_id),
    CONSTRAINT ck_wr_type CHECK (request_type IN ('Volunteer Application', 'Police Check', 'Disclosure', 'Interview',
                                                  'Removal Request')),
    -- A removal request names exactly one target: a child or a guardian.
    CONSTRAINT ck_wr_removal CHECK (request_type <> 'Removal Request'
                                    OR ((target_child_id IS NULL) <> (target_person_id IS NULL))),
    CONSTRAINT ck_wr_status CHECK (status IN ('Submitted', 'Accepted', 'Declined', 'Assigned', 'Completed',
                                              'Released', 'Disclosed', 'Scheduled', 'Confirmed', 'Cancelled')),
    CONSTRAINT ck_wr_result CHECK (check_result IS NULL OR check_result IN ('Clear', 'Record found')),
    CONSTRAINT ck_wr_outcome CHECK (interview_outcome IS NULL OR interview_outcome IN ('Passed', 'Not passed')),
    CONSTRAINT ck_wr_fee CHECK (fee_paid IN ('Y', 'N')),
    -- A police check needs the paid fee and the church's organization code.
    CONSTRAINT ck_wr_police_check CHECK (request_type <> 'Police Check' OR (fee_paid = 'Y' AND org_code IS NOT NULL)),
    -- A completed or released check must carry a result.
    CONSTRAINT ck_wr_check_result CHECK (request_type <> 'Police Check'
                                         OR status NOT IN ('Completed', 'Released') OR check_result IS NOT NULL),
    -- A disclosure always points to the police check it releases.
    CONSTRAINT ck_wr_disclosure CHECK (request_type <> 'Disclosure' OR related_request_id IS NOT NULL),
    CONSTRAINT ck_wr_interview CHECK (request_type <> 'Interview' OR scheduled_at IS NOT NULL),
    CONSTRAINT ck_wr_interview_done CHECK (request_type <> 'Interview' OR status <> 'Completed'
                                           OR interview_outcome IS NOT NULL),
    CONSTRAINT fk_wr_sender FOREIGN KEY (sender_id) REFERENCES person (person_id),
    CONSTRAINT fk_wr_receiver_org FOREIGN KEY (receiver_org_id) REFERENCES organization (org_id),
    CONSTRAINT fk_wr_assigned FOREIGN KEY (assigned_to) REFERENCES person (person_id),
    CONSTRAINT fk_wr_subject FOREIGN KEY (subject_id) REFERENCES person (person_id),
    CONSTRAINT fk_wr_related FOREIGN KEY (related_request_id) REFERENCES work_request (request_id),
    CONSTRAINT fk_wr_target_child FOREIGN KEY (target_child_id) REFERENCES child (child_id),
    CONSTRAINT fk_wr_target_person FOREIGN KEY (target_person_id) REFERENCES person (person_id)
);

CREATE INDEX ix_wr_receiver ON work_request (receiver_org_id, status);

-- ------------------------------------------------------------------
-- Structural data: the two enterprises, their organizations, and the rooms
-- ------------------------------------------------------------------
INSERT INTO enterprise (name, enterprise_type, police_org_code) VALUES ('Example Church', 'Church', 'EXC-4821');
SET @church = LAST_INSERT_ID();
INSERT INTO organization (enterprise_id, name, org_type) VALUES (@church, 'Kids Ministry', 'Kids Ministry');
INSERT INTO organization (enterprise_id, name, org_type) VALUES (@church, 'Pastoral Office', 'Pastoral Office');
INSERT INTO enterprise (name, enterprise_type) VALUES ('Metro Police Service', 'Police Service');
INSERT INTO organization (enterprise_id, name, org_type) VALUES (LAST_INSERT_ID(), 'Records Check Unit', 'Records Check Unit');

INSERT INTO room (name, capacity, min_age, max_age) VALUES ('Toddlers (1-2)', 15, 1, 2);
INSERT INTO room (name, capacity, min_age, max_age) VALUES ('Preschool (3-5)', 20, 3, 5);
INSERT INTO room (name, capacity, min_age, max_age) VALUES ('Early elementary (6-8)', 25, 6, 8);
INSERT INTO room (name, capacity, min_age, max_age) VALUES ('Preteens (9-12)', 25, 9, 12);
