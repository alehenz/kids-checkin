-- Church kids check-in system: Oracle DDL with sequences (v4)
-- v4: two enterprises (church and police service), organizations, police roles,
--     and WORK_REQUEST for volunteer onboarding across enterprises.
-- v3: ATTENDANCE gains cancelled_by / cancelled_at (undo audit trail),
--     released_to / override_note (no-code override), and the two-person rule.
-- Target: Oracle 23ai / 26ai (uses DROP ... IF EXISTS so the script can be re-run).
-- On Oracle 21c XE or older, delete the DROP section, or drop objects manually first.

------------------------------------------------------------
-- 1. Clean up (re-runnable during development)
------------------------------------------------------------
DROP TABLE IF EXISTS WORK_REQUEST CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS INCIDENT CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS VOLUNTEER_ATTENDANCE CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS ATTENDANCE CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS HOUSEHOLD_CODE CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS SERVICE CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS ROOM CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS AUTHORIZED_PICKUP CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS CHILD CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS VOLUNTEER CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS USER_ACCOUNT CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS PERSON_ROLE CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS PERSON CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS HOUSEHOLD CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS ORGANIZATION CASCADE CONSTRAINTS;
DROP TABLE IF EXISTS ENTERPRISE CASCADE CONSTRAINTS;

DROP SEQUENCE IF EXISTS seq_household;
DROP SEQUENCE IF EXISTS seq_person;
DROP SEQUENCE IF EXISTS seq_child;
DROP SEQUENCE IF EXISTS seq_pickup;
DROP SEQUENCE IF EXISTS seq_room;
DROP SEQUENCE IF EXISTS seq_service;
DROP SEQUENCE IF EXISTS seq_household_code;
DROP SEQUENCE IF EXISTS seq_attendance;
DROP SEQUENCE IF EXISTS seq_vol_attendance;
DROP SEQUENCE IF EXISTS seq_incident;
DROP SEQUENCE IF EXISTS seq_enterprise;
DROP SEQUENCE IF EXISTS seq_organization;
DROP SEQUENCE IF EXISTS seq_work_request;

------------------------------------------------------------
-- 2. Sequences (created before tables, because tables use them as defaults)
-- PERSON_ROLE, USER_ACCOUNT and VOLUNTEER have no sequence:
-- their key is person_id, borrowed from PERSON.
------------------------------------------------------------
CREATE SEQUENCE seq_household      START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_person         START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_child          START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_pickup         START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_room           START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_service        START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_household_code START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_attendance     START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_vol_attendance START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_incident       START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_enterprise     START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_organization   START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_work_request   START WITH 1 INCREMENT BY 1 NOCACHE;

------------------------------------------------------------
-- 3. Tables
------------------------------------------------------------
-- Ecosystem hierarchy: ENTERPRISE (church, police service) -> ORGANIZATION -> roles.
CREATE TABLE ENTERPRISE (
    enterprise_id    NUMBER(10)     DEFAULT seq_enterprise.NEXTVAL NOT NULL,
    name             VARCHAR2(100)  NOT NULL,
    enterprise_type  VARCHAR2(20)   NOT NULL,
    police_org_code  VARCHAR2(20),
    CONSTRAINT pk_enterprise PRIMARY KEY (enterprise_id),
    CONSTRAINT ck_enterprise_type CHECK (enterprise_type IN ('Church', 'Police Service')),
    -- Only a church holds the code its volunteers use when requesting police checks.
    CONSTRAINT ck_enterprise_code CHECK (police_org_code IS NULL OR enterprise_type = 'Church')
);

CREATE TABLE ORGANIZATION (
    org_id           NUMBER(10)     DEFAULT seq_organization.NEXTVAL NOT NULL,
    enterprise_id    NUMBER(10)     NOT NULL,
    name             VARCHAR2(100)  NOT NULL,
    org_type         VARCHAR2(30)   NOT NULL,
    CONSTRAINT pk_organization PRIMARY KEY (org_id),
    CONSTRAINT uq_org_type UNIQUE (org_type),
    CONSTRAINT ck_org_type CHECK (org_type IN ('Kids Ministry', 'Pastoral Office', 'Records Check Unit'))
);

