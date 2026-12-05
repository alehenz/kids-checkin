# Kids Check-In

A JavaFX platform that helps a church kids ministry keep children safe from drop-off to pickup, and connects the church with the police service that screens its volunteers. Parents register their families, volunteers check children in and out with matching security codes, the pastor manages services and volunteers, and police records staff process the vulnerable sector checks every children's volunteer needs.

Built for INFO 5100 (Application Engineering and Development) at Northeastern University Toronto.

## The problem

Church kids programs care for children whose parents are in another room, often across several services each Sunday. Without a system, check-in runs on paper lists and memory, and three things go wrong:

- **Children can be released to the wrong adult.** There is no reliable way to confirm that the person at the door is authorized to pick up a child, or to stop someone a family has asked the church to keep away.
- **Volunteers see too little or too much.** The adult in the room needs to know about a severe allergy or a sensory need, but a child's medical details should not be printed on a sticker for every passerby to read.
- **There is no record.** When something happens, nobody can say with certainty who was in the room, who checked the child in, or who released them.

- **Volunteer screening runs on paper and email.** Volunteers request a police check, wait about a month, then forward the result file to the pastor. The file passes through the applicant's hands, and nothing tracks where each person is in the process.

Kids Check-In addresses these with matched pickup codes, role-based access to care information, a complete audit trail of every check-in, checkout, override, and incident, and a work-request workflow between the church and the police service in which the police release results directly to the church with the volunteer's consent.

## Enterprises

| Enterprise | Organizations | Why it is essential |
|---|---|---|
| **Example Church** | Kids Ministry, Pastoral Office | Runs the program: families, children, services, volunteers, and day-to-day safety |
| **Metro Police Service** | Records Check Unit | The only party that can verify a volunteer has no record making them unsafe around children. The church cannot screen its own volunteers |

Neither can deliver safe children's ministry alone: the church has the children and the volunteers, the police have the records. The police side simulates the police service's own portal; in production it would be replaced by an integration with that portal.

## Roles

| Role | Enterprise | Type | What they do |
|---|---|---|---|
| **Parent / Guardian** | Church | Normal | Registers the family and children, keeps care information current, manages who may (or may not) pick up their children, views attendance history, applies to volunteer, asks the pastor to remove a child or guardian |
| **Volunteer** | Church | Normal | Completes onboarding, starts a shift, checks children in and out, registers first-time families, views the room roster, reports incidents |
| **Admin (Pastor)** | Church | Admin | Reviews applications, interviews and approves volunteers, schedules services, approves no-code pickups, manages family records (deactivate, delete, merge), runs reports, sets the church's police code |
| **Records Clerk** | Police | Normal | Completes vulnerable sector checks assigned to them |
| **Records Supervisor** | Police | Admin | Assigns checks to clerks, reviews and releases results, processes disclosures |

One person can hold several roles. A parent who also volunteers sees both sets of pages in the sidebar.

## Work requests

Volunteer onboarding runs entirely on work requests, following the real Ontario process for vulnerable sector checks.

| Work request | From | To | Lifecycle |
|---|---|---|---|
| Volunteer application | Applicant (church) | Pastoral Office (church) | Submitted, then Accepted or Declined |
| Police check | Volunteer (church) | Records Check Unit (**police**) | Submitted, Assigned (supervisor), Completed (clerk), Released to the applicant (supervisor) |
| Disclosure consent | Volunteer (church) | Records Check Unit (**police**) | Submitted, then Disclosed: the police release the result to the church |
| Interview | Pastor (church) | Volunteer (church) | Scheduled, Confirmed (volunteer), Completed with an outcome |
| Removal request | Guardian (church) | Pastoral Office (church) | Submitted, then Accepted (the record is deactivated) or Declined |

**The approval gate.** The pastor can approve a volunteer only when the police have disclosed a Clear result and the interview is recorded as Passed.

**Consent and privacy.** Under Ontario's Police Record Checks Reform Act, the person checked sees the result first and decides whether it is shared. The system keeps that rule, but the church receives the result from the police record itself, never from a file the volunteer uploads, so it cannot be altered. Until disclosure, the church can see that a check is in progress but not its result.

