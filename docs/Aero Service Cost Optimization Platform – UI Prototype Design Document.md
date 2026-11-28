# Aero Service Cost Optimization Platform – UI Prototype Design Document

Version 1.0 · 27 November 2026 · Prepared by Team Aero for implementation by Antigravity Sources: BRD v0.2, User Stories US-01 to US-32 (133 points), One-Week UI Sprint Backlog

## 1. Purpose and Scope

This document is the single reference for building a clickable, browser-based UI prototype of the Aero Service Cost Optimization Platform. It covers all 32 user stories. The prototype demonstrates screens, validations, role-based access and cross-screen rules using seeded demo data. There is no backend.

**In scope:** every screen, form, list, dashboard and report in US-01 to US-32; client-side validation; role-based menus and route guards; demo persistence in the browser; simulated notifications, exports and uploads.

**Out of scope:** real authentication or server-side security, databases, email delivery, scheduled jobs, real file storage, malware scanning, account lockout, session timeout, and BRD areas without stories (expenses, budgets, vendor invoices, productivity, cost insights, approval workflows).

## 2. Technical Principles

| Topic | Decision |
| --- | --- |
| Stack | HTML5, CSS3 and vanilla JavaScript (ES modules). No frameworks, libraries, CDNs or build tools. Works offline. |
| Running | Python built-in server (`python -m http.server 8000`, or `python3`), then open http://localhost:8000. Needed because browsers block ES modules and fragment loading from file://. Provide README.md, start.bat (Windows) and start.sh (Mac/Linux). |
| Markup | All markup lives in .html files. Each screen is a fragment in views/. Reusable widgets (modal, toast, row actions, empty state) are `<template>` elements in views/\_templates.html. JavaScript never builds markup from strings. It uses the DOM API (createElement, textContent) or clones templates. The only allowed HTML injection is the router inserting a fetched fragment. |
| Styling | All CSS lives in css/ files. No inline style attributes. Dynamic widths for charts are set through CSS custom properties from JavaScript. |
| Persistence | localStorage with key prefix aero.v1. A Reset demo data action restores the seed. |
| Dates | Stored as ISO yyyy-mm-dd strings. Displayed as dd-MMM-yyyy. A single clock function returns 'today' and honours an optional demo-date override so overdue and alert behaviour can be demonstrated. |
| Currency | One configured currency (default USD), formatted with Intl.NumberFormat. |
| Browsers | Current Chrome, Edge, Firefox. Desktop first, usable down to 768 px width. |
| Accessibility | WCAG AA contrast, visible focus ring, labels bound to inputs, keyboard-operable modals with focus trap, aria-live toasts, status shown as text plus colour. |

## 3. Project Structure

```
aero-ui/
  index.html                 app shell: header, sidebar, #view-root
  README.md  start.bat  start.sh
  views/
    _templates.html          shared templates
    login.html  forgot-password.html  reset-password.html
    users.html  customers.html  assets.html
    leases.html  lease-form.html  lease-detail.html  overdue.html
    notifications.html
    charges.html  billing.html  billing-pending.html
    dashboard-operations.html  dashboard-finance.html  dashboard-management.html
    utilization.html  audit.html  monitoring.html
    access-denied.html  not-found.html
  css/
    tokens.css  base.css  layout.css  components.css  views.css  print.css
  js/
    main.js                  bootstrap
    core/      config.js  seed.js  store.js  audit.js  auth.js  permissions.js  router.js  clock.js
    services/  lease-service.js  billing-service.js  notification-service.js  metrics.js  monitor.js
    ui/        validator.js  form.js  table.js  modal.js  toast.js  badge.js  filters.js  charts.js  export.js  layout.js
    pages/     one .js file per view, same name as the view
```

## 4. Architecture

**Shell.** index.html holds the header, sidebar and an empty content area. Header: product name, current user and role, demo-role switcher, demo-date control, notification bell with unread count, logout. Sidebar: menu built from the route table, filtered by role. The shell is hidden on login, forgot-password and reset-password.

