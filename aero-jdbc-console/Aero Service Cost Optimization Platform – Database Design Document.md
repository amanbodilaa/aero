# Aero Service Cost Optimization Platform – Database Design Document

Version 1.0 · 28 November 2026 · PostgreSQL 13 or later (tested on 16) · Prepared by Team Aero Companion files: 01\_create\_schema.sql (structure and reference data) and 02\_seed\_dummy\_data.sql (demo data)

## 1. Purpose and Decisions Taken

This document describes the PostgreSQL database behind the Aero platform. It covers all 32 user stories and is the counterpart of the UI Prototype Design Document. The two SQL scripts were run end to end on PostgreSQL 16: the schema and demo data load cleanly, a full rebuild works, and 16 deliberately invalid inputs were each rejected by the database.

The five open questions from the draft design were settled as follows. Change any of them before building the real backend if they do not match your intent.

| Question | Decision used |
| --- | --- |
| Roles per user | One role per user (`users.role_id`) |
| Lease status | Stored in `leases.status`, updated daily by `fn_refresh_lease_statuses`, with every change written to history |
| Currency | One currency per lease (`leases.currency`, default USD). Charges and billing inherit it |
| File storage | Files stay outside the database. `lease_documents.storage_key` points to the file store |
| BRD areas without stories | Not modelled (expenses, budgets, vendor invoices, productivity, cost insights, approval workflows) |

## 2. Conventions

| Topic | Convention |
| --- | --- |
| Schema | All objects live in schema `aero`. Extensions (btree\_gist, pg\_trgm, citext, pgcrypto) sit in `public` |
| Primary keys | `bigint generated always as identity` named `id` (`smallint` for roles) |
| Business codes | Business tables also have a unique `code` (CUS-0001, AST-0001, LSE-0001, DOC-0001, CHG-0001, BIL-0001) from one sequence each. The UI shows codes; joins use `id`. A rejected insert still consumes a number, so gaps are normal |
| Naming | snake\_case, plural table names, constraints prefixed `ck_` (check), `uq_` (unique), `ex_` (exclusion), indexes `ix_` and `ux_` |
| Types | money `numeric(14,2)`, dates `date`, timestamps `timestamptz`, snapshots `jsonb`, e-mail `citext` (case-insensitive) |
| Statuses | `varchar` plus a `CHECK` list, so adding a status is a small change |
| No hard deletes | Records become Inactive, Closed or Cancelled. The application role has no DELETE right anywhere |
| Audit columns | Main tables carry `created_at`, `created_by`, `updated_at`, `updated_by`. `updated_at` is maintained by a trigger |

## 3. Table Inventory

17 tables in 6 groups. `PK` = primary key, `FK` = foreign key, `UQ` = unique.

### 3.1 Access control (US-01 to US-05)

**roles** – `id` PK, `name` UQ varchar(30), `description`. Four rows: Admin, Operations, Finance, Business Manager.

**users**

| Column | Type | Rules |
| --- | --- | --- |
| id | bigint | PK |
| name | varchar(100) | Required, not blank |
| email | citext | UQ, format check |
| password\_hash | varchar(255) | Required. bcrypt hash only, never plain text |
| role\_id | smallint | FK to roles, required |
| status | varchar(10) | Active or Inactive, default Active |
| last\_login\_at | timestamptz | Set by the application at login |
| audit columns |  | created\_at, created\_by (FK users), updated\_at, updated\_by (FK users) |

**password\_reset\_tokens** – `id` PK, `user_id` FK, `token_hash` UQ (only the hash of the token is stored), `created_at`, `expires_at` (must be after created\_at), `used_at`. A token is valid when it is unused and not expired (30 minutes by default, see app\_settings).

### 3.2 Master data (US-06 to US-10)

**customers**

| Column | Type | Rules |
| --- | --- | --- |
| code | varchar(20) | UQ, auto CUS-nnnn |
| name | varchar(100) | Required |
| contact\_person | varchar(80) | Required |
| email | citext | Required, format check |
| phone | varchar(20) | 10 digits, or + followed by 7 to 15 digits |
| address | varchar(250) | Required |
| status | varchar(10) | Active or Inactive |
|  |  | Unique on (lower(name), email) stops duplicates that differ only by case |

