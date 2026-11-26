# Kids Check-In (INFO 5100)

Java Swing + Oracle (Docker) church kids check-in system. Tabs appear by role,
so one person who is a parent, volunteer and admin sees all three sets.

| Role | Features |
|---|---|
| Parent | Create account, claim a counter registration, family details, add a guardian, register and update children, pickup list (including do-not-release), check-in history |
| Volunteer | Start shift, check in (with counter registration for new families), check out by code or photo ID override, room roster with two-adult warning, undo check-in, report incident |
| Admin | Register volunteers (new or existing adult), review pending (approve/reject), deactivate, schedule/open/close services, reports |

## Setup in NetBeans (Ant)

1. File > New Project > Java with Ant > Java Application. Name it `KidsCheckIn`,
   uncheck "Create Main Class".
2. Copy the `src/kidscheckin` folder into the project's `src` folder.
3. Right-click Libraries > Add JAR/Folder > add the Oracle JDBC driver (`ojdbc11.jar`).
4. Put `db.properties` in the project root (next to `build.xml`) and fill in your
   schema user and password.
5. Project Properties > Run > Main Class: `kidscheckin.KidsCheckInApp`.

## Database

Run `00_create_user.sql` once as SYSTEM (connected to FREEPDB1). Then, connected as the new user, run:
1. `kids_checkin_schema_v3.sql`
2. `kids_checkin_seed_data.sql`

## Architecture (MVC + DAO)

| Package | Responsibility |
|---|---|
| `ui` | Swing views only. No SQL, no business rules. |
| `controller` | Translates UI events into service calls. |
| `service` | Business rules and transactions. |
| `dao` / `dao.oracle` | Interfaces / Oracle JDBC implementations. All SQL lives here. |
| `model` | Domain classes and enums. |
| `printing` | `TagPrinter` strategy; `ConsoleTagPrinter` simulates the printer. |
| `db` | `DatabaseConnection` singleton. |
| `AppContext` | Composition root: the only class that picks implementations. |

## Test scenarios (with seed data)

Core check-in and check-out

| # | Steps | Expected |
|---|---|---|
| 1 | Log in as `ksmith`, start a shift | Refused: clearance pending |
| 2 | Log in as `mlopez`, start Counter shift, Sunday 11 AM | Parent and volunteer tabs both visible |
| 3 | Check in Sofia and Mateo (search "sof") | Two child tags + one parent tag in console, one code |
| 4 | Check in Mia Chen / Ethan Chen | Refused: not walking / outside ages 1 to 12 |
| 5 | Check out, room Preschool, Lopez code | Only Sofia listed; wrong room tells you where the others are |
| 6 | Check out both children | Code expires after the last child |

New features

| # | Steps | Expected |
|---|---|---|
| 7 | Check in tab, search "zzz", answer Yes | Counter registration opens; after saving, the family is selected, ready to check in |
| 8 | Same, but leave consent unchecked | Refused: consent required |
| 9 | Login screen: Claim counter registration, Chen / 416-555-0122 | Grace Chen gets a login; household becomes Active |
| 10 | Login screen: New parent account, then My family, add a child | Child saved, appears in check-in search |
| 11 | Room roster, select a child, Undo | Row kept as Cancelled with your name and time |
| 12 | Check out, "No valid code", family Lopez, ID name `Jorge Lopez` | DO NOT RELEASE, incident recorded |
| 13 | Same, ID name `Rosa Martinez`, approver `mlopez` while logged in as mlopez | Refused: approver must be an admin (and not yourself) |
| 14 | Same, approver `dreyes` / `Admin123!` | Released, recorded as override |
| 15 | Log in as `dreyes`, Services: close Sunday 11 AM while children are in | Refused: children still checked in |
| 16 | Reports: last week's service, Incidents | Mateo's incident from the seed data |
| 17 | Log in as `mlopez`, Check-in history | Last week's attendance for Sofia and Mateo |
| 18 | Volunteers: approve Kevin Smith | ksmith can now start a shift |
| 19 | Check in a family, then select it and click Reprint tags | Same code, tags marked REPRINT, only children still checked in |
| 20 | Reprint for a family with no check-in today | Refused: nothing to reprint |

## Known simplifications

- Passwords use unsalted SHA-256 for the demo. Production would use bcrypt or Argon2.
- Database calls run on the Swing event thread. Fine at this scale; a larger app would use `SwingWorker`.
- One shared JDBC connection (Singleton). A multi-user server would use a connection pool.
