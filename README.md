# Kids Check-In

A JavaFX platform that helps a church kids ministry keep children safe from drop-off to pickup, and connects the church with the police service that screens its volunteers. Parents register their families, volunteers check children in and out with matching security codes, the pastor manages services, volunteers and family records, and police records staff process the vulnerable sector checks every children's volunteer needs.

Built for INFO 5100 (Application Engineering and Development) at Northeastern University Toronto.

![Check-in screen](docs/screenshots/app/10-check-in.png)

## Documentation

| Document | Contents |
|---|---|
| [docs/DIAGRAMS.md](docs/DIAGRAMS.md) | UML use case diagrams and class diagrams (domain and architecture) |
| [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md) | Every screen of the running app, and CRUD activity in MySQL Workbench |
| [docs/TESTING.md](docs/TESTING.md) | 52 step-by-step test scenarios covering every feature |

## The problem

Church kids programs care for children whose parents are in another room, often across several services each Sunday. Without a system, check-in runs on paper lists and memory, and four things go wrong:

- **Children can be released to the wrong adult.** There is no reliable way to confirm that the person at the door is authorized to pick up a child, or to stop someone a family has asked the church to keep away.
- **Volunteers see too little or too much.** The adult in the room needs to know about a severe allergy or a sensory need, but a child's medical details should not be printed on a sticker for every passerby to read.
- **There is no record.** When something happens, nobody can say with certainty who was in the room, who checked the child in, or who released them.
- **Volunteer screening runs on paper and email.** Volunteers request a police check, wait about a month, then forward the result file to the pastor. The file passes through the applicant's hands, and nothing tracks where each person is in the process.

Kids Check-In addresses these with matched pickup codes, role-based access to care information, a complete audit trail of every check-in, checkout, override and incident, and a work-request workflow between the church and the police service in which the police release results directly to the church with the volunteer's consent.

## Enterprises

| Enterprise | Organizations | Why it is essential |
|---|---|---|
| **Example Church** | Kids Ministry, Pastoral Office | Runs the program: families, children, services, volunteers, and day-to-day safety |
| **Metro Police Service** | Records Check Unit | The only party that can verify a volunteer has no record making them unsafe around children. The church cannot screen its own volunteers |

Neither can deliver safe children's ministry alone: the church has the children and the volunteers, the police have the records. The police workspace simulates the police service's own portal; in production it would be replaced by an integration with that portal. Both organizations are fictional.

## Roles

| Role | Enterprise | Type | What they do |
|---|---|---|---|
| **Parent / Guardian** | Church | Normal | Registers the family and children, keeps care information current, manages who may (or may not) pick up their children, views attendance history, applies to volunteer, asks the pastor to remove a child or guardian |
| **Volunteer** | Church | Normal | Completes onboarding, starts a shift, checks children in and out, registers first-time families, views the room roster, reports incidents |
| **Pastor (Admin)** | Church | Admin | Reviews applications, interviews and approves volunteers, approves no-code pickups, manages family records, schedules services, runs reports, sets the church's police code |
| **Records Clerk** | Police | Normal | Completes vulnerable sector checks assigned to them, processes disclosures |
| **Records Supervisor** | Police | Admin | Assigns checks to clerks, reviews and releases results, processes disclosures |

One person can hold several roles. A parent who also volunteers sees both sets of pages in the sidebar.

## Work requests

Volunteer onboarding and record removal run on work requests that move between organizations, each with its own lifecycle.

| Work request | From | To | Lifecycle |
|---|---|---|---|
| Volunteer application | Applicant (church) | Pastoral Office (church) | Submitted, then Accepted or Declined |
| Police check | Volunteer (church) | Records Check Unit (**police**) | Submitted, Assigned (supervisor), Completed (clerk), Released to the applicant (supervisor) |
| Disclosure consent | Volunteer (church) | Records Check Unit (**police**) | Submitted, then Disclosed: the police release the result to the church |
| Interview | Pastor (church) | Volunteer (church) | Scheduled, Confirmed (volunteer), Completed with an outcome |
| Removal request | Guardian (church) | Pastoral Office (church) | Submitted, then Accepted (the record is deactivated) or Declined |

**The approval gate.** The pastor can approve a volunteer only when the police have disclosed a Clear result and the interview is recorded as Passed.

**Consent and privacy.** Under Ontario's Police Record Checks Reform Act, the person checked sees the result first and decides whether it is shared. The system keeps that rule, but the church receives the result from the police record itself, never from a file the volunteer uploads, so it cannot be altered. Until disclosure, the church can see that a check is in progress but not its result.

**Police hierarchy.** A supervisor assigns each check to a clerk, and a result is released by someone other than the person who completed it.

