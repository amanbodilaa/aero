# Aero Service Cost Optimization Platform – JDBC Console Application Design Document

Nov 28, 2026 · @Aman Bodila

## 1. Purpose, scope and fixed decisions

This console application delivers 27 of the 32 user stories (105 story points) on the finished PostgreSQL schema, using plain JDBC with no ORM and no Maven.

**In scope (27 stories)**

| Module | Stories |
| --- | --- |
| Authentication & security | US-01, 04, 05 |
| User management | US-02, 03 |
| Customers | US-06, 07, 08 |
| Assets | US-09, 10 |
| Lease management | US-11, 12, 13, 19 |
| Documents | US-14, 15 |
| Lease tracking | US-16, 17, 18 |
| Notifications | US-20 |
| Billing | US-22, 23, 24, 25, 26, 27 |
| Audit | US-31 |

**Deferred:** US-21 (utilization report), US-28, 29, 30 (dashboards) and US-32 (system monitoring). Their database objects stay in the schema but the application does not use them: `fn_asset_utilization`, `system_error_logs` and `downtime_events`. Because dashboards are deferred, the role-based home page in US-01 is a role-based main menu.

**Fixed decisions**

1. **Layer flow:** Console → BO → Service → DAO → DAOImpl → PostgreSQL. POJOs carry data between the layers.
2. **BO** is a domain object that bundles state with the rules that need no database. It validates itself and calls the Service.
3. **POJO** is a plain data holder with no logic. DAOImpl is the only place that runs SQL.
4. **No Maven.** The project compiles with `javac` and runs with `java`. The PostgreSQL JDBC driver JAR is supplied by the team and placed in `lib/`.
5. **Database is frozen.** The app uses `01_create_schema.sql` as is, with no schema changes. Reference data (roles, `app_settings`) comes from that script.
6. **Changes removed in the revised stories stay removed:** account lockout, inactivity timeout, last-admin guard, password-history check, role-based result filtering and malware scanning.

## 2. Architecture

Every action travels down the same six layers: only Console talks to the user, and only DAOImpl talks to the database.

| Layer | Holds | Calls | Must not |
| --- | --- | --- | --- |
| Console | Menus, Scanner input, table printing, paging prompts | BO only | Contain SQL, rules, Service or POJO code |
| BO | State plus rules that need no database: `validate()`, computed values (duration, overdue flag, expected amount, variance), allowed status moves. Action methods such as `create()`, `update()`, `close()` | Service, passing POJOs | Open connections or run SQL |
| Service | Rules that need the database (uniqueness, overlap, active lease, incomplete billing), the permission check, the transaction, audit and history rows | DAO interfaces | Read input or print output |
| DAO | One interface per aggregate, listing the operations | none | Hold logic |
| DAOImpl | `PreparedStatement` SQL, row-to-POJO mapping, `SQLException` translation | JDBC | Apply business rules |
| POJO | Fields, getters and setters | none | Hold logic |

**Where a rule lives**

- It needs only the object's own fields → BO.
- It needs a lookup or a write → Service.
- It protects data integrity → the database constraint stays as the last line of defence, and DAOImpl translates its error into a readable message.

**BO and POJO:** each BO has `toPojo()` and `fromPojo()`. Console sees only BOs. Service, DAO and DAOImpl see only POJOs.

**Worked example: create a lease (US-11)**

1. `LeaseConsole` collects customer, asset, start and end date into a `LeaseBO` and calls `lease.create()`.
2. `LeaseBO.validate()` checks mandatory fields, date formats and end date after start date.
3. `LeaseBO` converts itself to a `LeasePOJO` and calls `LeaseService.create(pojo)`.
4. The Service checks the user's permission, then opens a transaction.
5. It loads the customer and asset through their DAOs and confirms the customer is Active and the asset is Available.
6. It checks for an overlapping open lease on the asset, then calls `LeaseDAO.insert()`.
7. It writes the status-history row and the audit row in the same transaction, then commits.
8. `LeaseDAOImpl` returns the generated `LSE-nnnn` code, which flows back up to Console.