**Removing records.** Parents cannot delete anything. They send a removal request, and only the pastor acts on it. Accepted removals are soft deletes: the child or guardian is deactivated and hidden from search, check-in, login, and pickup, but their attendance history stays intact.

**Police hierarchy.** A supervisor assigns each check to a clerk, and a result is released by someone other than the person who completed it.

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
- Wrong room detection: the system tells the volunteer where the other children are
- No-code pickup: photo ID name checked against guardians, the authorized pickup list, and a do-not-release list, then approved by an admin who is not the volunteer doing the checkout
- Refused pickups are recorded as incidents automatically

**Safety and administration**
- Volunteer onboarding across both enterprises, tracked step by step for the applicant and the pastor
- Room roster with a two-adult rule warning
- Undo a mistaken check-in (the record is kept as Cancelled, with who and when)
- Volunteer clearance: Pending, Approved (only through the gate), Rejected, Inactive
- A service cannot be closed while any child is still checked in
- Reports: attendance by room, incidents, no-code overrides, first-time children, volunteers on duty

**Family records (pastor)**
- Deactivate and reactivate children and guardians, always with a recorded reason, who, and when
- Permanent delete only for records with no history (for example a duplicate entered by mistake)
- A family must keep at least one active guardian while it has active children
- Merge duplicate families: children, guardians, pickup list and codes move to the kept family, and the duplicate is marked Merged rather than deleted

## Architecture

The application is layered so that each layer has one responsibility and depends only on the layer below it through interfaces.

| Layer | Package | Responsibility |
|---|---|---|
| View | `fx` | JavaFX screens and the `app.css` theme: no SQL, no business rules |
| Controller | `controller` | Translates user actions into service calls |
| Service | `service` | Business rules and transactions |
| Data access | `dao`, `dao.mysql` | DAO interfaces and their MySQL JDBC implementations; all SQL lives here |
| Model | `model` | Domain classes and enums |

**Design patterns**
- **MVC** separates the JavaFX views from the logic behind them. The project proved this too: the interface was rebuilt from Swing to JavaFX without changing a single controller, service, or DAO.
- **DAO** keeps all SQL behind interfaces, so the database can be swapped without touching business logic. The project proved this by migrating from Oracle to MySQL: only the `dao.mysql` package, the connection URL, and one block of `AppContext` changed.
- **Strategy** (`TagPrinter`) lets the console printer be replaced by a real label printer.
- **Singleton** (`DatabaseConnection`) manages the single JDBC connection for this desktop app.
- **Dependency injection** by hand: `AppContext` is the only class that chooses implementations.
- **Inheritance and polymorphism** in the work request hierarchy: an abstract `WorkRequest` with four subclasses, each defining its own allowed status transitions.
- **Factory** (`WorkRequestFactory`) builds the right subclass from the `request_type` stored in the database (single-table inheritance).

**Data integrity in the database.** Key safety rules are enforced by MySQL CHECK and foreign key constraints, not only by Java code. For example: one code per family per service, a classroom volunteer must have a room, an override must name an approver who is not the checkout volunteer, and a cancelled check-in must record who cancelled it.

## CRUD coverage

| Entity | Create | Read | Update | Delete |
|---|---|---|---|---|
| Family (household) | Parent registration, counter registration | Search, My family | Family details, merge | Marked Merged (soft) |
| Child | Register child, counter registration | Check-in search, rosters, reports | Update child, deactivate/reactivate | Permanent delete (no history) |
| Guardian | Registration, add guardian | My family, Family records | Deactivate/reactivate, claim login | Permanent delete (no history) |
| Authorized pickup | Pickup list | Pickup list, override check | | Remove from list |
| Service | Schedule | Services, reports | Open, close | |
| Attendance | Check in | Roster, history, reports | Check out, override, undo (Cancelled) | |
| Work request | Apply, police check, consent, interview, removal | Queues, onboarding status | Every lifecycle step | Cancelled status |
| Incident | Report incident, refused pickups | Reports | | |

## Tech stack

- Java 17+, JavaFX 21 (OpenJFX)
- MySQL 8.4, running in Docker
- JDBC (MySQL Connector/J)
- MySQL Workbench for viewing data
- NetBeans (Ant project)

## Setup

