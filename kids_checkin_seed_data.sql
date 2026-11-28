-- Test data for the Kids Check-In app. Run AFTER kids_checkin_schema_v4.sql.
-- Uses seq.CURRVAL to link rows, so run the whole script in one session.
-- Logins (demo passwords, SHA-256 hashed):
--   dreyes / Admin123!      Pastor, Admin + approved Volunteer
--   mlopez / Volunteer123!  Parent AND approved Volunteer (one person, two roles)
--   ksmith / Volunteer123!  Volunteer with PENDING clearance, police check just submitted
--   pclerk / Police123!     Police Records Clerk (Metro Police Service)
--   psuper / Police123!     Police Records Supervisor (Metro Police Service)

-- Pastor / admin (no household)
INSERT INTO person (fname, lname, email, phone) VALUES ('Daniel', 'Reyes', 'dreyes@church.test', '416-555-0100');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Admin', (SELECT org_id FROM organization WHERE org_type = 'Pastoral Office'));
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Volunteer', (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'));
INSERT INTO user_account VALUES (seq_person.CURRVAL, 'dreyes',
    '3eb3fe66b31e3b4d10fa70b5cad49c7112294af6ae4e476a1c405155d45aa121');
INSERT INTO volunteer VALUES (seq_person.CURRVAL, 'Approved', TRUNC(SYSDATE) - 60, NULL);

-- Lopez household: Maria is a guardian and an approved volunteer
INSERT INTO household (household_name, address) VALUES ('Lopez', '12 Maple Ave, Toronto');
INSERT INTO person (household_id, fname, lname, email, phone)
    VALUES (seq_household.CURRVAL, 'Maria', 'Lopez', 'mlopez@mail.test', '416-555-0111');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Guardian', (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'));
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Volunteer', (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'));
INSERT INTO user_account VALUES (seq_person.CURRVAL, 'mlopez',
    '00e74caf341b3278ce781ee45e63d77aef14dff516b93d0842c1b5a6c0e5d6a1');
INSERT INTO volunteer VALUES (seq_person.CURRVAL, 'Approved', TRUNC(SYSDATE) - 30,
    (SELECT person_id FROM user_account WHERE username = 'dreyes'));
INSERT INTO person (household_id, fname, lname, phone)
    VALUES (seq_household.CURRVAL, 'Carlos', 'Lopez', '416-555-0112');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Guardian', (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'));
-- Sofia, age 4, peanut allergy (prints in full on her tag)
INSERT INTO child (household_id, fname, lname, dob, school, allergies, consent_given, entered_by)
    VALUES (seq_household.CURRVAL, 'Sofia', 'Lopez', ADD_MONTHS(TRUNC(SYSDATE), -50), NULL,
            'Peanuts (severe, EpiPen in bag)', 'Y', seq_person.CURRVAL);
-- Mateo, age 7, care needs (tag shows only "SEE CARE NOTES")
INSERT INTO child (household_id, fname, lname, dob, school, disability, care_notes, consent_given, entered_by)
    VALUES (seq_household.CURRVAL, 'Mateo', 'Lopez', ADD_MONTHS(TRUNC(SYSDATE), -86), 'Maple PS',
            'Autism spectrum', 'Sensitive to loud noise; quiet corner helps', 'Y', seq_person.CURRVAL);
INSERT INTO authorized_pickup (household_id, full_name, relationship, phone)
    VALUES (seq_household.CURRVAL, 'Rosa Martinez', 'Grandmother', '416-555-0119');
-- Do-not-release entry (custody situation): tests the RESTRICTED path of the override flow
INSERT INTO authorized_pickup (household_id, full_name, relationship, is_restricted)
    VALUES (seq_household.CURRVAL, 'Jorge Lopez', 'Uncle', 'Y');

-- Chen household: tests the walking rule, the age scope, and claiming a login
-- (Grace has no account: claim with last name Chen, phone 416-555-0122)
INSERT INTO household (household_name, address) VALUES ('Chen', '48 Oak St, Toronto');
INSERT INTO person (household_id, fname, lname, email, phone)
    VALUES (seq_household.CURRVAL, 'Grace', 'Chen', 'gchen@mail.test', '416-555-0122');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Guardian', (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'));
