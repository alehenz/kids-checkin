# Diagrams

UML diagrams for Kids Check-In, as built. The use case diagrams are images in [`diagrams/`](diagrams/); the class diagrams below are Mermaid, which GitHub renders directly.

## Use case diagrams

Five actors across two enterprises, in standard UML notation: stick-figure actors outside the system boundary, use cases as ellipses, plain associations, and dashed «include» / «extend» dependencies. The system is shown in four views by area so each stays readable; together they cover every use case in the application.

### My family

What parents do for their own family. Parents can only ask the pastor to remove a child or guardian; they never delete records.

![My family use case diagram](diagrams/uc1_my_family.png)

### Sunday operations

Check-in and check-out on the day of a service. Check-in requires an active volunteer shift, and a no-code release needs a pastor's approval.

![Sunday operations use case diagram](diagrams/uc2_sunday_operations.png)

### Volunteer onboarding across both enterprises

The vulnerable sector check process between Example Church and Metro Police Service. Results go to the applicant first; the church sees them only after the police disclose them with the applicant's consent.

![Volunteer onboarding use case diagram](diagrams/uc3_volunteer_onboarding.png)

### Pastoral office

Record management and administration. Accepting a removal request deactivates the record, so attendance history is kept.

![Pastoral office use case diagram](diagrams/uc4_pastoral_office.png)

## Domain class diagrams

### Families and Sunday operations

Attendance is the central event: it links a child, a room, and the family's pickup code for one service.

```mermaid
classDiagram
  direction LR
  class Household {
    -int householdId
    -String name
    -String address
    -HouseholdStatus status
    +isActive() boolean
  }
  class Person {
    -int personId
    -String firstName
    -String lastName
    -String phone
    -Set~Role~ roles
    -boolean active
    +hasRole(Role) boolean
    +isApprovedVolunteer() boolean
  }
  class VolunteerProfile {
    -ClearanceStatus status
    -LocalDate checkDate
    +isApproved() boolean
  }
  class Child {
    -int childId
    -LocalDate dob
    -boolean walking
    -String allergies
    -String disability
    -String careNotes
    -boolean active
    +getAgeOn(LocalDate) int
    +hasCareAlert() boolean
  }
  class AuthorizedPickup {
    -String fullName
    -String relationship
    -boolean restricted
  }
  class Service {
    -String name
    -LocalDateTime start
    -ServiceStatus status
    +isOpen() boolean
  }
  class Room {
    -String name
    -int capacity
    -int minAge
    -int maxAge
    +accepts(int age) boolean
  }
  class HouseholdCode {
    -String code
    -CodeStatus status
    +isActive() boolean
  }
  class Attendance {
    -LocalDateTime checkinTime
    -LocalDateTime checkoutTime
    -AttendanceStatus status
    -boolean override
    -String releasedTo
    +isCheckedIn() boolean
  }
  class VolunteerAttendance {
    -Duty duty
    -LocalDateTime checkinTime
  }
  class Incident {
    -String type
    -String description
    -LocalDateTime reportedAt
  }
  Household "0..1" o-- "0..*" Person : members
  Household "1" *-- "0..*" Child
  Household "1" *-- "0..*" AuthorizedPickup
  Person "1" *-- "0..1" VolunteerProfile
  HouseholdCode "0..*" --> "1" Household
  HouseholdCode "0..*" --> "1" Service
  Attendance "1..*" --> "1" HouseholdCode : covered by
  Attendance "0..*" --> "1" Child
  Attendance "0..*" --> "1" Room
  Attendance "0..*" --> "1" Person : checked in by
  VolunteerAttendance "0..*" --> "1" Person
  VolunteerAttendance "0..*" --> "1" Service
  VolunteerAttendance "0..*" --> "0..1" Room
  Incident "0..*" --> "1" Service
  Incident "0..*" --> "0..1" Child
```

### Enterprises and work requests

The abstract `WorkRequest` class carries the inheritance and polymorphism: each subclass defines its own lifecycle in `allowedNext()`. All five share one table (single-table inheritance), and `WorkRequestFactory` builds the right subclass from `request_type`.