### 1. Start MySQL in Docker

```bash
docker run --name kidscheckin-mysql \
  -e MYSQL_ROOT_PASSWORD=choose_a_root_password \
  -e MYSQL_DATABASE=kidscheckin \
  -e MYSQL_USER=kidscheckin \
  -e MYSQL_PASSWORD=choose_an_app_password \
  -e TZ=America/Toronto \
  -p 3306:3306 \
  -v kidscheckin_mysql_data:/var/lib/mysql \
  -d mysql:8.4
```

This creates the `kidscheckin` database and a `kidscheckin` user with full rights on it. `TZ` keeps database timestamps in local time, matching the app. The volume keeps data across container restarts. Afterwards, start it with `docker start kidscheckin-mysql`.

### 2. Create the schema

Connect with MySQL Workbench to `localhost:3306` as `kidscheckin`, select the `kidscheckin` schema, and run, in order:

1. `kids_checkin_schema_mysql.sql`
2. `kids_checkin_seed_mysql.sql`

Each script can be rerun at any time to reset the database to its starting state.

### 3. Configure the connection

Copy `db.properties.example` to `db.properties` in the project root and enter the app password. `db.properties` is excluded from Git so credentials are never committed.

### 4. Get JavaFX

Download the **JavaFX 21 SDK** for your operating system from openjfx.io (gluonhq.com/products/javafx), unzip it, and place the whole `javafx-sdk-21...` folder inside this project's `lib/` folder. Keep the folder intact: the jars in its `lib` subfolder load native libraries from the SDK's own folders. The SDK is excluded from Git because of its size.

### 5. Open and run in NetBeans

1. File > Open Project > select this folder.
2. Under Libraries, add the MySQL Connector/J jar and every jar in `lib/javafx-sdk-21.../lib`.
3. Project Properties > Run > Main Class: `kidscheckin.KidsCheckInApp`.
4. Clean and Build, then Run. Printed tags appear in the Output window.

`KidsCheckInApp` deliberately does not extend `javafx.application.Application`, which lets JavaFX run from the classpath without module settings. If your setup still reports missing JavaFX components, add these VM Options under Project Properties > Run (adjust the path):
`--module-path "lib/javafx-sdk-21.0.x/lib" --add-modules javafx.controls`

## Demo accounts

| Username | Password | Roles |
|---|---|---|
| `dreyes` | `Admin123!` | Admin, approved Volunteer |
| `mlopez` | `Volunteer123!` | Guardian, approved Volunteer |
| `ksmith` | `Volunteer123!` | Volunteer, clearance Pending, police check just submitted |
| `pclerk` | `Police123!` | Records Clerk, Metro Police Service |
| `psuper` | `Police123!` | Records Supervisor, Metro Police Service |

The seed data also includes two families, open services for today, a scheduled future service, last week's attendance history, Maria Lopez's completed onboarding, and Kevin Smith's onboarding in progress, ready to continue in a demo.

## Testing

Step-by-step test scenarios covering every feature are in [docs/TESTING.md](docs/TESTING.md).

## Project structure

```
KidsCheckIn/
├── src/kidscheckin/
│   ├── model/          Domain classes and enums
│   │   └── workrequest/  WorkRequest hierarchy, factory, onboarding status
│   ├── dao/            DAO interfaces
│   │   └── mysql/      MySQL JDBC implementations
│   ├── db/             DatabaseConnection
│   ├── service/        Business rules and transactions
│   ├── controller/     UI event handling
│   ├── fx/             JavaFX screens, dialogs, and app.css theme
│   ├── printing/       Tag printing (Strategy)
│   ├── util/           Password hashing, code generation
│   ├── AppContext.java Composition root
│   └── KidsCheckInApp.java
├── docs/               Diagrams, screenshots, test scenarios
├── lib/                MySQL Connector/J driver (and the JavaFX SDK, not committed)
└── *.sql               Database setup scripts
```

## Known limitations

- Passwords use unsalted SHA-256 for this course demo. A production system would use bcrypt or Argon2.
- Database calls run on the JavaFX application thread, which is acceptable at this scale; a larger system would use background `Task`s.
- One shared JDBC connection. A multi-user server would use a connection pool.