CREATE TABLE HOUSEHOLD (
    household_id     NUMBER(10)     DEFAULT seq_household.NEXTVAL NOT NULL,
    household_name   VARCHAR2(100)  NOT NULL,
    address          VARCHAR2(200),
    status           VARCHAR2(20)   DEFAULT 'Active' NOT NULL,
    CONSTRAINT pk_household PRIMARY KEY (household_id),
    CONSTRAINT ck_household_status CHECK (status IN ('Active', 'Pending'))
);

CREATE TABLE PERSON (
    person_id        NUMBER(10)     DEFAULT seq_person.NEXTVAL NOT NULL,
    household_id     NUMBER(10),
    fname            VARCHAR2(50)   NOT NULL,
    lname            VARCHAR2(50)   NOT NULL,
    dob              DATE,
    email            VARCHAR2(100),
    phone            VARCHAR2(20)   NOT NULL,
    CONSTRAINT pk_person PRIMARY KEY (person_id)
);

CREATE TABLE PERSON_ROLE (
    person_id        NUMBER(10)     NOT NULL,
    role             VARCHAR2(20)   NOT NULL,
    org_id           NUMBER(10)     NOT NULL,
    CONSTRAINT pk_person_role PRIMARY KEY (person_id, role),
    CONSTRAINT ck_person_role CHECK (role IN ('Guardian', 'Volunteer', 'Admin', 'Police Clerk', 'Police Supervisor'))
);

CREATE TABLE USER_ACCOUNT (
    person_id        NUMBER(10)     NOT NULL,
    username         VARCHAR2(50)   NOT NULL,
    password_hash    VARCHAR2(255)  NOT NULL,
    CONSTRAINT pk_user_account PRIMARY KEY (person_id),
    CONSTRAINT uq_user_account_username UNIQUE (username)
);

CREATE TABLE VOLUNTEER (
    person_id        NUMBER(10)     NOT NULL,
    clearance_status VARCHAR2(20)   DEFAULT 'Pending' NOT NULL,
    check_date       DATE,
    reviewed_by      NUMBER(10),
    CONSTRAINT pk_volunteer PRIMARY KEY (person_id),
    CONSTRAINT ck_volunteer_status CHECK (clearance_status IN ('Pending', 'Approved', 'Rejected', 'Inactive'))
);

CREATE TABLE CHILD (
    child_id         NUMBER(10)     DEFAULT seq_child.NEXTVAL NOT NULL,
    household_id     NUMBER(10)     NOT NULL,
    fname            VARCHAR2(50)   NOT NULL,
    lname            VARCHAR2(50)   NOT NULL,
    dob              DATE           NOT NULL,
    school           VARCHAR2(100),
    is_walking       CHAR(1)        DEFAULT 'Y' NOT NULL,
    allergies        VARCHAR2(500),
    disability       VARCHAR2(500),
    care_notes       VARCHAR2(1000),
    consent_given    CHAR(1)        DEFAULT 'N' NOT NULL,
    entered_by       NUMBER(10)     NOT NULL,
    CONSTRAINT pk_child PRIMARY KEY (child_id),
    CONSTRAINT ck_child_walking CHECK (is_walking IN ('Y', 'N')),
    CONSTRAINT ck_child_consent CHECK (consent_given IN ('Y', 'N'))
);

CREATE TABLE AUTHORIZED_PICKUP (
    pickup_id        NUMBER(10)     DEFAULT seq_pickup.NEXTVAL NOT NULL,
    household_id     NUMBER(10)     NOT NULL,
    full_name        VARCHAR2(100)  NOT NULL,
    relationship     VARCHAR2(50),
    phone            VARCHAR2(20),
    is_restricted    CHAR(1)        DEFAULT 'N' NOT NULL,
    CONSTRAINT pk_authorized_pickup PRIMARY KEY (pickup_id),
    CONSTRAINT ck_pickup_restricted CHECK (is_restricted IN ('Y', 'N'))
);

CREATE TABLE ROOM (
    room_id          NUMBER(10)     DEFAULT seq_room.NEXTVAL NOT NULL,
    name             VARCHAR2(50)   NOT NULL,
    capacity         NUMBER(3)      NOT NULL,
    min_age          NUMBER(2)      NOT NULL,
    max_age          NUMBER(2)      NOT NULL,
    CONSTRAINT pk_room PRIMARY KEY (room_id),
    CONSTRAINT ck_room_capacity CHECK (capacity > 0),
    CONSTRAINT ck_room_ages CHECK (min_age >= 1 AND max_age <= 12 AND min_age <= max_age)
);

