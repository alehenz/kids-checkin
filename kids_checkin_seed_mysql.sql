-- Kids Check-In: MySQL test data. Run AFTER kids_checkin_schema_mysql.sql, as one script.
-- Uses session variables (@name) to link rows, so run the whole file in one session.
-- Logins (demo passwords, SHA-256 hashed):
--   dreyes / Admin123!      Pastor, Admin + approved Volunteer
--   mlopez / Volunteer123!  Parent AND approved Volunteer (one person, two roles)
--   ksmith / Volunteer123!  Volunteer with PENDING clearance, police check just submitted
--   pclerk / Police123!     Police Records Clerk (Metro Police Service)
--   psuper / Police123!     Police Records Supervisor (Metro Police Service)

SET @kids     = (SELECT org_id FROM organization WHERE org_type = 'Kids Ministry');
SET @pastoral = (SELECT org_id FROM organization WHERE org_type = 'Pastoral Office');
SET @records  = (SELECT org_id FROM organization WHERE org_type = 'Records Check Unit');
SET @admin_hash     = '3eb3fe66b31e3b4d10fa70b5cad49c7112294af6ae4e476a1c405155d45aa121';
SET @volunteer_hash = '00e74caf341b3278ce781ee45e63d77aef14dff516b93d0842c1b5a6c0e5d6a1';
SET @police_hash    = '6db5e36bf9e49befc8508669e09eb38829d2cd0e895eec51752caa70b8855b01';

-- Pastor / admin (no household)
INSERT INTO person (fname, lname, email, phone) VALUES ('Daniel', 'Reyes', 'dreyes@church.test', '416-555-0100');
SET @dreyes = LAST_INSERT_ID();
INSERT INTO person_role (person_id, role, org_id) VALUES (@dreyes, 'Admin', @pastoral), (@dreyes, 'Volunteer', @kids);
INSERT INTO user_account (person_id, username, password_hash) VALUES (@dreyes, 'dreyes', @admin_hash);
INSERT INTO volunteer (person_id, clearance_status, check_date) VALUES (@dreyes, 'Approved', CURDATE() - INTERVAL 60 DAY);

-- Lopez household: Maria is a guardian and an approved volunteer
INSERT INTO household (household_name, address) VALUES ('Lopez', '12 Maple Ave, Toronto');
SET @lopez = LAST_INSERT_ID();
INSERT INTO person (household_id, fname, lname, email, phone)
    VALUES (@lopez, 'Maria', 'Lopez', 'mlopez@mail.test', '416-555-0111');
SET @mlopez = LAST_INSERT_ID();
INSERT INTO person_role (person_id, role, org_id) VALUES (@mlopez, 'Guardian', @kids), (@mlopez, 'Volunteer', @kids);
INSERT INTO user_account (person_id, username, password_hash) VALUES (@mlopez, 'mlopez', @volunteer_hash);
INSERT INTO volunteer (person_id, clearance_status, check_date, reviewed_by)
    VALUES (@mlopez, 'Approved', CURDATE() - INTERVAL 30 DAY, @dreyes);
INSERT INTO person (household_id, fname, lname, phone) VALUES (@lopez, 'Carlos', 'Lopez', '416-555-0112');
INSERT INTO person_role (person_id, role, org_id) VALUES (LAST_INSERT_ID(), 'Guardian', @kids);
-- Sofia, age 4, peanut allergy (prints in full on her tag)
INSERT INTO child (household_id, fname, lname, dob, allergies, consent_given, entered_by)
    VALUES (@lopez, 'Sofia', 'Lopez', CURDATE() - INTERVAL 50 MONTH, 'Peanuts (severe, EpiPen in bag)', 'Y', @mlopez);
SET @sofia = LAST_INSERT_ID();
-- Mateo, age 7, care needs (tag shows only "SEE CARE NOTES")
INSERT INTO child (household_id, fname, lname, dob, school, disability, care_notes, consent_given, entered_by)
    VALUES (@lopez, 'Mateo', 'Lopez', CURDATE() - INTERVAL 86 MONTH, 'Maple PS', 'Autism spectrum',
            'Sensitive to loud noise; quiet corner helps', 'Y', @mlopez);
SET @mateo = LAST_INSERT_ID();
INSERT INTO authorized_pickup (household_id, full_name, relationship, phone)
    VALUES (@lopez, 'Rosa Martinez', 'Grandmother', '416-555-0119');