## 3. Package structure and class inventory

The project is one source tree under `src/com/aero`, grouped by layer, plus folders for the driver, configuration, SQL scripts and runtime files.

```text
aero-console/
  lib/                  PostgreSQL JDBC driver JAR (supplied by the team)
  config/app.properties database URL, user, password, folders
  sql/                  01_create_schema.sql, 03_bootstrap_admin.sql
  filestore/            uploaded lease documents (created at runtime)
  exports/              CSV exports and downloaded documents (runtime)
  outbox/               simulated password-reset emails (runtime)
  logs/app.log          unexpected errors with stack traces (runtime)
  build.sh / build.bat  javac compile into out/
  run.sh / run.bat      java -cp out:lib/* com.aero.Main
  src/com/aero/
    Main.java
    console/    MainMenu, LoginConsole, UserConsole, CustomerConsole, AssetConsole,
                LeaseConsole, DocumentConsole, ChargeConsole, BillingConsole,
                NotificationConsole, AuditConsole, ConsoleIO, TablePrinter
    bo/         UserBO, CustomerBO, AssetBO, LeaseBO, LeaseDocumentBO, LeaseChargeBO,
                BillingRecordBO, BillingCorrectionBO, NotificationBO, AuditBO, AuthBO
    service/    AuthService, UserService, CustomerService, AssetService, LeaseService,
                DocumentService, ChargeService, BillingService, NotificationService,
                AuditService, JobService
    dao/        UserDAO, RoleDAO, CustomerDAO, AssetDAO, LeaseDAO, LeaseHistoryDAO,
                DocumentDAO, ChargeDAO, BillingDAO, BillingHistoryDAO,
                BillingCorrectionDAO, NotificationDAO, AuditDAO, SettingsDAO, JobDAO,
                ResetTokenDAO
    dao/impl/   one <Name>DAOImpl per interface above
    pojo/       UserPOJO, CustomerPOJO, AssetPOJO, LeasePOJO, LeaseDocumentPOJO,
                LeaseChargePOJO, BillingPOJO, BillingCorrectionPOJO, NotificationPOJO,
                AuditPOJO, ResetTokenPOJO, and read models LeaseOverviewPOJO,
                PendingBillingPOJO
    enums/      Role, Permission, UserStatus, CustomerStatus, AssetType, AssetStatus,
                LeaseStatus, ReturnCondition, DocumentType, ChargeType, Frequency,
                BillingStatus, NotificationType
    util/       DbConnection, TransactionManager, Config, Session, DateUtil,
                PasswordPolicy, CsvWriter, FileStore, JsonLite, SqlText
    exception/  AeroException, ValidationException, AccessDeniedException,
                BusinessRuleException, NotFoundException, DuplicateException,
                DataAccessException
```

The two read models map the database views `v_lease_overview` and `v_pending_billing`. Services are concrete classes (the DAO layer is the only interface and implementation pair).

## 4. Cross-cutting design

These eleven mechanisms are written once and used by every module.