**assets**

| Column | Type | Rules |
| --- | --- | --- |
| code | varchar(20) | UQ, auto AST-nnnn |
| name | varchar(100) | Required |
| asset\_type | varchar(30) | Aircraft, Engine, Avionics, Ground Equipment, Other |
| serial\_number | varchar(50) | UQ |
| acquisition\_date | date | Required (not-in-future rule is applied by the UI) |
| status | varchar(20) | Available, Leased, Under Maintenance, Retired. Default Available |

### 3.3 Leasing (US-11 to US-20)

**leases**

| Column | Type | Rules |
| --- | --- | --- |
| code | varchar(20) | UQ, auto LSE-nnnn |
| customer\_id, asset\_id | bigint | FK, required |
| start\_date, end\_date | date | end\_date must be after start\_date |
| currency | char(3) | Three capital letters, default USD |
| status | varchar(20) | Draft, Active, Due for Return, Overdue, Closed. Default Draft |
| owner\_user\_id | bigint | FK users. Receives the lease alerts |
| actual\_return\_date | date | Not before start\_date |
| return\_condition | varchar(20) | Good, Minor Damage, Major Damage |
| closed\_at, closed\_by | timestamptz, bigint | Set on closure |
|  |  | A Closed lease must have return date, condition and closed\_at. Two open leases of one asset cannot overlap (exclusion constraint) |

**lease\_status\_history** – `lease_id` FK, `from_status` (empty for the first row), `to_status`, `changed_at`, `changed_by` (empty means the automatic daily job), `note`.

**lease\_documents** – `code` UQ, `lease_id` FK, `file_name`, `document_type` (Contract, Amendment, Other), `version_no` (1 or more), `mime_type` (PDF, DOCX, JPG, PNG only), `size_bytes` (1 byte to 10 MB), `storage_key`, `checksum`, `uploaded_by` FK, `uploaded_at`. Unique on (lease, file name, version), so re-uploading a name creates the next version.

Duration is not stored. `fn_lease_duration_days` and the view `v_lease_overview` calculate it.

### 3.4 Billing (US-22 to US-27)

**lease\_charges** – `code` UQ, `lease_id` FK, `charge_type` (Base Lease Rate, Maintenance, Insurance, Other), `rate` (above 0, 2 decimals), `frequency` (Daily or Monthly), `effective_date`, audit columns.

**billing\_records**

| Column | Type | Rules |
| --- | --- | --- |
| code | varchar(20) | UQ, auto BIL-nnnn |
| lease\_id | bigint | FK, required |
| period\_start, period\_end | date | period\_end not before period\_start |
| amount | numeric(14,2) | Above 0. May be empty only while Draft or Cancelled |
| billing\_date | date | May be empty only while Draft or Cancelled |
| status | varchar(10) | Draft, Pending, Invoiced, Closed, Cancelled |
| expected\_amount | numeric(14,2) | Snapshot taken when saved, so later rate changes do not rewrite history |
| variance | numeric(14,2) | Generated column: amount minus expected\_amount |
| cancellation\_reason | varchar(250) | Required when Cancelled |
|  |  | Overlapping periods on one lease are blocked for non-cancelled records (exclusion constraint) |

**billing\_status\_history** – `billing_id` FK, `from_status`, `to_status`, `changed_at`, `changed_by`, `reason`.

**billing\_corrections** – `billing_id` FK, `reason` (required), `old_values` jsonb, `new_values` jsonb, `corrected_by` FK, `corrected_at`. One row per correction, giving the side-by-side old and new view of US-26.

### 3.5 Notifications and governance (US-20, US-31, US-32)

**notifications** – `user_id` FK, `lease_id` FK, `notification_type` (Upcoming-30, Upcoming-15, Upcoming-7, Overdue), `event_date`, `message`, `is_read`, `read_at`, `created_at`. One row per recipient. Unique on (user, lease, type, event date), so the job can run any number of times without duplicates. `is_read` must agree with `read_at`.