-- Do-not-release entry (custody situation): tests the RESTRICTED path of the override flow
INSERT INTO authorized_pickup (household_id, full_name, relationship, is_restricted)
    VALUES (@lopez, 'Jorge Lopez', 'Uncle', 'Y');

-- Chen household: tests the walking rule, the age scope, and claiming a login
-- (Grace has no account: claim with last name Chen, phone 416-555-0122)
INSERT INTO household (household_name, address) VALUES ('Chen', '48 Oak St, Toronto');
SET @chen = LAST_INSERT_ID();
INSERT INTO person (household_id, fname, lname, email, phone)
    VALUES (@chen, 'Grace', 'Chen', 'gchen@mail.test', '416-555-0122');
SET @gchen = LAST_INSERT_ID();
INSERT INTO person_role (person_id, role, org_id) VALUES (@gchen, 'Guardian', @kids);
-- Leo, age 2, walking: goes to Toddlers
INSERT INTO child (household_id, fname, lname, dob, is_walking, consent_given, entered_by)
    VALUES (@chen, 'Leo', 'Chen', CURDATE() - INTERVAL 28 MONTH, 'Y', 'Y', @gchen);
-- Mia, age 1, NOT walking: check-in should be refused
INSERT INTO child (household_id, fname, lname, dob, is_walking, consent_given, entered_by)
    VALUES (@chen, 'Mia', 'Chen', CURDATE() - INTERVAL 14 MONTH, 'N', 'Y', @gchen);
-- Ethan, age 13: out of scope, check-in should be refused
INSERT INTO child (household_id, fname, lname, dob, consent_given, entered_by)
    VALUES (@chen, 'Ethan', 'Chen', CURDATE() - INTERVAL 160 MONTH, 'Y', @gchen);

-- A DUPLICATE of the Chen family, registered at the counter with a mistyped phone number.
-- Used to demo Merge families and permanent delete of records with no history.
INSERT INTO household (household_name, status) VALUES ('Chen', 'Pending');
SET @chen_dup = LAST_INSERT_ID();
INSERT INTO person (household_id, fname, lname, phone) VALUES (@chen_dup, 'Grace', 'Chen', '416-555-0132');
INSERT INTO person_role (person_id, role, org_id) VALUES (LAST_INSERT_ID(), 'Guardian', @kids);
INSERT INTO child (household_id, fname, lname, dob, is_walking, consent_given, entered_by)
    VALUES (@chen_dup, 'Leo', 'Chen', CURDATE() - INTERVAL 28 MONTH, 'Y', 'Y', @dreyes);

-- Volunteer with pending clearance
INSERT INTO person (fname, lname, email, phone) VALUES ('Kevin', 'Smith', 'ksmith@mail.test', '416-555-0133');
SET @ksmith = LAST_INSERT_ID();
INSERT INTO person_role (person_id, role, org_id) VALUES (@ksmith, 'Volunteer', @kids);
INSERT INTO user_account (person_id, username, password_hash) VALUES (@ksmith, 'ksmith', @volunteer_hash);
INSERT INTO volunteer (person_id, clearance_status) VALUES (@ksmith, 'Pending');

-- Police Records Check Unit staff (second enterprise)
INSERT INTO person (fname, lname, email, phone) VALUES ('Priya', 'Nair', 'pnair@metropolice.test', '416-555-0200');
SET @pclerk = LAST_INSERT_ID();
INSERT INTO person_role (person_id, role, org_id) VALUES (@pclerk, 'Police Clerk', @records);
INSERT INTO user_account (person_id, username, password_hash) VALUES (@pclerk, 'pclerk', @police_hash);
INSERT INTO person (fname, lname, email, phone) VALUES ('Tom', 'Walsh', 'twalsh@metropolice.test', '416-555-0201');
SET @psuper = LAST_INSERT_ID();
INSERT INTO person_role (person_id, role, org_id) VALUES (@psuper, 'Police Supervisor', @records);
INSERT INTO user_account (person_id, username, password_hash) VALUES (@psuper, 'psuper', @police_hash);

-- Two open services today, one scheduled
INSERT INTO service (name, start_datetime, status) VALUES ('Sunday 9 AM', CURDATE() + INTERVAL 9 HOUR, 'Open');
INSERT INTO service (name, start_datetime, status) VALUES ('Sunday 11 AM', CURDATE() + INTERVAL 11 HOUR, 'Open');
INSERT INTO service (name, start_datetime, status) VALUES ('Wednesday 7 PM', CURDATE() + INTERVAL 3 DAY + INTERVAL 19 HOUR, 'Scheduled');