| Topic | Design |
| --- | --- |
| Session | `Session` holds user id, name and role from login until logout. The role is fixed at login (US-04). Before every action the Service re-reads the user's status from the database, so a deactivated user loses access immediately (US-03). |
| Permissions | A `Permission` enum plus a role-to-permission map. Console builds menus from it (hide what is not allowed) and each Service method calls `require(Permission)` (reject with "Access denied", and write the attempt to the audit log). |
| Transactions | `TransactionManager.run(conn -> ...)` opens a connection with auto-commit off, commits on success and rolls back on any exception. Every DAO method takes the `Connection` as its first argument. One Service method is one transaction. |
| Audit | `AuditService.record(conn, action, entityType, entityId, entityCode, oldValues, newValues, reason)` writes `audit_logs` inside the same transaction as the change. Old and new values are JSON built by `JsonLite` and cast with `?::jsonb`. Password hashes are never included. |
| Errors | One exception hierarchy. DAOImpl maps SQLState `23505` (unique), `23P01` (overlap), `23514` (check or trigger) and `23503` (foreign key) to a named exception with a plain message, using the constraint name. Console prints the message. Unexpected errors print a generic line and go to `logs/app.log`. |
| Passwords | Hashed in SQL: create with `crypt(?, gen_salt('bf', 8))`, verify with `password_hash = crypt(?, password_hash)`, matching the seed script. The policy (8+ characters, upper, lower, digit, special, length from `app_settings`) is checked in `UserBO`. Entry is masked with `System.console().readPassword()`. |
| Password reset | A 32-byte random token from `SecureRandom` is written to an `outbox/` text file as the simulated email, only when the email is registered. Console always shows the same generic message. Only the SHA-256 hash is stored in `password_reset_tokens`. It expires after `reset_token_minutes` (30) and is single-use (`used_at`). |
| Daily jobs | `JobService.runDaily(today)` calls `fn_refresh_lease_statuses(today)` and then `fn_generate_lease_notifications(today)`, passing the Java date so one clock is used. It runs at startup and from a menu item for Operations and Admin. It is safe to re-run. The result is audited under the user name "System". |
| Paging and search | Page size comes from `app_settings.page_size` (10). List queries use `LIMIT`/`OFFSET` plus a count. Search uses `ILIKE '%term%'` with `%`, `_` and `\` escaped, always parameterised. Console navigation is N (next), P (previous), Q (quit). |
| CSV export | `CsvWriter` writes to `exports/<name>-<yyyyMMdd-HHmmss>.csv` with RFC 4180 quoting. Cells starting with `=`, `+`, `-` or `@` get a leading apostrophe. Exports are audited. |
| File store | Files live under `filestore/leases/<lease code>/v<version>/<file name>`. The relative path is `storage_key`. File names are stripped of any path and limited to letters, digits, space, dot, dash and underscore. Type is checked by extension and by first bytes (PDF, PNG, JPG, DOCX). Size must be 1 byte to `document_max_bytes` (10 MB). Checksum is SHA-256. The file is written first, the database row second, and the file is removed if the insert fails. |

## 5. Role-permission matrix and menus

US-04 requires a matrix signed off before go-live; this one is the proposal, held in one `Permission` map so it can change without touching the screens.

| Function (stories) | Admin | Operations | Finance | Business Manager |
| --- | :-: | :-: | :-: | :-: |
| Users: create, update, deactivate (02, 03) | Write | – | – | – |
| Audit history and export (31) | View | – | – | – |
| Customers: create, update, deactivate (06, 08) | – | Write | – | – |
| Customers: search and view (07) | – | View | View | View |
| Assets: create, update (09, 10) | – | Write | – | – |
| Assets: search and view (10) | – | View | View | View |
| Leases: create, update, close (11, 13, 19) | – | Write | – | – |
| Leases: search, view, duration, status (12, 16, 17) | – | View | View | View |
| Overdue leases (18) | – | View | – | View |
| Documents: upload (14) | – | Write | – | – |
| Documents: view and download (15) | – | View | View | View |
| Notifications (20) | – | View | – | View |
| Run daily jobs (17, 20) | Run | Run | – | – |
| Charges and expected amount (22, 23) | – | – | Write | View |
| Billing: create, status, correct (24, 25, 26) | – | – | Write | – |
| Billing: pending and incomplete list (27) | – | – | View | View |

Password reset (US-05) and login (US-01) are open to everyone before login.

**Main menu by role** (the role-based home page of US-01; entries the role cannot use are not shown)

- **Admin:** User management, Audit history, Run daily jobs, Logout.
- **Operations:** Customers, Assets, Leases (create, search, update, close, overdue list, documents), Notifications, Run daily jobs, Logout.
- **Finance:** Customers (view), Assets (view), Leases (view, documents), Charges, Billing (create, status, correct, pending list), Logout.
- **Business Manager:** Customers, Assets, Leases (view, overdue list, documents), Billing (view), Notifications, Logout.

After login, Operations and Business Manager users see their unread notification count above the menu.

## 6. Story-by-story design

Each row says what BO checks without the database, what Service checks with it, and what is written. Every Service method also calls the permission check (section 4) and every change writes an audit row in its own transaction.

| Story | BO (no database) | Service (database rules) | Writes and audit action |
| --- | --- | --- | --- |
| US-01 Login | Email and password mandatory; password entry masked | One generic message for unknown email or wrong password; Inactive users refused; Session set | `users.last_login_at`; audit Login, or Login Failed (user id empty, typed email as user name, role "Unknown") |
| US-02 Create user | Name, email, role mandatory; email format; role from the four; password policy | Admin only; email unique (case-insensitive) | `users`; audit Create |
| US-03 Update / deactivate | Same validations as create; confirmation prompt before deactivation | Admin only; cannot deactivate own account; no hard delete | `users`; audit Update, Role Change or Deactivate with old and new values |
| US-04 Access control | Menus built from the permission map | `require(Permission)` in every method; user status re-read each action | Denied attempts audited as Access Denied |
| US-05 Reset password | Email mandatory and valid; new password policy; confirmation matches | Token created only for a registered, Active email; token must be unused and unexpired; hash updated and token marked used in one transaction | `password_reset_tokens`, `users`; audit Password Reset (request and completion) |
| US-06 Create customer | All five fields mandatory; email format; phone is 10 digits or `+` and 7–15 digits; length limits 100 / 80 / 250 | Duplicate name plus email refused; status defaults to Active; code `CUS-nnnn` from the database | `customers`; audit Create |
| US-07 Search customer | Search term trimmed | Matches name, code, email or phone, partial and case-insensitive; paged; "No records found" | None |
| US-08 Update / deactivate | Same validations as create | Customer with a lease not Closed cannot be deactivated (Service check plus database trigger); Inactive customers hidden from lease creation | `customers`; audit Update or Deactivate |
| US-09 Create asset | Name, type, serial, status mandatory; type from list; status Available, Under Maintenance or Retired; acquisition date not in the future | Serial number unique | `assets`; audit Create |
| US-10 Search / update asset | Same validations as create | Not set to Available or Retired while an open lease exists; serial locked once any lease exists; Leased is set only by lease activation | `assets`; audit Update with old and new |
| US-11 Create lease | Customer, asset, start, end mandatory; end after start | Customer Active; asset Available; no overlapping open lease; owner is the logged-in user; currency from `app_settings`; status Draft; status refresh run afterwards so a started lease turns Active and the asset Leased | `leases`, `lease_status_history`; audit Create |
| US-12 Search / view lease | Filters: code, customer, asset, status, date range (from not after to) | Reads `v_lease_overview`; detail adds charges, documents and billing summary; paged | None |
| US-13 Update lease | Reason mandatory; end after start | Not Closed; overlap re-checked on date change; customer and asset locked once any billing record exists; new end date not before the last billed period | `leases`; audit Update with old, new and reason |
| US-14 Upload document | File exists; type Contract, Amendment or Other; extension PDF, DOCX, JPG, PNG; size 1 byte to 10 MB | Lease exists; same file name gets the next version; file and row written as described in section 4 | `lease_documents`, file store; audit Upload |
| US-15 Retrieve documents | None | Lists type, version, uploader and date; download copies the file out after a permission check | Audit Download |
| US-16 Lease duration | `LeaseBO.durationDays()` and `durationMonths()`; end date counted per `duration_inclusive`; blank if either date is missing or invalid | None | Not stored |
| US-17 Lease status | `LeaseBO.canMoveTo()` blocks invalid moves | Daily job moves Draft, Active, Due for Return and Overdue; only closure is a manual move; filter by status | `lease_status_history` |
| US-18 Overdue leases | None | Reads `v_overdue_leases`: customer, asset, end date, days overdue; sort and filter; clears on closure | None |
| US-19 Close lease | Return date not before start (and not in the future); condition Good, Minor Damage or Major Damage | Lease not already Closed; blocked while a non-cancelled billing record is Draft or missing data; asset becomes Available, or Under Maintenance after Major Damage | `leases`, `assets`, `lease_status_history`; audit Status Change |
| US-20 Notifications | None | Job creates alerts at 30, 15 and 7 days and daily when overdue; list unread, mark one or all as read | `notifications.is_read`, `read_at` |
| US-22 Record charge | Lease, type, rate, frequency, effective date mandatory; rate above 0 with at most 2 decimals; currency shown read-only | Lease exists and is not Closed; effective date not before lease start; existing charge rates locked once billing exists; new charge effective date must be after latest billed period | `lease_charges`; audit Create or Update |
| US-23 Expected billing | Message when rate or dates are missing | Calls `fn_expected_billing(lease, start, end)`: daily rate × days; monthly rate × days ÷ 30; 2 decimals | Not stored on its own |
| US-24 Create billing | Lease, period, amount, billing date mandatory; amount above 0; period end not before start | Lease Active, Due for Return, Overdue or Closed; period inside lease dates; no overlapping period; expected amount saved as a snapshot; status Draft | `billing_records`, `billing_status_history`; audit Create |
| US-25 Billing status | `BillingBO.canMoveTo()`: Draft → Pending → Invoiced → Closed; cancel needs a reason | Closed and Cancelled are read-only; a record missing amount or date cannot leave Draft | `billing_status_history`; audit Status Change |
| US-26 Correct billing | Reason mandatory; same validations as create | Finance only; Draft, Pending or Invoiced only; expected amount recalculated and variance shown old against new | `billing_records`, `billing_corrections`; audit Correction |
| US-27 Pending billing | None | Reads `v_pending_billing`; filters lease, customer, period, status; days pending shown; sortable; CSV export | Audit Export |
| US-31 Audit history | Date range: from not after to | Admin only; filters user, entity type, action, date; paged; CSV export; no update or delete exists in the DAO | Audit Export |

## 7. Business rules and state machines

Lease, billing and asset each follow a fixed set of moves, and the BO of each (`canMoveTo()`) refuses anything else.

&#91;embedded content: state machines · lease, billing and asset\]

Only the daily job moves a lease between its first four states; Operations closing it is the one manual lease move.

**Calculated values**

- **Duration (US-16):** days = end date − start date + 1, because `duration_inclusive` is `true`. Months are the whole months between the two dates (`java.time.Period`).
- **Due for Return:** end date is within `due_for_return_days` (30) of today.
- **Overdue (US-18):** lease is not Draft or Closed and its end date is before today. Days overdue = today − end date.
- **Variance:** billed amount − expected amount. The database generates it from the saved snapshot.

```latex
\text{Daily charge} = \text{rate} \times \big((\text{period end} - \max(\text{period start},\ \text{effective date})) + 1\big)
\text{Monthly charge} = \text{rate} \times \dfrac{\text{days in period}}{30}
```

Expected billing is the sum over every charge effective on or before the period end, rounded half-up to 2 decimals (`fn_expected_billing`).

**Rules that cut across the three machines**

- The daily job, not a user, moves a lease between Draft, Active, Due for Return and Overdue. It works from dates, so extending an end date can move a lease back from Overdue to Due for Return or Active.
- Closing a lease is the only manual lease move. It sets the asset to Available, or to Under Maintenance after Major Damage.
- While an open lease exists, the only manual asset change allowed is to Under Maintenance. Leased is never set by hand.
- Closed and Cancelled billing records are read-only. A billing record missing its amount or billing date cannot leave Draft.
- No record is ever deleted. Deactivation, closure and cancellation are status changes with history.

## 8. Database interaction

The app connects as `aero_app` (no DELETE, no update on audit or history tables) with `currentSchema=aero,public`, so SQL does not repeat the schema name.

**DAO to table map**

| DAO | Tables, views and functions | Main operations |
| --- | --- | --- |
| UserDAO | `users` | insert, findByEmail, findById, search, update, setStatus, updateLastLogin, verifyPassword, setPassword |
| RoleDAO | `roles` | list, findByName |
| CustomerDAO | `customers` | insert, findById, search, update, setStatus, hasOpenLease |
| AssetDAO | `assets` | insert, findById, search, update, setStatus, hasAnyLease, hasOpenLease, listAvailable |
| LeaseDAO | `leases`, `v_lease_overview`, `v_overdue_leases` | insert, findById, search, update, close, findOverlap, listOverdue |
| LeaseHistoryDAO | `lease_status_history` | insert, listByLease |
| DocumentDAO | `lease_documents` | insert, listByLease, findById, nextVersion |
| ChargeDAO | `lease_charges`, `fn_expected_billing` | insert, update, listByLease, findByLeaseAndType, expectedAmount |
| BillingDAO | `billing_records`, `v_pending_billing`, `v_billing_summary` | insert, findById, search, update, updateStatus, listPending, summaryByLease, hasBilling, lastPeriodEnd, countIncomplete |
| BillingHistoryDAO | `billing_status_history` | insert, listByBilling |
| BillingCorrectionDAO | `billing_corrections` | insert, listByBilling, countAll |
| NotificationDAO | `notifications` | listUnread, markRead, markAllRead, unreadCount |
| AuditDAO | `audit_logs` | insert, search, export (no update or delete) |
| SettingsDAO | `app_settings` | getString, getInt, getBoolean |
| ResetTokenDAO | `password_reset_tokens` | insert, findValidByHash, markUsed |
| JobDAO | `fn_refresh_lease_statuses`, `fn_generate_lease_notifications` | refreshStatuses(date), generateNotifications(date) |

**Key SQL patterns** (all parameterised)

```sql
-- codes and ids come back from the insert
INSERT INTO customers (...) VALUES (...) RETURNING id, code;