-- Leo, age 2, walking: goes to Toddlers
INSERT INTO child (household_id, fname, lname, dob, is_walking, consent_given, entered_by)
    VALUES (seq_household.CURRVAL, 'Leo', 'Chen', ADD_MONTHS(TRUNC(SYSDATE), -28), 'Y', 'Y', seq_person.CURRVAL);
-- Mia, age 1, NOT walking: check-in should be refused
INSERT INTO child (household_id, fname, lname, dob, is_walking, consent_given, entered_by)
    VALUES (seq_household.CURRVAL, 'Mia', 'Chen', ADD_MONTHS(TRUNC(SYSDATE), -14), 'N', 'Y', seq_person.CURRVAL);
-- Ethan, age 13: out of scope, check-in should be refused
INSERT INTO child (household_id, fname, lname, dob, consent_given, entered_by)
    VALUES (seq_household.CURRVAL, 'Ethan', 'Chen', ADD_MONTHS(TRUNC(SYSDATE), -160), 'Y', seq_person.CURRVAL);

-- Volunteer with pending clearance (cannot start a shift)
INSERT INTO person (fname, lname, email, phone) VALUES ('Kevin', 'Smith', 'ksmith@mail.test', '416-555-0133');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Volunteer', (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'));
INSERT INTO user_account VALUES (seq_person.CURRVAL, 'ksmith',
    '00e74caf341b3278ce781ee45e63d77aef14dff516b93d0842c1b5a6c0e5d6a1');
INSERT INTO volunteer VALUES (seq_person.CURRVAL, 'Pending', NULL, NULL);

-- Two open services today
INSERT INTO service (name, start_datetime, status) VALUES ('Sunday 9 AM', TRUNC(SYSDATE) + 9/24, 'Open');
INSERT INTO service (name, start_datetime, status) VALUES ('Sunday 11 AM', TRUNC(SYSDATE) + 11/24, 'Open');

-- Police Records Check Unit staff (second enterprise)
INSERT INTO person (fname, lname, email, phone) VALUES ('Priya', 'Nair', 'pnair@metropolice.test', '416-555-0200');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Police Clerk', (SELECT org_id FROM organization WHERE org_type = 'Records Check Unit'));
INSERT INTO user_account VALUES (seq_person.CURRVAL, 'pclerk', '6db5e36bf9e49befc8508669e09eb38829d2cd0e895eec51752caa70b8855b01');
INSERT INTO person (fname, lname, email, phone) VALUES ('Tom', 'Walsh', 'twalsh@metropolice.test', '416-555-0201');
INSERT INTO person_role VALUES (seq_person.CURRVAL, 'Police Supervisor', (SELECT org_id FROM organization WHERE org_type = 'Records Check Unit'));
INSERT INTO user_account VALUES (seq_person.CURRVAL, 'psuper', '6db5e36bf9e49befc8508669e09eb38829d2cd0e895eec51752caa70b8855b01');