CREATE TABLE SERVICE (
    service_id       NUMBER(10)     DEFAULT seq_service.NEXTVAL NOT NULL,
    name             VARCHAR2(100)  NOT NULL,
    start_datetime   DATE           NOT NULL,
    status           VARCHAR2(20)   DEFAULT 'Scheduled' NOT NULL,
    CONSTRAINT pk_service PRIMARY KEY (service_id),
    CONSTRAINT ck_service_status CHECK (status IN ('Scheduled', 'Open', 'Closed'))
);

CREATE TABLE HOUSEHOLD_CODE (
    code_id          NUMBER(10)     DEFAULT seq_household_code.NEXTVAL NOT NULL,
    household_id     NUMBER(10)     NOT NULL,
    service_id       NUMBER(10)     NOT NULL,
    code             VARCHAR2(10)   NOT NULL,
    status           VARCHAR2(20)   DEFAULT 'Active' NOT NULL,
    CONSTRAINT pk_household_code PRIMARY KEY (code_id),
    CONSTRAINT uq_code_per_service UNIQUE (service_id, code),
    CONSTRAINT uq_household_per_service UNIQUE (household_id, service_id),
    CONSTRAINT ck_code_status CHECK (status IN ('Active', 'Expired', 'Void'))
);

CREATE TABLE ATTENDANCE (
    attendance_id         NUMBER(10)     DEFAULT seq_attendance.NEXTVAL NOT NULL,
    child_id              NUMBER(10)     NOT NULL,
    room_id               NUMBER(10)     NOT NULL,
    code_id               NUMBER(10)     NOT NULL,
    checkin_time          DATE           DEFAULT SYSDATE NOT NULL,
    checkin_volunteer_id  NUMBER(10)     NOT NULL,
    checkout_time         DATE,
    checkout_volunteer_id NUMBER(10),
    status                VARCHAR2(20)   DEFAULT 'Checked In' NOT NULL,
    override_flag         CHAR(1)        DEFAULT 'N' NOT NULL,
    override_approver_id  NUMBER(10),
    room_override_reason  VARCHAR2(200),
    released_to           VARCHAR2(100),
    override_note         VARCHAR2(500),
    cancelled_by          NUMBER(10),
    cancelled_at          DATE,
    CONSTRAINT pk_attendance PRIMARY KEY (attendance_id),
    CONSTRAINT ck_attendance_status CHECK (status IN ('Checked In', 'Checked Out', 'Cancelled')),
    CONSTRAINT ck_attendance_override CHECK (override_flag IN ('Y', 'N')),
    CONSTRAINT ck_override_needs_approver CHECK (override_flag = 'N' OR override_approver_id IS NOT NULL),
    -- An override must record who the child was released to.
    CONSTRAINT ck_override_release CHECK (override_flag = 'N' OR released_to IS NOT NULL),
    -- Two-person rule: nobody approves their own override.
    CONSTRAINT ck_no_self_approval CHECK (override_approver_id IS NULL OR override_approver_id <> checkout_volunteer_id),
    -- Undo is never anonymous: a cancelled row must say who cancelled it and when.
    CONSTRAINT ck_cancel_audit CHECK (status <> 'Cancelled' OR (cancelled_by IS NOT NULL AND cancelled_at IS NOT NULL))
);

CREATE TABLE VOLUNTEER_ATTENDANCE (
    vol_att_id       NUMBER(10)     DEFAULT seq_vol_attendance.NEXTVAL NOT NULL,
    service_id       NUMBER(10)     NOT NULL,
    person_id        NUMBER(10)     NOT NULL,
    room_id          NUMBER(10),
    duty             VARCHAR2(20)   NOT NULL,
    checkin_time     DATE           DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_volunteer_attendance PRIMARY KEY (vol_att_id),
    CONSTRAINT ck_vol_duty CHECK (duty IN ('Room', 'Hallway', 'Counter')),
    CONSTRAINT ck_vol_room_duty CHECK (duty <> 'Room' OR room_id IS NOT NULL)
);

CREATE TABLE INCIDENT (
    incident_id      NUMBER(10)     DEFAULT seq_incident.NEXTVAL NOT NULL,
    service_id       NUMBER(10)     NOT NULL,
    room_id          NUMBER(10),
    child_id         NUMBER(10),
    reported_by      NUMBER(10)     NOT NULL,
    type             VARCHAR2(30)   NOT NULL,
    description      VARCHAR2(2000) NOT NULL,
    reported_at      DATE           DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_incident PRIMARY KEY (incident_id)
);