-- password handling stays in SQL
INSERT INTO users (name, email, password_hash, role_id, status)
VALUES (?, ?, crypt(?, gen_salt('bf', 8)), ?, 'Active');
SELECT id FROM users WHERE email = ? AND password_hash = crypt(?, password_hash);

-- search with escaped wildcards and paging
SELECT ... FROM customers
 WHERE name ILIKE ? ESCAPE '\' OR code ILIKE ? ESCAPE '\' OR email ILIKE ? ESCAPE '\' OR phone ILIKE ? ESCAPE '\'
 ORDER BY code LIMIT ? OFFSET ?;

-- overlap pre-check (the exclusion constraint is the backstop)
SELECT code FROM leases
 WHERE asset_id = ? AND status <> 'Closed' AND id <> ?
   AND daterange(start_date, end_date, '[]') && daterange(?, ?, '[]');

-- closure blocker
SELECT count(*) FROM billing_records
 WHERE lease_id = ? AND status <> 'Cancelled'
   AND (status = 'Draft' OR amount IS NULL OR billing_date IS NULL);

-- expected amount and daily jobs
SELECT fn_expected_billing(?, ?, ?);
SELECT fn_refresh_lease_statuses(?);
SELECT fn_generate_lease_notifications(?);

-- audit row
INSERT INTO audit_logs (user_id, user_name, role_name, action, entity_type, entity_id,
                        entity_code, old_values, new_values, reason, ip_address)
VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?::inet);
```

**Database error to user message** (translated in DAOImpl)

| Constraint or trigger | Message shown |
| --- | --- |
| `uq_users_email` | A user with this email already exists. |
| `ux_customers_name_email` | A customer with this name and email already exists. |
| `uq_assets_serial` | An asset with this serial number already exists. |
| `ex_leases_no_overlap` | This asset already has a lease that overlaps these dates. |
| `ex_billing_no_overlap` | A billing record already covers part of this period for this lease. |
| `trg_billing_validate`, `trg_charge_lease_open`, `trg_customer_deactivation` | The trigger's own message, shown as written |
| `ck_billing_complete` | Amount and billing date are required before this status. |
| `ck_billing_cancel_reason` | A reason is required to cancel a billing record. |
| `uq_documents_version` | The version already exists; the upload retries with the next number once. |
| Any other `23503`, `23514` | The referenced record is missing or a value is outside the allowed range; details go to `logs/app.log`. |

## 9. Console conventions

Every screen follows the same rules so a user never has to relearn the interface.

- **Menus:** numbered options, `0` goes back or logs out. Only entries the role may use appear.
- **Prompts:** `Label [default]:`. Dates are typed as `yyyy-MM-dd`. Typing `/cancel` at any prompt abandons the action and returns to the menu.
- **Validation:** Console collects all fields, calls `validate()` on the BO, prints every message at once, then asks again only for the fields that failed.
- **Confirmations:** `y/n` prompts before deactivating a user or customer, closing a lease, cancelling or correcting a billing record.
- **Messages:** `[OK]`, `[ERROR]` and `[WARN]` prefixes, plain text only. Database and Java error details are never shown; they go to `logs/app.log`.
- **Tables:** fixed-width columns, long values cut with `...`, amounts with 2 decimals, dates in ISO form. Business codes (`CUS-0001`, `LSE-0001`) are shown and typed; internal ids are never shown.
- **Paging:** footer reads `Page 1 of 3 (27 records)  [N]ext [P]revious [Q]uit`. Empty results print `No records found.`
- **Passwords:** masked with `System.console().readPassword()`. When no real console exists (some IDEs) Console warns that input will be visible.
- **Encoding:** UTF-8 everywhere, locale-independent number and date formatting.

## 10. Build and run without Maven

The project needs JDK 17 or later and the PostgreSQL JDBC driver JAR, which the team places in `lib/`.

**Build and run**

```bash
# build.sh (build.bat uses ; instead of : and dir /s /b)
mkdir -p out
javac -d out -cp "lib/*" $(find src -name "*.java")