-- Onboarding history for Maria Lopez (approved): the full work request lifecycle, completed
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, message, resolution,
                          created_at, resolved_at)
    VALUES ('Volunteer Application', 'Accepted', @mlopez, @pastoral, @mlopez,
            'I would love to help in the preschool room.', 'Welcome to the team.',
            CURDATE() - INTERVAL 75 DAY, CURDATE() - INTERVAL 74 DAY);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, assigned_to, subject_id,
                          resolution, check_result, fee_paid, org_code, created_at, resolved_at)
    VALUES ('Police Check', 'Released', @mlopez, @records, @pclerk, @mlopez,
            'No records found.', 'Clear', 'Y', 'EXC-4821', CURDATE() - INTERVAL 73 DAY, CURDATE() - INTERVAL 40 DAY);
SET @mlopez_check = LAST_INSERT_ID();
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, related_request_id,
                          resolution, check_result, created_at, resolved_at)
    VALUES ('Disclosure', 'Disclosed', @mlopez, @records, @mlopez, @mlopez_check,
            'No records found.', 'Clear', CURDATE() - INTERVAL 39 DAY, CURDATE() - INTERVAL 38 DAY);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, assigned_to, subject_id,
                          scheduled_at, interview_outcome, resolution, created_at, resolved_at)
    VALUES ('Interview', 'Completed', @dreyes, @kids, @mlopez, @mlopez,
            CURDATE() - INTERVAL 35 DAY + INTERVAL 19 HOUR, 'Passed',
            'Served in kids ministry at her previous church for 3 years.',
            CURDATE() - INTERVAL 37 DAY, CURDATE() - INTERVAL 35 DAY);

-- Kevin Smith (pending): application accepted, police check just submitted. The demo continues from here.
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, message, resolution,
                          created_at, resolved_at)
    VALUES ('Volunteer Application', 'Accepted', @ksmith, @pastoral, @ksmith,
            'I teach grade 4 and want to serve on Sundays.', 'Thanks Kevin, please submit your police check.',
            CURDATE() - INTERVAL 3 DAY, CURDATE() - INTERVAL 2 DAY);
INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, subject_id, message,
                          fee_paid, org_code, created_at)
    VALUES ('Police Check', 'Submitted', @ksmith, @records, @ksmith,
            'Vulnerable sector check for volunteering with children.', 'Y', 'EXC-4821', CURDATE() - INTERVAL 1 DAY);

-- Last week's service, Closed, with history for the Lopez family and one incident
INSERT INTO service (name, start_datetime, status) VALUES ('Sunday 11 AM', CURDATE() - INTERVAL 7 DAY + INTERVAL 11 HOUR, 'Closed');
SET @last_week = LAST_INSERT_ID();
INSERT INTO household_code (household_id, service_id, code, status) VALUES (@lopez, @last_week, 'H7PQ', 'Expired');
SET @old_code = LAST_INSERT_ID();
INSERT INTO attendance (child_id, room_id, code_id, checkin_time, checkin_volunteer_id,
                        checkout_time, checkout_volunteer_id, status)
    VALUES (@sofia, (SELECT room_id FROM room WHERE min_age = 3), @old_code,
            CURDATE() - INTERVAL 7 DAY + INTERVAL 654 MINUTE, @dreyes,
            CURDATE() - INTERVAL 7 DAY + INTERVAL 738 MINUTE, @dreyes, 'Checked Out'),
           (@mateo, (SELECT room_id FROM room WHERE min_age = 6), @old_code,
            CURDATE() - INTERVAL 7 DAY + INTERVAL 654 MINUTE, @dreyes,
            CURDATE() - INTERVAL 7 DAY + INTERVAL 738 MINUTE, @dreyes, 'Checked Out');
INSERT INTO incident (service_id, room_id, child_id, reported_by, type, description, reported_at)
    VALUES (@last_week, (SELECT room_id FROM room WHERE min_age = 6), @mateo, @dreyes, 'Behavior',
            'Overwhelmed during worship music; moved to the quiet corner, calm within 10 minutes.',
            CURDATE() - INTERVAL 7 DAY + INTERVAL 690 MINUTE);