-- Single-table inheritance: one row per work request; request_type says which Java
-- subclass it is, and type-specific columns are NULL for other types.
CREATE TABLE WORK_REQUEST (
    request_id         NUMBER(10)     DEFAULT seq_work_request.NEXTVAL NOT NULL,
    request_type       VARCHAR2(30)   NOT NULL,
    status             VARCHAR2(20)   NOT NULL,
    sender_id          NUMBER(10)     NOT NULL,
    receiver_org_id    NUMBER(10)     NOT NULL,
    assigned_to        NUMBER(10),
    subject_id         NUMBER(10)     NOT NULL,
    related_request_id NUMBER(10),
    message            VARCHAR2(1000),
    resolution         VARCHAR2(1000),
    check_result       VARCHAR2(20),
    fee_paid           CHAR(1)        DEFAULT 'N' NOT NULL,
    org_code           VARCHAR2(20),
    scheduled_at       DATE,
    interview_outcome  VARCHAR2(20),
    created_at         DATE           DEFAULT SYSDATE NOT NULL,
    updated_at         DATE,
    resolved_at        DATE,
    CONSTRAINT pk_work_request PRIMARY KEY (request_id),
    CONSTRAINT ck_wr_type CHECK (request_type IN ('Volunteer Application', 'Police Check', 'Disclosure', 'Interview')),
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
                                           OR interview_outcome IS NOT NULL)
);

------------------------------------------------------------
-- 4. Foreign keys
------------------------------------------------------------
ALTER TABLE PERSON ADD CONSTRAINT fk_person_household
    FOREIGN KEY (household_id) REFERENCES HOUSEHOLD (household_id);

ALTER TABLE PERSON_ROLE ADD CONSTRAINT fk_role_person
    FOREIGN KEY (person_id) REFERENCES PERSON (person_id);

ALTER TABLE PERSON_ROLE ADD CONSTRAINT fk_role_org
    FOREIGN KEY (org_id) REFERENCES ORGANIZATION (org_id);

ALTER TABLE ORGANIZATION ADD CONSTRAINT fk_org_enterprise
    FOREIGN KEY (enterprise_id) REFERENCES ENTERPRISE (enterprise_id);

ALTER TABLE WORK_REQUEST ADD CONSTRAINT fk_wr_sender
    FOREIGN KEY (sender_id) REFERENCES PERSON (person_id);

ALTER TABLE WORK_REQUEST ADD CONSTRAINT fk_wr_receiver_org
    FOREIGN KEY (receiver_org_id) REFERENCES ORGANIZATION (org_id);

ALTER TABLE WORK_REQUEST ADD CONSTRAINT fk_wr_assigned
    FOREIGN KEY (assigned_to) REFERENCES PERSON (person_id);

ALTER TABLE WORK_REQUEST ADD CONSTRAINT fk_wr_subject
    FOREIGN KEY (subject_id) REFERENCES PERSON (person_id);

ALTER TABLE WORK_REQUEST ADD CONSTRAINT fk_wr_related
    FOREIGN KEY (related_request_id) REFERENCES WORK_REQUEST (request_id);

ALTER TABLE USER_ACCOUNT ADD CONSTRAINT fk_account_person
    FOREIGN KEY (person_id) REFERENCES PERSON (person_id);

ALTER TABLE VOLUNTEER ADD CONSTRAINT fk_volunteer_person
    FOREIGN KEY (person_id) REFERENCES PERSON (person_id);

ALTER TABLE VOLUNTEER ADD CONSTRAINT fk_volunteer_reviewer
    FOREIGN KEY (reviewed_by) REFERENCES PERSON (person_id);

ALTER TABLE CHILD ADD CONSTRAINT fk_child_household
    FOREIGN KEY (household_id) REFERENCES HOUSEHOLD (household_id);

ALTER TABLE CHILD ADD CONSTRAINT fk_child_entered_by
    FOREIGN KEY (entered_by) REFERENCES PERSON (person_id);

ALTER TABLE AUTHORIZED_PICKUP ADD CONSTRAINT fk_pickup_household
    FOREIGN KEY (household_id) REFERENCES HOUSEHOLD (household_id);