# run.sh
java -cp "out:lib/*" com.aero.Main
```

**Database setup**

1. Create an empty database, for example `createdb aero`.
2. Run `01_create_schema.sql`. The extensions need a user allowed to create them.
3. Run `sql/03_bootstrap_admin.sql`, which inserts the first Admin user with a password set by the team. The schema has no "must change password" flag, so the Admin changes it through the reset flow or User management.
4. Optionally run `02_seed_dummy_data.sql` for demo data (password `Demo@1234` for every demo user). It must not be loaded in production.
5. Give the application role a login: `alter role aero_app login password '...'`.

**`config/app.properties`**

```properties
db.url=jdbc:postgresql://localhost:5432/aero?currentSchema=aero,public
db.user=aero_app
db.password=
filestore.dir=filestore
export.dir=exports
outbox.dir=outbox
log.file=logs/app.log
```

The database password is read from this file or from the `AERO_DB_PASSWORD` environment variable, which wins if both are set.

## 11. Test plan

The seed script is the test fixture: it contains one case for each rule below, with dates relative to the day it is loaded. Tests run as a plain `main` class under `test/`, with no framework, and each case is also walked through the console by hand.

| # | Case | Seed data | Expected result |
| --- | --- | --- | --- |
| 1 | Login with the demo password | All 8 users, password `Demo@1234` | Seven log in; Karan Joshi (Inactive) is refused |
| 2 | Wrong password or unknown email | Any | The same generic message; Login Failed audit row |
| 3 | Admin deactivates own account | Anita Sharma | Refused |
| 4 | Duplicate customer, different letter case | Skyline Charters | Refused |
| 5 | Deactivate a customer with an open lease | Skyline (LSE-0001) | Refused |
| 6 | New lease overlapping an existing one | King Air 350 and LSE-0013 | Refused with the overlap message |
| 7 | Close a lease with incomplete billing | LSE-0007 and Draft BIL-0017 | Refused |
| 8 | Close a lease with only invoiced billing | LSE-0008 | Succeeds; asset Available |
| 9 | Close after Major Damage | LSE-0009 or a new lease | Asset becomes Under Maintenance |
| 10 | Billing variance shown | BIL-0005 | Variance +150.00 |
| 11 | Billing correction | BIL-0011, then a new correction | Existing correction listed; new one recalculates expected and variance |
| 12 | Cancel and re-bill the same period | BIL-0013 and BIL-0014 | Re-bill allowed because the first is Cancelled |
| 13 | Pending and incomplete billing | BIL-0008, BIL-0017 | Both flagged incomplete; BIL-0017 shows 45 days pending |
| 14 | Notifications and idempotent job | LSE-0005 (7 days), LSE-0006 (15 days), overdue leases | Alerts created once; second run creates none |
| 15 | Document versioning | LSE-0005 has v1 and v2 | Same file name uploaded again becomes v3 |
| 16 | Role boundaries | Finance user | No user or audit menu; a direct Service call is refused and audited |
| 17 | Audit is append-only | Any audit row | The app has no update or delete; the database rejects both |
| 18 | Field rules | New customer, asset, charge | Bad phone, future acquisition date, rate with 3 decimals are rejected |
| 19 | Reset token | New token, then an expired one | Single use; expired token refused after 30 minutes |
| 20 | Transaction rollback | Force the audit insert to fail | The business change is rolled back too |
| 21 | Paging and search | More than 10 customers | Pages of 10; partial, case-insensitive match; "No records found." |
| 22 | Known seed anomaly | LSE-0014 is Draft on an asset already Leased | Loads fine; creating the same by hand is refused by the Service |

## 12. Open items and decisions log

The first table is what the design assumes; the second is what still needs an owner.

**Decisions applied**

| # | Decision | Source |
| --- | --- | --- |
| D1 | BO is a domain object (state plus pure rules); Service holds database-dependent rules | Your clarification |
| D2 | No Maven; plain `javac` with the driver JAR in `lib/` | Your instruction |
| D3 | Exports are CSV | Agreed |
| D4 | Lease closure is blocked by a Draft billing record or one missing amount or date; Pending does not block | Agreed |
| D5 | Major Damage return → asset Under Maintenance; Good or Minor → Available | Agreed |
| D6 | Billing needs the lease Active, Due for Return, Overdue or Closed (database wins over US-24 wording) | Agreed |
| D7 | Cancel allowed from Draft or Pending; corrections on Draft, Pending, Invoiced | Agreed |
| D8 | One charge per type per lease; edits update in place only before billing starts; locked once billed | Refined to protect billing integrity |
| D9 | User status re-checked on every action; role fixed at login | Agreed |
| D10 | Failed login for an unknown email is audited with the typed email and role "Unknown" | Agreed |
| D11 | Password reset writes a simulated email to `outbox/` instead of printing the token | Added here, refines the earlier console-print idea |
| D12 | Leased is never set by hand; return date cannot be in the future; status refresh runs after lease create and update | Added here |
| D13 | `AERO_DB_PASSWORD` overrides the password in the properties file | Added here |

**Open items**

| # | Item | Why it matters |
| --- | --- | --- |
| O1 | The billing trigger rejects periods ending after the lease end date | Days an asset is held past an overdue lease cannot be billed; the leakage the platform should catch |
| O2 | Permission matrix in section 5 is a proposal | US-04 needs sign-off before go-live |
| O3 | Audit retention period undefined (US-31) | Needs a business value; partitioning is a later step |
| O4 | Audit `ip_address` has no source in a console app | Stored as the machine's address, or empty |
| O5 | Currency defaults to USD but customers and phone formats are Indian | Confirm the intended currency in `app_settings` |
| O6 | Notification channel is in-app only; email is still "to be confirmed" in US-20 | Console shows alerts after login |
| O7 | Seed lease LSE-0014 is Draft on an already Leased asset | Breaks the US-11 rule the app enforces; the database does not |
| O8 | The Executive Leadership stakeholder has no role | The four roles are fixed in US-02 |
| O9 | Approval and exception workflows are in the BRD scope but have no stories | Not modelled |
| O10 | First Admin has a team-set password and no forced change | The schema has no flag for it |