**Removing records.** Parents cannot delete anything; they send a removal request, and only the pastor acts on it. Accepted removals are soft deletes: the child or guardian is hidden from search, check-in, login and pickup, but their attendance history stays intact.

## Key features

**Check-in**
- Search for a family by any member's name (parent, child, or family name)
- Automatic room assignment by age on the service date, with room capacity limits
- One pickup code per family per service, shared by siblings in different rooms
- Printed tags (simulated in the console): allergies printed in full, other care needs shown only as a "see care notes" flag
- First-time families registered at the counter, then checked in without leaving the screen
- Reprint tags if the printer fails, marked as reprints

**Checkout**
- Scan or type the parent's code; only children in that room under that code are released
- Wrong-room detection: the system tells the volunteer where the other children are
- No-code pickup: photo ID name checked against guardians, the authorized pickup list and a do-not-release list, then approved by an admin who is not the volunteer doing the checkout
- Refused pickups are recorded as incidents automatically

**Safety and administration**
- Volunteer onboarding across both enterprises, tracked step by step for the applicant and the pastor
- Room roster with a two-adult rule warning
- Undo a mistaken check-in (the record is kept as Cancelled, with who and when)
- A service cannot be closed while any child is still checked in
- Reports: attendance by room, incidents, no-code overrides, first-time children, volunteers on duty

**Family records (pastor)**
- Deactivate and reactivate children and guardians, always with a recorded reason, who and when
- Permanent delete only for records with no history, such as a duplicate entered by mistake
- A family must keep at least one active guardian while it has active children
- Merge duplicate families: children, guardians, pickup list and codes move to the kept family, and the duplicate is marked Merged rather than deleted

## CRUD coverage

| Entity | Create | Read | Update | Delete |
|---|---|---|---|---|
| Family (household) | Parent registration, counter registration | Search, Family & children | Family details, merge | Marked Merged (soft) |
| Child | Register child, counter registration | Check-in search, rosters, reports | Update child, deactivate/reactivate | Permanent delete (no history) |
| Guardian | Registration, add guardian | Family & children, Family records | Deactivate/reactivate, claim login | Permanent delete (no history) |
| Authorized pickup | Pickup list | Pickup list, override check | | Remove from list |
| Service | Schedule | Services, reports | Open, close | |
| Attendance | Check in | Roster, history, reports | Check out, override, undo (Cancelled) | |
| Work request | Apply, police check, consent, interview, removal | Queues, onboarding status | Every lifecycle step | Cancelled status |
| Incident | Report incident, refused pickups | Reports | | |

Before-and-after evidence for each operation, captured in MySQL Workbench, is in [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md).

## Architecture

The application is layered so that each layer has one responsibility and depends only on the layer below it, through interfaces.

| Layer | Package | Responsibility |
|---|---|---|
| View | `fx` | JavaFX pages and the `app.css` theme: no SQL, no business rules |
| Controller | `controller` | Translates user actions into service calls |
| Service | `service` | Business rules and transactions |
| Data access | `dao`, `dao.mysql` | DAO interfaces and their MySQL JDBC implementations; all SQL lives here |
| Model | `model`, `model.workrequest` | Domain classes, enums, and the work request hierarchy |

**Design patterns**
- **MVC** separates the JavaFX views from the logic behind them. The interface was rebuilt from Swing to JavaFX without changing a single controller, service or DAO.
- **DAO** keeps all SQL behind interfaces. The project migrated from Oracle to MySQL by replacing only the `dao.mysql` package, the connection URL, and one block of `AppContext`.
- **Inheritance and polymorphism**: an abstract `WorkRequest` with five subclasses, each defining its own allowed status transitions.
- **Factory**: `WorkRequestFactory` builds the right subclass from the `request_type` stored in the database (single-table inheritance).
- **Strategy**: `TagPrinter` lets the console printer be replaced by a real label printer.
- **Singleton**: `DatabaseConnection` manages the single JDBC connection and its transactions.
- **Composition root**: `AppContext` is the only class that chooses implementations (dependency injection by hand).

**Data integrity in the database.** Key safety rules are enforced by MySQL CHECK and foreign key constraints, not only by Java code. For example: one code per family per service, a classroom volunteer must have a room, an override must name an approver who is not the checkout volunteer, a cancelled check-in must record who cancelled it, and a deactivated record must record who deactivated it.

## Tech stack

Developed and tested with:

- Java 27 (JDK 27) and JavaFX 27 (OpenJFX)
- MySQL 8.4, running in Docker (`mysql:8.4` image)
- MySQL Connector/J 26.10.0 (JDBC driver)
- MySQL Workbench for viewing data
- NetBeans (Ant project)

## Setup

### 1. Start MySQL in Docker

Use passwords with letters and digits only; symbols such as `!` can be altered by the shell.