ALTER TABLE HOUSEHOLD_CODE ADD CONSTRAINT fk_code_household
    FOREIGN KEY (household_id) REFERENCES HOUSEHOLD (household_id);

ALTER TABLE HOUSEHOLD_CODE ADD CONSTRAINT fk_code_service
    FOREIGN KEY (service_id) REFERENCES SERVICE (service_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_child
    FOREIGN KEY (child_id) REFERENCES CHILD (child_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_room
    FOREIGN KEY (room_id) REFERENCES ROOM (room_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_code
    FOREIGN KEY (code_id) REFERENCES HOUSEHOLD_CODE (code_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_checkin_vol
    FOREIGN KEY (checkin_volunteer_id) REFERENCES VOLUNTEER (person_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_checkout_vol
    FOREIGN KEY (checkout_volunteer_id) REFERENCES VOLUNTEER (person_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_override_approver
    FOREIGN KEY (override_approver_id) REFERENCES PERSON (person_id);

ALTER TABLE ATTENDANCE ADD CONSTRAINT fk_att_cancelled_by
    FOREIGN KEY (cancelled_by) REFERENCES PERSON (person_id);

ALTER TABLE VOLUNTEER_ATTENDANCE ADD CONSTRAINT fk_volatt_service
    FOREIGN KEY (service_id) REFERENCES SERVICE (service_id);

ALTER TABLE VOLUNTEER_ATTENDANCE ADD CONSTRAINT fk_volatt_volunteer
    FOREIGN KEY (person_id) REFERENCES VOLUNTEER (person_id);

ALTER TABLE VOLUNTEER_ATTENDANCE ADD CONSTRAINT fk_volatt_room
    FOREIGN KEY (room_id) REFERENCES ROOM (room_id);

ALTER TABLE INCIDENT ADD CONSTRAINT fk_incident_service
    FOREIGN KEY (service_id) REFERENCES SERVICE (service_id);

ALTER TABLE INCIDENT ADD CONSTRAINT fk_incident_room
    FOREIGN KEY (room_id) REFERENCES ROOM (room_id);

ALTER TABLE INCIDENT ADD CONSTRAINT fk_incident_child
    FOREIGN KEY (child_id) REFERENCES CHILD (child_id);

ALTER TABLE INCIDENT ADD CONSTRAINT fk_incident_reporter
    FOREIGN KEY (reported_by) REFERENCES PERSON (person_id);

------------------------------------------------------------
-- 5. Indexes
------------------------------------------------------------
CREATE INDEX ix_attendance_code ON ATTENDANCE (code_id);
CREATE INDEX ix_wr_subject ON WORK_REQUEST (subject_id);
CREATE INDEX ix_wr_receiver ON WORK_REQUEST (receiver_org_id, status);

------------------------------------------------------------
-- 6. Structural data: the two enterprises and their organizations
------------------------------------------------------------
INSERT INTO ENTERPRISE (name, enterprise_type, police_org_code) VALUES ('Grace Community Church', 'Church', 'GCC-4821');
INSERT INTO ORGANIZATION (enterprise_id, name, org_type) VALUES (seq_enterprise.CURRVAL, 'Kids Ministry', 'Kids Ministry');
INSERT INTO ORGANIZATION (enterprise_id, name, org_type) VALUES (seq_enterprise.CURRVAL, 'Pastoral Office', 'Pastoral Office');
INSERT INTO ENTERPRISE (name, enterprise_type) VALUES ('Metro Police Service', 'Police Service');
INSERT INTO ORGANIZATION (enterprise_id, name, org_type) VALUES (seq_enterprise.CURRVAL, 'Records Check Unit', 'Records Check Unit');

------------------------------------------------------------
-- 7. Seed data: rooms for the four age groups (capacity is a placeholder)
------------------------------------------------------------
INSERT INTO ROOM (name, capacity, min_age, max_age) VALUES ('Toddlers (1-2)', 15, 1, 2);
INSERT INTO ROOM (name, capacity, min_age, max_age) VALUES ('Preschool (3-5)', 20, 3, 5);
INSERT INTO ROOM (name, capacity, min_age, max_age) VALUES ('Early elementary (6-8)', 25, 6, 8);
INSERT INTO ROOM (name, capacity, min_age, max_age) VALUES ('Preteens (9-12)', 25, 9, 12);
COMMIT;