**audit\_logs** – `occurred_at`, `user_id`, `user_name`, `role_name`, `action`, `entity_type`, `entity_id`, `entity_code`, `old_values` jsonb, `new_values` jsonb, `reason`, `ip_address`. `user_id` has no foreign key on purpose, so logging is never blocked, and user and role names are copied in so history stays correct if a user later changes. Append-only (section 5).

**system\_error\_logs** – `occurred_at`, `module`, `severity` (Info, Warning, Error, Critical), `message`, `details` jsonb.

**downtime\_events** – `started_at`, `ended_at` (empty while still ongoing, must be after started\_at), `note`. Duration and availability % are calculated in queries.

### 3.6 Settings

**app\_settings** – `key` PK, `value` jsonb, `description`, `updated_by`, `updated_at`.

| Key | Default | Meaning |
| --- | --- | --- |
| currency | USD | Default currency for new leases |
| duration\_inclusive | true | Duration counts the end date |
| due\_for\_return\_days | 30 | Window before end date for Due for Return |
| alert\_days | \[30, 15, 7\] | Alert days (the notification type list allows only these three) |
| days\_per\_month | 30 | Divisor for Monthly charges on part periods |
| password\_min\_length | 8 | Password policy length |
| reset\_token\_minutes | 30 | Reset link validity |
| page\_size | 10 | Default rows per page |
| document\_max\_bytes | 10485760 | Upload limit |
| document\_types | PDF, DOCX, JPG, PNG | Allowed formats (the database also checks mime type) |

## 4. Relationships

| From | To | Meaning |
| --- | --- | --- |
| users.role\_id | roles | Each user has one role |
| leases.customer\_id | customers | A customer has many leases |
| leases.asset\_id | assets | An asset has many leases over time |
| leases.owner\_user\_id | users | Each lease has an owner |
| lease\_status\_history, lease\_documents, lease\_charges, billing\_records, notifications | leases | Many per lease |
| billing\_status\_history, billing\_corrections | billing\_records | Many per billing record |
| notifications.user\_id, password\_reset\_tokens.user\_id | users | Recipient / owner |
| created\_by, updated\_by, changed\_by, uploaded\_by, corrected\_by | users | Who did it |
| audit\_logs | any entity | Loose link by entity\_type and entity\_id, with no foreign key, so audit rows are never blocked or cascaded |

## 5. Rules the Database Enforces

| Rule | Mechanism | Story |
| --- | --- | --- |
| Unique e-mail, serial number, codes | Unique constraints | US-02, 09 |
| Duplicate customer (same name and e-mail, any case) | Unique index | US-06 |
| Valid statuses, types, formats, lengths, phone and e-mail patterns | Check constraints | Many |
| No overlapping open leases on one asset | Exclusion constraint `ex_leases_no_overlap` | US-11 |
| End date after start date | `ck_leases_dates` | US-11 |
| Closed lease needs return date, condition and closed\_at | `ck_leases_closed` | US-19 |
| No overlapping billing periods on a lease | Exclusion constraint `ex_billing_no_overlap` | US-24 |
| Billing only on Active, Due for Return, Overdue or Closed leases, and inside the lease dates | Trigger `trg_billing_validate` | US-24 |
| Only Draft or Cancelled billing may lack amount or date | `ck_billing_complete` | US-27 |
| Cancellation needs a reason | `ck_billing_cancel_reason` | US-25 |
| No new charge on a Closed lease; effective date not before lease start; no charge updates once billing exists | Trigger `trg_charge_lease_open` | US-22 |
| Customer with an open lease cannot be deactivated | Trigger `trg_customer_deactivation` | US-08 |
| Document size up to 10 MB and allowed file type | Check constraints | US-14 |
| One alert per recipient, lease, type and day | Unique constraint | US-20 |
| Audit log cannot be updated, deleted or truncated | Triggers `trg_audit_no_change`, `trg_audit_no_truncate` | US-31 |

