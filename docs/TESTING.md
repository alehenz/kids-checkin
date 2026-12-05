# Test scenarios

Run against a freshly loaded database (`kids_checkin_schema_mysql.sql`, then `kids_checkin_seed_mysql.sql`). Scenarios are ordered so each builds on the previous one. Demo accounts are listed in the README.

## Core check-in and checkout

| # | Steps | Expected result |
|---|---|---|
| 1 | Log in as `ksmith`, start a shift | Refused: clearance pending |
| 2 | Log in as `mlopez`, start a Counter shift for Sunday 11 AM | Parent and volunteer tabs both visible |
| 3 | Check in Sofia and Mateo (search "sof") | Two child tags and one parent tag in the Output window, one shared code |
| 4 | Check in Sofia again | Refused: already checked in |
| 5 | Check in Mia Chen, then Ethan Chen | Refused: not yet walking; outside ages 1 to 12 |
| 6 | Check out, room Preschool, enter the Lopez code | Only Sofia listed |
| 7 | Same code in the Toddlers room | Refused; message names the rooms the children are in |
| 8 | Check out Sofia, then Mateo from his room | Code expires after the last child |
| 9 | Enter the expired code again | Refused: do not release |

## Registration

| # | Steps | Expected result |
|---|---|---|
| 10 | Check in page, search "zzz", answer Yes | Counter registration opens; after saving, the new family is selected and ready to check in |
| 11 | Same, with consent unchecked | Refused: consent required |
| 12 | Sign-in screen > Claim counter registration: Chen, 416-555-0122 | Grace Chen gets a login; household becomes Active |
| 13 | Sign-in screen > Create parent account, sign in, Family & children > add a child | Child saved and findable in check-in search |

## Safety features

| # | Steps | Expected result |
|---|---|---|
| 14 | Room roster, select a child, Undo selected check-in | Row kept as Cancelled with the volunteer's name and time |
| 15 | Check out > No valid code, family Lopez, ID name `Jorge Lopez` | DO NOT RELEASE; incident recorded |
| 16 | Same, ID name `Rosa Martinez`, approver `mlopez` | Refused: approver must be an admin |
| 17 | Same, approver `dreyes` / `Admin123!` | Released and recorded as an override |
| 18 | Check in a family, then Reprint tags | Same code, tags marked REPRINT, only children still checked in |
| 19 | Reprint for a family with no check-in today | Refused: nothing to reprint |

## Administration and reports

| # | Steps | Expected result |
|---|---|---|
| 20 | Log in as `dreyes`, Services > close Sunday 11 AM while children are checked in | Refused: children still checked in |
| 21 | Reports > last week's service > Incidents | Mateo's incident from the seed data |
| 22 | Log in as `mlopez` > Check-in history | Last week's attendance for Sofia and Mateo |
| 23 | Log in as `dreyes` > Volunteer onboarding > select Kevin Smith > Approve | Refused: no Clear result disclosed yet |

## Volunteer onboarding across enterprises (run in order)

| # | Steps | Expected result |
|---|---|---|
| 24 | `dreyes` > Volunteer onboarding > select Kevin Smith | Police check Submitted, result not visible to the church |
| 25 | `pclerk` > Records queue > select Kevin's check > Complete check | Refused: only the assigned clerk can complete it |
| 26 | `psuper` > select the check > Release result | Refused: cannot move from Submitted to Released |
| 27 | `psuper` > select Priya Nair > Assign to clerk | Status Assigned to Priya Nair |
| 28 | `pclerk` > Complete check: Clear, with notes | Status Completed |
| 29 | `dreyes` > Volunteer onboarding > Kevin | Still "result not visible to the church" |
| 30 | `psuper` > Release result to applicant | Status Released |
| 31 | `ksmith` > Volunteering | Shows "Released to you. Result: Clear" |
| 32 | `ksmith` > Consent to share result with church | Disclosure request created |
| 33 | `pclerk` or `psuper` > select the Disclosure > Process disclosure | Status Disclosed |
| 34 | `dreyes` > Volunteer onboarding > Kevin | "Disclosed by police. Result: Clear"; not ready (no interview) |
| 35 | `dreyes` > Schedule interview for a future date | Interview Scheduled |
| 36 | `ksmith` > Volunteering > Confirm interview | Interview Confirmed |
| 37 | `dreyes` > Record interview outcome: Passed | Status shows READY FOR APPROVAL |
| 38 | `dreyes` > Approve volunteer | Approved; `ksmith` can now start a shift |
| 39 | Log in as the parent created in scenario 13 > Volunteering > Apply | Application appears in the pastor's queue |
| 40 | `dreyes` > Volunteer onboarding > Accept the application | Applicant gets the Volunteer role, Pending; their police check can start |
| 41 | `dreyes` > Church settings > change the code | Next police check carries the new code |

## Family records and removal (pastor only)

| # | Steps | Expected result |
|---|---|---|
| 42 | `mlopez` > Family & children > select Sofia > Ask pastor to remove | Request sent; Sofia still visible to the parent |
| 43 | `dreyes` > Family records | The request appears in the queue |
| 44 | Accept it | Sofia shows "(inactive)" in Family records; she no longer appears in check-in search or on My family |
| 45 | Search "chen" in Family records | Two Chen families: Active and Pending (the duplicate) |
| 46 | Select the Pending Chen > Merge selected family into... > the Active Chen | Duplicate marked Merged; its Leo and Grace now listed in the Active family |
| 47 | Select the duplicate Leo (no history) > Delete permanently | Deleted |
| 48 | Select Mateo Lopez > Delete permanently | Refused: has history; deactivate instead |
| 49 | Select Grace Chen (the original) > Deactivate | Refused: only active guardian of active children |
| 50 | Select the duplicate Grace Chen > Delete permanently | Deleted |
| 51 | Deactivate Carlos Lopez, then try the override flow with ID name "Carlos Lopez" | Not authorized: inactive guardians cannot pick up |
| 52 | Reactivate Sofia | She is back in check-in search |
