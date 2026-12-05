# Screenshots

All screens of the running application, followed by CRUD activity in MySQL Workbench. Captured against the seed data in `kids_checkin_seed_mysql.sql`.

## Application

### Sign-in and registration

| | |
|---|---|
| Sign-in | ![](screenshots/app/01-sign-in.png) |
| Create parent account | ![](screenshots/app/02-create-parent-account.png) |
| Claim counter registration | ![](screenshots/app/03-claim-registration.png) |

### Parent (Maria Lopez, also a volunteer)

| | |
|---|---|
| Home | ![](screenshots/app/04-home.png) |
| Family & children | ![](screenshots/app/05-family-and-children.png) |
| Pickup list, including do-not-release | ![](screenshots/app/06-pickup-list.png) |
| Check-in history | ![](screenshots/app/07-check-in-history.png) |
| Volunteering (approved) | ![](screenshots/app/08-volunteering-approved.png) |

### Sunday operations (volunteer)

| | |
|---|---|
| My shift | ![](screenshots/app/09-my-shift.png) |
| Check in: family, children, care alerts | ![](screenshots/app/10-check-in.png) |
| Check-in complete with pickup code | ![](screenshots/app/11-check-in-complete.png) |
| Printed tags (NetBeans Output window) | ![](screenshots/app/12-printed-tags.png) |
| Register family at counter | ![](screenshots/app/13-counter-registration.png) |
| Check out: code verified | ![](screenshots/app/14-check-out.png) |
| No valid code: photo ID override | ![](screenshots/app/15-override.png) |
| Refused pickup: do-not-release person | ![](screenshots/app/16-refused-pickup.png) |
| Room roster with two-adult rule | ![](screenshots/app/17-room-roster.png) |
| Report incident | ![](screenshots/app/18-report-incident.png) |

### Volunteer onboarding across both enterprises

| | |
|---|---|
| Pending volunteer's steps (Kevin Smith) | ![](screenshots/app/19-volunteering-pending.png) |
| Police records queue: supervisor (police theme) | ![](screenshots/app/20-records-queue-supervisor.png) |
| Police clerk completes a check | ![](screenshots/app/21-complete-check.png) |
| Pastor's onboarding view: ready for approval | ![](screenshots/app/22-onboarding-ready.png) |

### Pastoral office

| | |
|---|---|
| Volunteers | ![](screenshots/app/23-volunteers.png) |
| Family records: removal requests and records | ![](screenshots/app/24-family-records.png) |
| Merge duplicate families | ![](screenshots/app/25-merge-families.png) |
| Services | ![](screenshots/app/26-services.png) |
| Report: attendance by room | ![](screenshots/app/27-report-attendance.png) |
| Report: incidents | ![](screenshots/app/28-report-incidents.png) |
| Church settings | ![](screenshots/app/29-church-settings.png) |

## CRUD in MySQL Workbench

Each pair shows the same query before and after the action in the app.

| Operation | Before | After |
|---|---|---|
| **Create**: parent registers a child | ![](screenshots/crud/01-create-child-before.png) | ![](screenshots/crud/02-create-child-after.png) |
| **Read**: attendance joined with children and rooms | ![](screenshots/crud/03-read-attendance.png) | |
| **Update**: check-out changes attendance status | ![](screenshots/crud/05-update-checkout-after.png) |
| **Update**: police check moves through its lifecycle | ![](screenshots/crud/06-update-work-request-before.png) | ![](screenshots/crud/07-update-work-request-after.png) |
| **Update (soft delete)**: pastor deactivates a child | ![](screenshots/crud/08-soft-delete-before.png) | ![](screenshots/crud/09-soft-delete-after.png) |
| **Delete**: parent removes a pickup person | ![](screenshots/crud/10-delete-pickup-before.png) | ![](screenshots/crud/11-delete-pickup-after.png) |
| **Delete**: pastor permanently deletes a duplicate record | ![](screenshots/crud/12-delete-duplicate-before.png) | ![](screenshots/crud/13-delete-duplicate-after.png) |