**Left to the application** (these need the person's context or a screen message): allowed status transitions, writing history and audit rows on every change, asset status changes on lease activation and closure (the daily job handles activation), blocking lease closure while billing is incomplete, locking customer and asset once billing exists, acquisition date not in the future, password policy, password reset flow, and role checks.

## 6. Indexes

| Table | Index | Purpose |
| --- | --- | --- |
| customers | trigram on name; status | Partial-text search (US-07) |
| assets | trigram on name; status; type | Search and filters (US-10) |
| leases | (status, end\_date); customer\_id; asset\_id; owner\_user\_id | Lease lists, overdue and due-for-return queries |
| billing\_records | (lease\_id, status); status | Billing lists and pending views |
| notifications | (user\_id, is\_read) | Unread count in the header |
| audit\_logs | occurred\_at desc; (user\_id, time); (entity\_type, entity\_id) | Audit filters (US-31) |
| system\_error\_logs | occurred\_at desc; severity | Monitoring filters (US-32) |
| history, documents, charges, tokens | foreign key columns | Joins |

## 7. Functions and Views

| Object | Purpose |
| --- | --- |
| `fn_lease_duration_days(start, end)` | Duration in days, inclusive by default (US-16) |
| `fn_expected_billing(lease_id, from, to)` | Daily: rate × days. Monthly: rate × days ÷ days\_per\_month. Summed over charges effective in the period and rounded half-up to 2 decimals (US-23) |
| `fn_asset_utilization(from, to)` | Leased days, days in range and utilization % per asset (US-21) |
| `fn_refresh_lease_statuses(date)` | Daily job. Draft to Active once the start date arrives, then Due for Return and Overdue. Writes history, sets the asset to Leased on activation, returns the number changed (US-17, 18) |
| `fn_generate_lease_notifications(date)` | Daily job. Upcoming alerts at 30, 15 and 7 days and a daily overdue alert, for the lease owner and every active Business Manager. Safe to re-run (US-20) |
| `v_lease_overview` | Lease with customer, asset, owner, duration, overdue flag and days overdue |
| `v_overdue_leases` | Overdue leases, longest overdue first (US-18) |
| `v_billing_summary` | Count, billed, expected and variance by status |
| `v_pending_billing` | Draft and Pending records and incomplete records, with days pending and an incomplete flag (US-27) |

Dashboards and reports should read from these views and functions so that Operations, Finance and Management figures reconcile (US-28 to US-30). Run both job functions once a day, using pg\_cron or the application scheduler.

## 8. Security

Two database roles are created without a login. Give them a login and password when deploying, for example `alter role aero_app login password '...'`.

| Role | Rights |
| --- | --- |
| aero\_app (application) | SELECT, INSERT, UPDATE on all tables; no DELETE anywhere. UPDATE is withdrawn on audit\_logs, both status histories, billing\_corrections, system\_error\_logs, downtime\_events (only ended\_at and note stay editable) and notifications (only is\_read and read\_at stay editable). Sequence use is allowed |
| aero\_readonly (reporting, support) | SELECT only |

Passwords are stored only as bcrypt hashes. The demo script uses pgcrypto's `crypt()` to produce them; the real application should hash in application code or the same way. Reset tokens are stored only as hashes.

## 9. Story Traceability

| Stories | Main tables and objects |
| --- | --- |
| US-01, 04 | users, roles, audit\_logs (login and access-denied events) |
| US-02, 03 | users, roles, audit\_logs |
| US-05 | password\_reset\_tokens, users |
| US-06, 07, 08 | customers, deactivation trigger |
| US-09, 10 | assets |
| US-11, 12, 13 | leases, lease\_status\_history, overlap constraint |
| US-14, 15 | lease\_documents |
| US-16, 17, 18 | fn\_lease\_duration\_days, fn\_refresh\_lease\_statuses, v\_overdue\_leases |
| US-19 | leases (closure fields), lease\_status\_history |
| US-20 | notifications, fn\_generate\_lease\_notifications |
| US-21 | fn\_asset\_utilization |
| US-22, 23 | lease\_charges, fn\_expected\_billing |
| US-24, 25, 26 | billing\_records, billing\_status\_history, billing\_corrections |
| US-27 | v\_pending\_billing |
| US-28, 29, 30 | v\_lease\_overview, v\_billing\_summary, fn\_asset\_utilization |
| US-31 | audit\_logs |
| US-32 | system\_error\_logs, downtime\_events |

## 10. Running the Scripts

| Step | Command |
| --- | --- |
| 1. Create an empty database | `createdb aero` |
| 2. Create the structure | `psql -v ON_ERROR_STOP=1 -d aero -f 01_create_schema.sql` |
| 3. Load demo data (optional) | `psql -v ON_ERROR_STOP=1 -d aero -f 02_seed_dummy_data.sql` |
| Rebuild from scratch | `drop schema aero cascade;` then repeat steps 2 and 3 |

Script 01 also loads the four roles and the application settings, because the application needs them in every environment. The extensions need a database user with permission to create them (a superuser on most setups; on managed services they are normally available to the owner). Script 02 is for an empty schema and should be run once. Never load it into production.

## 11. Demo Data

All dates are relative to the day the script runs, so overdue and alert behaviour always shows. Demo password for every user: `Demo@1234`.

| Table | Rows | Highlights |
| --- | --- | --- |
| users | 8 | Two per role; Karan Joshi (Finance) is Inactive. Emails end in @aero.demo |
| customers | 8 | Orion Aerial Surveys is Inactive with no open lease |
| assets | 12 | Nine Leased, one Available, one Under Maintenance, one Retired |
| leases | 14 | 4 Active, 2 Due for Return (one ends in 7 days, one in 15), 3 Overdue (5, 15 and 40 days), 3 Closed, 2 Draft |
| lease\_documents | 9 | One contract has two versions |
| lease\_charges | 14 | Daily and Monthly mixed, one lease with two charges |
| billing\_records | 21 | Draft 3, Pending 3, Invoiced 4, Closed 10, Cancelled 1 |
| notifications | 15 | Created by the real job function; one marked read |
| audit\_logs | 33 | Create, update, status change, upload, download, correction, login, access-denied |
| system\_error\_logs, downtime\_events | 15 and 3 | All four severities |

Built-in test scenarios:

- **Billing variance:** BIL-0005 is billed 150.00 above expected.
- **Corrected record:** BIL-0011 has a correction row (19 days corrected to 20).
- **Cancelled and re-billed period:** BIL-0013 is cancelled and BIL-0014 re-bills the same period.
- **Incomplete Drafts:** BIL-0008 and BIL-0017 have no amount or date; BIL-0017 is 45 days old.
- **Blocked closure:** LSE-0007 is Overdue and has the Draft BIL-0017, so closing it must be refused.
- **Overlap test:** King Air 350 has a closed past lease and a future Draft, so a new overlapping lease must be refused.
- **Customer guard:** Skyline has an active lease, so deactivating it must be refused.

## 12. Differences from the UI Prototype Design Document

| UI document | Database design | Reason |
| --- | --- | --- |
| Charge has a currency field | Currency sits on the lease | Enforces one currency per lease |
| Billing has no currency | Billing uses the lease currency | Same |
| Notification has recipient roles and a list of readers | One row per user with is\_read | Simpler unread counts and per-user read state |
| Document stores metadata | Same, plus storage\_key and checksum | Points to the real file store |
| Audit entry is one record | Same, with user and role names copied in | History stays correct if users change |
| Audit retention not enforced | Audit table is append-only; retention and partitioning left for later | Retention period is still to be agreed |

## 13. Notes and Limits

- The database does not know the current user. The application must write audit and history rows (a good place is one service layer, as in the UI design), or a later release can add automatic audit triggers.
- `alert_days` is limited to 30, 15 and 7 by the notification type check. Changing it needs a matching change to that check.
- Files are not stored in the database. The file store, its backups and its access control still need to be provided.
- Plan regular backups and, if audit volume grows, monthly partitioning of audit\_logs.
- Areas without stories (expenses, budgets, vendor invoices, productivity, cost insights, approvals) can be added as new tables later without changing the ones above.