**Router.** Hash-based (#/customers, #/lease-detail?id=LSE-0003). Route table entry: path, view fragment, page module, allowed roles, page title, menu group and icon label. On navigation the router: (1) resolves the route, (2) checks permissions, (3) on failure shows access-denied and writes an Access Denied audit entry, (4) fetches and caches the fragment, (5) injects it into #view-root, (6) imports the page module and calls init(root, context), (7) calls the previous module's destroy() if present. Unknown paths show not-found.

**Page module contract.** init receives the view root, route parameters, current user and the services. Modules attach event listeners and render data using shared UI helpers. They never touch localStorage directly. All reads and writes go through store.js.

**Services.** Stateless modules holding business logic so every screen gives the same answers: lease-service (status derivation, duration, overlap), billing-service (expected amount, period checks, duplicates, status transitions), notification-service (alert generation), metrics (all dashboard and report figures), monitor (error and downtime capture).

**Reconciliation rule.** All dashboards and reports must obtain figures only from metrics.js, so Management dashboard numbers equal the Operations and Finance dashboards by construction (US-30).

## 5. Roles and Access

Roles: Admin, Operations, Finance, Business Manager (no Executive role). R = view, W = create/edit, – = no access. Default landing page: Admin → Users, Operations → Operations dashboard, Finance → Finance dashboard, Business Manager → Management dashboard.

| Screen | Admin | Operations | Finance | Business Manager |
| --- | --- | --- | --- | --- |
| Users | W | – | – | – |
| Customers | – | W | R | R |
| Assets | – | W | R | R |
| Leases (list, detail) | – | W (create, edit, close) | R | R |
| Overdue leases | – | R | R | R |
| Documents (in lease detail) | – | W (upload), R | R | R |
| Notifications | – | R | – | R |
| Lease charges | – | – | W | R |
| Billing records | – | – | W | R |
| Pending billing | – | – | W | R |
| Operations dashboard | – | R | – | R |
| Finance dashboard | – | – | R | R |
| Management dashboard | – | – | – | R |
| Utilization report | – | R | – | R |
| Audit history | R | – | – | – |
| System monitoring | R | – | – | – |

These assignments are working assumptions. They live in permissions.js as one table so they can be changed in one place. Menu items and action buttons the role cannot use are hidden. Direct navigation to a blocked route shows access-denied.

## 6. Data Model

IDs are system-generated with a prefix and zero-padded counter. All records carry createdAt, updatedAt and createdBy. No hard deletes anywhere.

| Entity | Fields |
| --- | --- |
| User (USR-) | name, email (unique), role, status (Active, Inactive), password (demo only) |
| Customer (CUS-) | name, contactPerson, email, phone, address, status (Active, Inactive) |
| Asset (AST-) | name, type (Aircraft, Engine, Avionics, Ground Equipment, Other), serialNumber (unique), acquisitionDate, status (Available, Leased, Under Maintenance, Retired) |
| Lease (LSE-) | customerId, assetId, startDate, endDate, status, ownerUserId, actualReturnDate, returnCondition (Good, Minor Damage, Major Damage), closedAt |
| LeaseStatusHistory | leaseId, fromStatus, toStatus, date, userId |
| Document (DOC-) | leaseId, fileName, docType (Contract, Amendment, Other), version, sizeBytes, mimeType, uploadedBy, uploadedAt |
| Charge (CHG-) | leaseId, chargeType (Base Lease Rate, Maintenance, Insurance, Other), rate, currency, frequency (Daily, Monthly), effectiveDate |
| Billing (BIL-) | leaseId, periodStart, periodEnd, amount, billingDate, status (Draft, Pending, Invoiced, Closed, Cancelled), expectedAmount, variance, cancellationReason |
| BillingStatusHistory | billingId, fromStatus, toStatus, date, userId, reason |
| BillingCorrection | billingId, reason, old values, new values, userId, date |
| Notification (NTF-) | leaseId, type (Upcoming-30, Upcoming-15, Upcoming-7, Overdue), eventDate, message, recipientRoles, readByUserIds, dedupeKey |
| AuditEntry (AUD-) | timestamp, userId, userName, role, action, entityType, entityId, oldValue, newValue, reason |
| ErrorLog | timestamp, module, severity (Info, Warning, Error, Critical), message |
| DowntimeEvent | start, end, durationMinutes, note |
| ResetToken | userId, token, expiresAt, used |

Audit entries are append-only: store.js exposes no update or delete for them.

## 7. Business Rules and Configuration

All rules live in config.js. Status names, roles and option lists are defined there once as constants and never typed elsewhere.

| Rule | Default |
| --- | --- |
| Password policy | Min 8 characters, with upper, lower, number and special character |
| Reset link | Single-use, expires 30 minutes after creation |
| Phone | 10 digits, or starts with + and a country code (7 to 15 digits total) |
| Customer duplicate | Same name plus email (case-insensitive) |
| Max lengths | Name 100, contact person 80, email 100, address 250, reason 250 |
| Document formats and size | PDF, DOCX, JPG, PNG; max 10 MB per file |
| Duration | Inclusive of end date (end minus start plus 1 day). Shown as days and as months plus days. Switchable to exclusive |
| Due for Return window | 30 days before end date |
| Alert days | 30, 15, 7 before end date; overdue alert daily until closed |
| Overdue | End date earlier than today and lease not Closed |
| Lease status flow | Draft → Active → Due for Return → Overdue; any of Active, Due for Return, Overdue → Closed. No other transitions |
| Billing status flow | Draft → Pending → Invoiced → Closed. Cancelled allowed from Draft, Pending or Invoiced with a reason. Closed and Cancelled are read-only |
| Expected amount | Daily charge: rate × days in period. Monthly charge: rate × (days ÷ 30). Summed over charges effective for the period. Rounded half-up to 2 decimals |
| Variance | Billed amount minus expected amount |
| Billing lease eligibility | Lease status Active, Due for Return, Overdue or Closed |
| Duplicate billing | Blocked when an existing non-cancelled record for the same lease overlaps the period |
| Closure with incomplete billing | Blocked when any billing record is Draft or lacks mandatory data; the message lists the records |
| Notifications | In-app only. Recipients: lease owner plus Business Manager role |
| Page size | 10 rows |
| Amount precision | Max 2 decimals; rate and amount must be greater than 0 |

## 8. Shared Components and Services

**store.js:** list, get, create, update, nextId, reset. Every create and update writes an audit entry (old and new values) in the same call, so no screen can forget auditing. Status changes also write the relevant history record.

**validator.js and form.js:** declarative rules per field (required, email, phone, maxLength, number, positive, maxDecimals, dateNotFuture, dateAfter, unique, oneOf, custom). On submit: inline error under each invalid field, error summary at the top, focus moved to the first error. Errors clear as the field is corrected. Mandatory fields marked with an asterisk.

**table.js:** column definitions, text search, sort, filters, pagination, row actions, and an empty state with a message such as 'No records found'. Cells are built with the DOM API.

**badge.js:** one colour map for every status in the system. **modal.js:** confirm and form dialogs with focus trap and Esc to close. **toast.js:** success, error, warning. **filters.js:** date-range control (from cannot be after to). **charts.js:** CSS bar, stacked bar and conic-gradient donut renderers with a legend and text values. **export.js:** CSV download (labelled Excel) and print-to-PDF through print.css. Both are simulated exports of the filtered data.

**auth.js:** demo login, session in sessionStorage, role switcher, logout, and logging of successful and failed logins. **clock.js:** today with demo-date override. **monitor.js:** captures window errors and unhandled rejections into the ErrorLog.

## 9. Design System

**Look:** clean enterprise style with a calm aviation-blue palette, generous whitespace, card-based dashboards.

| Token | Value |
| --- | --- |
| Primary | #0B3C5D |
| Primary hover | #082C45 |
| Accent | #1B8A9B |
| Background | #F4F6F8 |
| Surface | #FFFFFF |
| Border | #D5DCE3 |
| Text | #1B2733 |
| Muted text | #5B6B7A |
| Success | #1E7B4B |
| Warning | #B26A00 |
| Danger | #B3261E |
| Info | #1F5FA8 |

Typography: system UI font stack; base 14 px, headings 20 and 16 px, line height 1.5. Spacing scale 4, 8, 12, 16, 24, 32 px. Radius 8 px. Layout: header 56 px, sidebar 240 px (collapses to a toggled drawer under 900 px), content max width 1280 px.

**Status colours (badge text always shown):**

| Entity | Status → colour |
| --- | --- |
| Lease | Draft grey, Active green, Due for Return amber, Overdue red, Closed slate |
| Billing | Draft grey, Pending amber, Invoiced blue, Closed green, Cancelled red |
| Asset | Available green, Leased blue, Under Maintenance amber, Retired grey |
| User, Customer | Active green, Inactive grey |

**Patterns:** page header with title, optional breadcrumb and primary action; filter bar above tables; forms in two columns on desktop, one on narrow screens; destructive actions need a confirmation modal; read-only fields have a muted background; loading state for dashboards is a skeleton card.

## 10. Screen Specifications

**Login (US-01)** · public. Email and password required; password masked with a show toggle. Any failure shows one generic message. Inactive users are refused with the same message. Success lands on the role home page. Both outcomes are audit-logged. Demo-account chips autofill each role's credentials. Link to Forgot password.

**Forgot and Reset password (US-05)** · public. Forgot: email required; the response is always the same message. If the email is registered, a simulated mail panel shows the reset link (demo only). Reset: new password and confirm, with a live checklist of the policy. Token must be unused and under 30 minutes old; otherwise an 'expired or invalid' message. Both events are audited.

**Users (US-02, US-03)** · Admin. Table with name, email, role, status, actions. Create and edit in a modal: name, email, role dropdown (Admin, Operations, Finance, Business Manager) all required; email format and uniqueness. Deactivate needs a confirmation. The Admin cannot deactivate their own account (button disabled with an explanation). Inactive users lose access at once; history stays. Role changes apply from the next login. All changes are audited with old and new values.

**Customers (US-06, US-07, US-08)** · Operations (edit); Finance and Business Manager (view). Search box matches name, ID, email or phone, partial and case-insensitive; paginated; 'No records found'. Create and edit form with all mandatory fields, formats, lengths and the duplicate check. New customers default to Active. Deactivate is blocked while the customer has a non-closed lease, with a warning naming the lease. Inactive customers do not appear when selecting a customer for a new lease.

**Assets (US-09, US-10)** · Operations (edit); others view. Search by ID, name, type, serial or status, plus a status filter. Create and edit form: name, type, serial (unique), acquisition date (not in the future), status. New assets default to Available. Leased is system-managed. Manual change to Available or Retired is blocked while an active lease exists. Serial number is locked once the asset has any lease.

**Lease list (US-12, US-17)** · Operations, Finance, Business Manager. Search by lease ID, customer, asset, status and a start or end date range. Status badges and a status filter. Paginated. Row opens the detail view. Operations sees a New Lease action.

**Lease form (US-11, US-13, US-16)** · Operations. Create: customer (Active only), asset (Available only), start and end dates. End must be after start; the asset must have no overlapping lease for the period. A read-only duration field updates live and stays blank if either date is invalid. New leases start as Draft. An Activate action (also automatic when the start date arrives) sets Active and the asset to Leased. Edit: closed leases are read-only. Changing dates reruns date and overlap checks. A change reason is mandatory. Customer and asset are locked once billing exists. Old and new values are audited.

**Lease detail (US-12, US-15, US-16, US-19)** · tabs: Summary, Documents, Charges and Billing, History. Summary shows customer, asset, dates, duration, status, owner and a billing summary (count by status, total billed, total expected). Documents tab lists type, version, uploader and date, with Preview and Download for authorised roles; each download is audit-logged. Operations has an Upload button. History shows status changes. A Close Lease action (Operations) opens a form: actual return date and return condition required; return date cannot be before the start date; confirmation required; blocked with a message if billing is incomplete. On closure the lease becomes Closed and the asset Available.

**Document upload (US-14)** · modal on Lease detail. Lease preselected. Document type required (Contract, Amendment, Other). File checked for allowed format and the 10 MB limit. A file name already on the lease creates the next version rather than overwriting. Only metadata is stored.

**Overdue leases (US-18)** · table of customer, asset, end date, days overdue; sortable by any column and filterable by customer and asset type. Leases leave the list when closed.

**Notifications (US-20)** · bell with unread count and a full page. Each notification shows lease, type, event date and message, with read or unread state and a Mark as read action (plus mark all). Generated on app load and when the demo date changes: alerts at 30, 15 and 7 days before the end date, and daily when overdue. One alert per lease, type and day (dedupe key). Alerts stop when the lease closes.

**Lease charges (US-22, US-23)** · Finance edits. Select a lease to see its charges and an expected-amount panel. Charge form: lease, charge type, rate, currency, frequency, effective date, all required. Rate above 0 with at most 2 decimals; lease must not be closed; effective date not before the lease start and not on/before already billed periods. Existing charges are locked (read-only) once any billing record exists for the lease. Expected amount is read-only, shown to 2 decimals, recalculates when rate or duration changes, and shows a clear message when a rate or date is missing.

**Billing records (US-24, US-25, US-26)** · Finance edits. List with filters by lease, customer, status and period. Create form: lease (eligible statuses only), period start and end within the lease dates, amount above 0, billing date. The expected amount and variance are shown live. Duplicate or overlapping periods are blocked. New records are Draft. Status controls show only valid forward moves; Cancel asks for a reason. Closed and Cancelled records are read-only. A Correct action opens a form with the current values, mandatory reason, same validations, and a side-by-side old versus new display with the recalculated variance. Every correction is stored and audited.

**Pending and incomplete billing (US-27)** · Finance edits; Business Manager views. Shows records in Draft or Pending, or with missing mandatory data (marked by an indicator). Filters: lease, customer, period, status. Ageing column shows days pending. Sortable and exportable.

**Operations dashboard (US-28)** · cards: Active leases, Due for Return, Overdue; donut of assets by status. Date and status filters. Each widget drills down to the filtered list. Loads within 5 seconds.

**Finance dashboard (US-29)** · billing count and amount by status (bars), pending amount, expected versus billed, corrections count. Period filter. Drill-down to billing lists. Amounts in the configured currency.

**Management dashboard (US-30)** · lease summary, asset utilization, overdue returns, billing summary. Filters: period, asset type, customer. A Print and Export control. Totals must equal the Operations and Finance dashboards for the same filters.

**Utilization report (US-21)** · filters: date range (required), asset type, status. Table of asset, type, leased days, available days, utilization %. Utilization = leased days ÷ available days in the range. 'No data' state. Export to Excel (CSV) and PDF (print).

**Audit history (US-31)** · Admin only. Table of timestamp, user, action, entity, old value, new value. Filters: user, entity, action, date range. Read-only; no edit or delete controls. Export to CSV. A note shows that the retention period is to be defined.

**System monitoring (US-32)** · Admin only. Error log (timestamp, module, severity), downtime events (start, end, duration), availability % for a chosen period (1 minus downtime ÷ period). Filters: date and severity. Empty states for each panel.

**Access denied and Not found** · clear message and a button to return to the role home page.

## 11. Cross-Screen Rules

- A customer can be Inactive only if no non-closed lease references them.
- An asset is Leased exactly while a lease for it is Active, Due for Return or Overdue.
- Closing a lease sets its asset to Available.
- No two non-closed leases of one asset may overlap in dates.
- Customer and asset on a lease are locked once any billing exists.
- Charges cannot be added to or modified on closed leases.
- Existing charge rates are locked and cannot be edited once any billing record exists for the lease; new charges must have an effective date after the latest billed period.
- Billing periods must sit inside the lease period and must not overlap another active billing record on the same lease.
- Every create, update, status change, login, download and access-denied event creates an audit entry.
- Lease status is derived from dates and events each time data loads or the demo date changes, simulating the daily job; each change writes status history.

## 12. Seed Data

Provide enough data to show every state without creating anything:

- **Users (8):** two per role, one Inactive user. Shared demo password that meets the policy, listed in the README.
- **Customers (8):** one Inactive, one with an active lease (to show the deactivation block).
- **Assets (12):** all four statuses; at least two types of each major kind.
- **Leases (14):** across Draft, Active, Due for Return (end within 30 days), Overdue (at least three, different days overdue), and Closed; one asset with a past lease and a future Draft to test overlaps; one lease ending exactly 7 days from the default demo date.
- **Documents:** 2 to 3 documents on several leases, one with two versions.
- **Charges:** on all non-Draft leases, mixing Daily and Monthly.
- **Billing (20):** every status; one with variance; one corrected; one Draft older than 30 days; one lease whose Draft billing blocks closure.
- **Audit:** 30 or more sample entries over several weeks.
- **Monitoring:** about 15 error logs across severities and 3 downtime events.
- **Notifications:** generated from the seed leases at start-up.

## 13. Traceability

| Story | View | Story | View |
| --- | --- | --- | --- |
| US-01 | login | US-17 | leases, lease-detail |
| US-02, 03 | users | US-18 | overdue |
| US-04 | router, permissions, access-denied | US-19 | lease-detail (close) |
| US-05 | forgot-password, reset-password | US-20 | notifications |
| US-06, 07, 08 | customers | US-21 | utilization |
| US-09, 10 | assets | US-22, 23 | charges |
| US-11 | lease-form | US-24, 25, 26 | billing |
| US-12 | leases, lease-detail | US-27 | billing-pending |
| US-13 | lease-form | US-28, 29, 30 | dashboards |
| US-14, 15 | lease-detail (documents) | US-31 | audit |
| US-16 | lease-form, lease-detail | US-32 | monitoring |

## 14. Simulated or Not Included

- **Simulated:** emails (shown as an on-screen panel), the daily status job (runs on load), file upload (metadata only), Excel export (CSV), PDF export (browser print), server-side access denial (client-side route guard only).
- **Not included:** real security, concurrency, data from other systems, account lockout, session timeout, password history, last-admin protection, malware scanning, retention enforcement.
- Demo passwords and data in browser storage are for demonstration only.

## 15. Delivery Phases and Acceptance

| Phase | Content |
| --- | --- |
| 1 | Core files, design system, shell, router, permissions, login, reset password, users, access-denied (US-01 to 05) |
| 2 | Customers and assets (US-06 to 10) |
| 3 | Leases, documents, status, overdue, closure, notifications (US-11 to 20) |
| 4 | Charges and billing (US-22 to 27) |
| 5 | Dashboards, utilization report, audit, monitoring (US-21, 28 to 32) |

**Definition of done for every screen:** matches the acceptance criteria of its story; every validation shows an inline message; empty, error and read-only states exist; hidden for roles without access; changes produce audit entries; no console errors; keyboard-usable; dashboards load in 5 seconds or less.

**Key demo scenarios to verify:**

1. Invalid and deactivated logins show the same generic message.
2. Operations cannot open Users; a direct URL shows access-denied and is audited.
3. A customer with an active lease cannot be deactivated.
4. An overlapping lease is rejected; a valid one makes the asset Leased once Active.
5. Moving the demo date forward produces Due for Return, Overdue and notification alerts without duplicates.
6. Closing a lease with a Draft billing record is blocked; after fixing it, closure frees the asset.
7. A duplicate billing period is rejected; a correction shows old and new values and the variance.
8. Finance and Management dashboards show identical totals for the same period.
9. Audit history shows each of the above actions and has no edit or delete controls.

## 16. Decisions Needing Confirmation and Coding Conventions

**Defaults chosen where the stories left a question open (change in config.js if needed):** overdue definition; inclusive duration; monthly billing as days ÷ 30; closure blocked by incomplete billing; in-app notification channel only; audit retention not enforced; role assignments in section 5; default currency USD.

**Coding conventions for Antigravity:**

- ES modules only; no globals; one responsibility per file; file names in kebab-case.
- Constants for statuses, roles and option lists come from config.js. No string literals for these elsewhere.
- Never write markup in JavaScript strings; use fragments and templates.
- Business logic belongs in services, not in page modules; page modules only wire UI to services.
- All data access goes through store.js, and all audit writes go through audit.js.
- Short comments explaining intent, and a one-line header comment per file naming the user stories it implements.
- Keep each page module focused. Share code through ui/ helpers rather than copying it.
- Deliver in the phase order above, with the app runnable after every phase.