```bash
docker run --name kidscheckin-mysql -e MYSQL_ROOT_PASSWORD=YourRootPassword -e MYSQL_DATABASE=kidscheckin -e MYSQL_USER=kidscheckin -e MYSQL_PASSWORD=YourAppPassword -e TZ=America/Toronto -p 3306:3306 -v kidscheckin_mysql_data:/var/lib/mysql -d mysql:8.4
```

This creates the `kidscheckin` database and a `kidscheckin` user with full rights on it. `TZ` keeps database timestamps in local time, matching the app, and the volume keeps data across restarts. Wait until `docker logs kidscheckin-mysql` shows "ready for connections" on port 3306. Afterwards, start it with `docker start kidscheckin-mysql`.

The passwords in `docker run` apply only the first time the volume is created. To change one later, use `ALTER USER` as root.

### 2. Create the schema

In MySQL Workbench, connect to `localhost:3306` as `kidscheckin` with default schema `kidscheckin`, and run, in order:

1. `kids_checkin_schema_mysql.sql`
2. `kids_checkin_seed_mysql.sql`

Rerunning both scripts at any time resets the database to its starting state.

### 3. Configure the connection

Copy `db.properties.example` to `db.properties` in the project root and enter the app password. `db.properties` is excluded from Git, so credentials are never committed.

### 4. Get JavaFX

Download the **JavaFX 27 SDK** for your operating system from gluonhq.com/products/javafx, unzip it, and place the whole `javafx-sdk-27...` folder inside this project's `lib/` folder. Keep the folder intact: the jars in its `lib` subfolder load native libraries from the SDK's own folders. The SDK is excluded from Git because of its size.

### 5. Open and run in NetBeans

1. File > Open Project > select this folder.
2. Under Libraries, add `mysql-connector-j-26.10.0.jar` and every jar in `lib/javafx-sdk-27.../lib`.
3. Project Properties > Run > Main Class: `kidscheckin.KidsCheckInApp`.
4. Clean and Build, then Run. Printed tags appear in the Output window.

`KidsCheckInApp` deliberately does not extend `javafx.application.Application`, which lets JavaFX run from the classpath without module settings. If NetBeans still reports that JavaFX runtime components are missing, add these VM Options under Project Properties > Run, with your exact folder name:

```
--module-path "lib/javafx-sdk-27.0.x/lib" --add-modules javafx.controls
```

## Demo accounts

| Username | Password | Roles |
|---|---|---|
| `dreyes` | `Admin123!` | Pastor: Admin and approved Volunteer |
| `mlopez` | `Volunteer123!` | Parent and approved Volunteer |
| `ksmith` | `Volunteer123!` | Volunteer, clearance Pending, police check just submitted |
| `pclerk` | `Police123!` | Records Clerk, Metro Police Service |
| `psuper` | `Police123!` | Records Supervisor, Metro Police Service |

The seed data also includes two families (one with a duplicate registration for the merge demo), open services for today, a scheduled future service, last week's attendance history, Maria Lopez's completed onboarding, and Kevin Smith's onboarding in progress. Grace Chen has no login yet: create one with **Claim counter registration** using last name `Chen` and phone `416-555-0122`.

## Project structure

```
KidsCheckIn/
├── src/kidscheckin/
│   ├── fx/               JavaFX pages, dialogs, and the app.css theme
│   ├── controller/       Translates user actions into service calls
│   ├── service/          Business rules and transactions
│   ├── dao/              DAO interfaces
│   │   └── mysql/        MySQL JDBC implementations
│   ├── model/            Domain classes and enums
│   │   └── workrequest/  WorkRequest hierarchy, factory, onboarding status
│   ├── printing/         Tag printing (Strategy)
│   ├── db/               DatabaseConnection (Singleton)
│   ├── util/             Password hashing, code generation
│   ├── AppContext.java   Composition root
│   └── KidsCheckInApp.java
├── docs/
│   ├── DIAGRAMS.md       UML diagrams
│   ├── SCREENSHOTS.md    App and CRUD screenshots
│   ├── TESTING.md        Test scenarios
│   ├── diagrams/         Diagram images and PlantUML sources
│   └── screenshots/      Screenshot images
├── lib/                  MySQL Connector/J (and the JavaFX SDK, not committed)
├── kids_checkin_schema_mysql.sql
├── kids_checkin_seed_mysql.sql
└── db.properties.example
```

## Known limitations

- Passwords use unsalted SHA-256 for this course demo. A production system would use bcrypt or Argon2.
- Database calls run on the JavaFX application thread, which is acceptable at this scale; a larger system would use background tasks.
- One shared JDBC connection. A multi-user server would use a connection pool.
- The police workspace simulates the police service's portal inside this application; a real deployment would integrate with the police service's own system.