-- Onboarding history for Maria Lopez (approved): the full work request lifecycle, completed
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, message, resolution,
                          created_at, resolved_at)
    VALUES ('Volunteer Application', 'Accepted', (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            (SELECT org_id FROM organization WHERE org_type = 'Pastoral Office'),
            (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            'I would love to help in the preschool room.', 'Welcome to the team.',
            TRUNC(SYSDATE) - 75, TRUNC(SYSDATE) - 74);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, assigned_to, subject_id,
                          resolution, check_result, fee_paid, org_code, created_at, resolved_at)
    VALUES ('Police Check', 'Released', (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            (SELECT org_id FROM organization WHERE org_type = 'Records Check Unit'),
            (SELECT person_id FROM user_account WHERE username = 'pclerk'),
            (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            'No records found.', 'Clear', 'Y', 'GCC-4821', TRUNC(SYSDATE) - 73, TRUNC(SYSDATE) - 40);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, related_request_id,
                          resolution, check_result, created_at, resolved_at)
    VALUES ('Disclosure', 'Disclosed', (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            (SELECT org_id FROM organization WHERE org_type = 'Records Check Unit'),
            (SELECT person_id FROM user_account WHERE username = 'mlopez'), seq_work_request.CURRVAL,
            'No records found.', 'Clear', TRUNC(SYSDATE) - 39, TRUNC(SYSDATE) - 38);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, assigned_to, subject_id,
                          scheduled_at, interview_outcome, resolution, created_at, resolved_at)
    VALUES ('Interview', 'Completed', (SELECT person_id FROM user_account WHERE username = 'dreyes'),
            (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry'),
            (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            (SELECT person_id FROM user_account WHERE username = 'mlopez'),
            TRUNC(SYSDATE) - 35 + 19/24, 'Passed', 'Served in kids ministry at her previous church for 3 years.',
            TRUNC(SYSDATE) - 37, TRUNC(SYSDATE) - 35);

-- Kevin Smith (pending): application accepted, police check just submitted. The demo continues from here.
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, message, resolution,
                          created_at, resolved_at)
    VALUES ('Volunteer Application', 'Accepted', (SELECT person_id FROM user_account WHERE username = 'ksmith'),
            (SELECT org_id FROM organization WHERE org_type = 'Pastoral Office'),
            (SELECT person_id FROM user_account WHERE username = 'ksmith'),
            'I teach grade 4 and want to serve on Sundays.', 'Thanks Kevin, please submit your police check.',
            TRUNC(SYSDATE) - 3, TRUNC(SYSDATE) - 2);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, message,
                          fee_paid, org_code, created_at)
    VALUES ('Police Check', 'Submitted', (SELECT person_id FROM user_account WHERE username = 'ksmith'),
            (SELECT org_id FROM organization WHERE org_type = 'Records Check Unit'),
            (SELECT person_id FROM user_account WHERE username = 'ksmith'),
            'Vulnerable sector check for volunteering with children.', 'Y', 'GCC-4821', TRUNC(SYSDATE) - 1);

-- A future service, Scheduled, for the admin Services tab
INSERT INTO service (name, start_datetime, status) VALUES ('Wednesday 7 PM', TRUNC(SYSDATE) + 3 + 19/24, 'Scheduled');

-- Last week's service, Closed, with history for the Lopez family and one incident
INSERT INTO service (name, start_datetime, status) VALUES ('Sunday 11 AM', TRUNC(SYSDATE) - 7 + 11/24, 'Closed');
INSERT INTO household_code (household_id, service_id, code, status)
    VALUES ((SELECT household_id FROM household WHERE household_name = 'Lopez'), seq_service.CURRVAL, 'H7PQ', 'Expired');
INSERT INTO attendance (child_id, room_id, code_id, checkin_time, checkin_volunteer_id,
                        checkout_time, checkout_volunteer_id, status)
    VALUES ((SELECT child_id FROM child WHERE fname = 'Sofia' AND lname = 'Lopez'),
            (SELECT room_id FROM room WHERE min_age = 3),
            seq_household_code.CURRVAL, TRUNC(SYSDATE) - 7 + 10.9/24,
            (SELECT person_id FROM user_account WHERE username = 'dreyes'),
            TRUNC(SYSDATE) - 7 + 12.3/24, (SELECT person_id FROM user_account WHERE username = 'dreyes'),
            'Checked Out');
INSERT INTO attendance (child_id, room_id, code_id, checkin_time, checkin_volunteer_id,
                        checkout_time, checkout_volunteer_id, status)
    VALUES ((SELECT child_id FROM child WHERE fname = 'Mateo' AND lname = 'Lopez'),
            (SELECT room_id FROM room WHERE min_age = 6),
            seq_household_code.CURRVAL, TRUNC(SYSDATE) - 7 + 10.9/24,
            (SELECT person_id FROM user_account WHERE username = 'dreyes'),
            TRUNC(SYSDATE) - 7 + 12.3/24, (SELECT person_id FROM user_account WHERE username = 'dreyes'),
            'Checked Out');
INSERT INTO incident (service_id, room_id, child_id, reported_by, type, description, reported_at)
    VALUES (seq_service.CURRVAL, (SELECT room_id FROM room WHERE min_age = 6),
            (SELECT child_id FROM child WHERE fname = 'Mateo' AND lname = 'Lopez'),
            (SELECT person_id FROM user_account WHERE username = 'dreyes'),
            'Behavior', 'Overwhelmed during worship music; moved to the quiet corner, calm within 10 minutes.',
            TRUNC(SYSDATE) - 7 + 11.5/24);

COMMIT;