```mermaid
classDiagram
  direction TB
  class Enterprise {
    -String name
    -EnterpriseType type
    -String policeOrgCode
  }
  class Organization {
    -String name
    -OrganizationType type
  }
  class Role {
    <<enumeration>>
    GUARDIAN
    VOLUNTEER
    ADMIN
    POLICE_CLERK
    POLICE_SUPERVISOR
    +getOrganizationType() OrganizationType
  }
  class Person {
    -Set~Role~ roles
  }
  class WorkRequest {
    <<abstract>>
    -int requestId
    -WorkRequestStatus status
    -String message
    -String resolution
    -LocalDateTime createdAt
    +getType()* WorkRequestType
    #allowedNext()* Set~WorkRequestStatus~
    +getSummary()* String
    +canMoveTo(WorkRequestStatus) boolean
    +moveTo(WorkRequestStatus) void
    +isOpen() boolean
  }
  class VolunteerApplicationRequest
  class PoliceCheckRequest {
    -boolean feePaid
    -String orgCode
    -CheckResult result
  }
  class DisclosureRequest {
    -CheckResult disclosedResult
  }
  class InterviewRequest {
    -LocalDateTime scheduledAt
    -InterviewOutcome outcome
  }
  class RemovalRequest {
    +isForChild() boolean
  }
  class WorkRequestFactory {
    <<factory>>
    +create(WorkRequestType)$ WorkRequest
  }
  class OnboardingStatus {
    +isDisclosedClear() boolean
    +isInterviewPassed() boolean
    +isReadyForApproval() boolean
    +describeForApplicant() String
    +describeForChurch() String
  }
  Enterprise "1" *-- "1..*" Organization
  Person "1" --> "1..*" Role : holds
  Role ..> Organization : belongs to
  WorkRequest <|-- VolunteerApplicationRequest
  WorkRequest <|-- PoliceCheckRequest
  WorkRequest <|-- DisclosureRequest
  WorkRequest <|-- InterviewRequest
  WorkRequest <|-- RemovalRequest
  WorkRequest "0..*" --> "1" Person : sender and subject
  WorkRequest "0..*" --> "1" Organization : receiver queue
  DisclosureRequest "0..1" --> "1" PoliceCheckRequest : releases
  WorkRequestFactory ..> WorkRequest : creates
  OnboardingStatus o-- "0..1" PoliceCheckRequest
  OnboardingStatus o-- "0..1" DisclosureRequest
  OnboardingStatus o-- "0..1" InterviewRequest
  OnboardingStatus o-- "0..1" VolunteerApplicationRequest
```

## Architecture class diagram

MVC with the DAO pattern. One complete path is shown per area; the other 14 pages, 9 controllers, 11 services and 10 DAOs follow the same pattern. Services depend only on DAO interfaces, which is why the Oracle-to-MySQL and Swing-to-JavaFX migrations changed no service code.

```mermaid
classDiagram
  direction TB
  class FxApp {
    +start(Stage) void
  }
  class MainView {
    -buildSidebar() void
    -onShiftStarted() void
  }
  class Page {
    <<interface>>
    +getTitle() String
    +getSubtitle() String
    +refresh() void
  }
  class CheckInPage
  class OnboardingPage
  class RecordsQueuePage
  class CheckInController
  class OnboardingController
  class PoliceController
  class CheckInService {
    +searchFamilies(String) List~Household~
    +checkIn() CheckInResult
    +reprintTags() int
  }
  class OnboardingService {
    +submitPoliceCheck() void
    +consentToDisclose(Person) void
    ~transition(WorkRequest, WorkRequestStatus) void
  }
  class PoliceRecordsService {
    +assign() void
    +complete() void
    +release() void
    +processDisclosure() void
  }
  class HouseholdDAO {
    <<interface>>
  }
  class AttendanceDAO {
    <<interface>>
  }
  class WorkRequestDAO {
    <<interface>>
  }
  class MySqlHouseholdDAO
  class MySqlAttendanceDAO
  class MySqlWorkRequestDAO
  class TagPrinter {
    <<interface>>
    +printChildTag() void
    +printParentTag() void
  }
  class ConsoleTagPrinter
  class DatabaseConnection {
    <<singleton>>
    -DatabaseConnection instance$
    +getInstance()$ DatabaseConnection
    +beginTransaction() void
    +commit() void
    +rollback() void
  }
  class AppContext {
    <<composition root>>
  }
  FxApp --> MainView
  MainView o-- Page
  CheckInPage ..|> Page
  OnboardingPage ..|> Page
  RecordsQueuePage ..|> Page
  CheckInPage --> CheckInController
  CheckInController --> CheckInService
  CheckInService --> HouseholdDAO
  CheckInService --> AttendanceDAO
  CheckInService --> TagPrinter
  OnboardingPage --> OnboardingController
  OnboardingController --> OnboardingService
  OnboardingService --> WorkRequestDAO
  RecordsQueuePage --> PoliceController
  PoliceController --> PoliceRecordsService
  PoliceRecordsService --> OnboardingService : lifecycle transitions
  MySqlHouseholdDAO ..|> HouseholdDAO
  MySqlAttendanceDAO ..|> AttendanceDAO
  MySqlWorkRequestDAO ..|> WorkRequestDAO
  ConsoleTagPrinter ..|> TagPrinter
  MySqlHouseholdDAO ..> DatabaseConnection
  MySqlAttendanceDAO ..> DatabaseConnection
  MySqlWorkRequestDAO ..> DatabaseConnection
  AppContext ..> CheckInService : creates
  AppContext ..> MySqlHouseholdDAO : creates
  AppContext ..> ConsoleTagPrinter : creates
```

| Pattern | Where |
|---|---|
| MVC | JavaFX pages, controllers, services |
| DAO | 13 DAO interfaces, implemented in `dao.mysql` |
| Strategy | `TagPrinter`, implemented by `ConsoleTagPrinter` |
| Singleton | `DatabaseConnection` |
| Factory | `WorkRequestFactory` |
| Composition root | `AppContext`, the only class that chooses implementations |
