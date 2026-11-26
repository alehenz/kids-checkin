-- Run ONCE as SYSTEM, connected to service FREEPDB1 (not the CDB root, not SID xe).
-- Change the password. Passwords with symbols must stay inside double quotes.
CREATE USER kidscheckin IDENTIFIED BY "KidsCheck1n_2026" QUOTA UNLIMITED ON USERS;
GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE, CREATE VIEW TO kidscheckin;
