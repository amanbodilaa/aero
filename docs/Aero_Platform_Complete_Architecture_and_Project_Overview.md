# Aero Service Cost Optimization Platform (Aero JDBC Console)
## Complete Technical Architecture & System Overview

---

### Executive Summary

The **Aero Service Cost Optimization Platform** is an enterprise-grade Java JDBC Console Application engineered to govern, track, and optimize the lifecycle and cost economics of high-value aerospace assets—specifically **Commercial Aircraft**, **Jet Engines**, and **Auxiliary Power Units (APUs)**.

In aviation asset management, airlines and lessors face significant operational and financial risks:
1. **Unmonitored Utilization & Cost Leakage:** Failure to track operational flight hours (`FH`) and flight cycles (`FC`) causes unbilled maintenance reserves and inaccurate rate adjustments.
2. **Lease Lifecycle Complexities:** Premature returns, improper condition assessments, and penalty miscalculations lead to costly disputes.
3. **Billing Discrepancies:** Manual recurring billing introduces revenue loss and delays in dispute resolution.
4. **Audit & Compliance Gaps:** Aviation authorities require immutable audit trails for every lease change, condition assessment, document upload, and financial adjustment.

**Aero JDBC Console** provides a high-reliability, zero-framework (pure Java 21 LTS + JDBC) solution backed by a robust PostgreSQL 16+ relational schema, implementing deterministic state transitions, automated background jobs, and a strict 6-layer architecture.

---

## 1. System Architecture & Design Philosophy

The application enforces a **Strict 6-Layer Architecture** with zero cyclic dependencies. Business logic is strictly kept out of UI and database access code.

```mermaid
flowchart TD
    subgraph UI_Layer ["Presentation Layer"]
        Console["Console UI (ANSI Menus & Forms)"]
        IO["ConsoleIO / TablePrinter"]
    end

    subgraph BO_Layer ["Business Object (BO) Validation Layer"]
        BO["Business Objects (UserBO, LeaseBO, BillingBO, etc.)"]
        Val["Validation & Domain Invariants"]
    end

    subgraph Service_Layer ["Service Orchestration & Security"]
        Service["Services (AuthService, LeaseService, BillingService, etc.)"]
        AuthZ["Role-Based Access Control (RBAC)"]
        Tx["Transaction Management (commit/rollback)"]
        Audit["Audit Log Trail"]
    end

    subgraph DAO_Layer ["Data Access Layer (DAO Interfaces & Impl)"]
        DAO["DAO Interfaces"]
        DAOImpl["DAO Implementations (PreparedStatement, Safe Mappings)"]
    end

    subgraph DB_Layer ["Database Layer"]
        PG[("PostgreSQL 16+ (Schema: aero)")]
    end

    Console --> IO
    IO --> BO
    BO --> Service
    Service --> AuthZ
    Service --> Tx
    Service --> Audit
    Service --> DAO
    DAO --> DAOImpl
    DAOImpl --> PG
```

### Layer Responsibilities

| Layer | Package | Core Responsibilities |
|---|---|---|
| **1. Presentation** | `com.aero.console` | Reads input (`ConsoleIO`), formats tabulations (`TablePrinter`), presents ANSI colored menus, handles session display. Never touches DAOs directly. |
| **2. Business Objects (BO)** | `com.aero.bo` | Validates input formats, positive monetary values, non-empty constraints, valid email/phone formats, dates consistency (e.g., `startDate < endDate`). Converts between raw UI strings and POJOs. |
| **3. Service** | `com.aero.service` | Enforces Role-Based Access Control (`Session.requirePermission()`), manages multi-table atomic transactions (`TransactionManager`), evaluates complex business state machines, and generates immutable audit records. |
| **4. Data Access (DAO)** | `com.aero.dao`, `com.aero.dao.impl` | Pure SQL mapping via `PreparedStatement`. Handles pagination, filtering, joins, and SQL error translation (`SqlErrorHandler`). No business logic or permission checks here. |
| **5. Domain Entities (POJO)** | `com.aero.pojo` | Lightweight, mutable Java records/POJOs mirroring database tables and relational read models (e.g. `LeaseOverviewPOJO`, `PendingBillingPOJO`). |
| **6. Utilities & Infrastructure** | `com.aero.util` | Thread-safe DB Connection pooling (`DbConnection`), CSV export (`CsvWriter`), document file store (`FileStore`), password policy hashing (`PasswordPolicy`), JSON builder (`JsonLite`). |

---

## 2. Core Business Domains

### A. Asset Management
- **Asset Types:** Aircraft (`AIRCRAFT`), Engines (`ENGINE`), Auxiliary Power Units (`APU`).
- **Lifecycle Statuses:** `AVAILABLE` $\rightarrow$ `ON_LEASE` $\rightarrow$ `MAINTENANCE` $\rightarrow$ `RETIRED`.
- **Utilization Metrics:** Continuously tracks accumulated Flight Hours (`total_hours`), Flight Cycles (`total_cycles`), daily utilization limits, and scheduled overhaul dates.
- **Invariants:** An asset cannot be leased if it is in `MAINTENANCE` or `RETIRED`. Assets transition to `ON_LEASE` upon lease activation and revert to `AVAILABLE` upon return inspection approval.

### B. Lease Lifecycle & State Engine
Leases transition strictly through deterministic status gates:

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Create Lease
    DRAFT --> PENDING_APPROVAL : Submit for Review
    PENDING_APPROVAL --> DRAFT : Reject with Remarks
    PENDING_APPROVAL --> ACTIVE : Approve (Asset marked ON_LEASE)
    ACTIVE --> SUSPENDED : Breach / Non-Payment
    SUSPENDED --> ACTIVE : Remedy / Reactivation
    ACTIVE --> TERMINATED : Early Termination
    ACTIVE --> EXPIRED : End Date Reached
    TERMINATED --> RETURNED : Asset Inspection & Acceptance
    EXPIRED --> RETURNED : Asset Inspection & Acceptance
    RETURNED --> [*]
```

- **Return Condition Rating:** Assets returned undergo physical inspection and are graded:
  - `EXCELLENT`: Zero wear penalty.
  - `GOOD`: Standard return.
  - `FAIR`: Assesses light refurbishment penalty.
  - `POOR` / `SCRAP`: Assesses significant return penalties and mandates maintenance lock.

### C. Charge Structures & Billing Engine
- **Charge Types:**
  - `BASE_RENT`: Recurring fixed charge (Monthly, Quarterly, Annual).
  - `HOURLY_UTILIZATION`: Variable charge per Flight Hour exceeding monthly allowance.
  - `CYCLE_CHARGE`: Variable charge per Flight Cycle.
  - `MAINTENANCE_RESERVE`: Accrual fund for future overhauls.
  - `PENALTY` / `TAX` / `INSURANCE`: Incidental and compliance charges.
- **Billing Automation (`JobService`):**
  - Evaluates active leases on schedule.
  - Calculates prorated base rent and calculates utilization overage charges.
  - Generates billing records in `PENDING` state with unique invoice numbers (`INV-YYYY-XXXXX`).
  - Automatically flags overdue invoices past their payment due date (`OVERDUE`).
- **Corrections & Adjustments:**
  - Approved/Paid billings cannot be deleted. Any billing error is rectified through a formal `BillingCorrection` entity with reason codes, credit/debit adjustments, and manager approval.

### D. User Management & RBAC Security

The application uses fine-grained permissions attached to 4 standard roles:

| Role | Primary Responsibilities | Permissions Included |
|---|---|---|
| **`ADMIN`** | System config, user provisioning, global auditing | All permissions (`USER_VIEW`, `USER_MANAGE`, `CONFIG_MANAGE`, `AUDIT_VIEW`, etc.) |
| **`FINANCE`** | Billing, invoice corrections, payment processing, rate setting | `BILLING_VIEW`, `BILLING_GENERATE`, `BILLING_APPROVE`, `CHARGE_VIEW`, `CHARGE_MANAGE`, `REPORT_FINANCIAL` |
| **`OPS` (Operations)** | Fleet tracking, asset maintenance, flight logs, condition grading | `ASSET_VIEW`, `ASSET_MANAGE`, `LEASE_VIEW`, `LEASE_MANAGE`, `DOC_VIEW`, `DOC_MANAGE` |
| **`AUDITOR`** | Read-only compliance review, regulatory reports, system logs | `USER_VIEW`, `CUSTOMER_VIEW`, `ASSET_VIEW`, `LEASE_VIEW`, `BILLING_VIEW`, `AUDIT_VIEW`, `REPORT_FINANCIAL` |

---

## 3. Database Architecture (PostgreSQL)

The database schema is encapsulated in schema `aero` with 16 normalized relational tables and performance indexes:

```mermaid
erDiagram
    users ||--o{ user_roles : "has"
    roles ||--o{ user_roles : "assigned"
    customers ||--o{ leases : "contracts"
    assets ||--o{ leases : "leased_under"
    leases ||--o{ lease_status_history : "tracks"
    leases ||--o{ lease_documents : "contains"
    leases ||--o{ lease_charges : "governed_by"
    leases ||--o{ billing_records : "generates"
    billing_records ||--o{ billing_status_history : "logs"
    billing_records ||--o{ billing_corrections : "adjusted_by"
    users ||--o{ audit_logs : "performed_by"
    users ||--o{ notifications : "receives"
```

### Table Breakdown
1. **`users` & `roles` & `user_roles`**: BCrypt-compatible hashed credentials, failed login counters, account locks, and role mapping.
2. **`customers`**: Airlines and charter operators with credit limits, country codes, and status (`ACTIVE`, `INACTIVE`, `BLACKLISTED`).
3. **`assets`**: Aircraft, engines, APUs, registration serial numbers, flight hours/cycles, and operational statuses.
4. **`leases`**: Master contract header recording customer, asset, start/end dates, monthly base rent, deposit, return condition, and payment terms.
5. **`lease_charges`**: Rate matrix defining base, hourly, cycle, and maintenance reserve rates for each lease.
6. **`lease_documents`**: File metadata (agreements, insurance certs, inspection reports) with SHA-256 integrity checksums.
7. **`billing_records`**: Invoices with subtotal, tax, penalty, discount, total due, and statuses (`DRAFT`, `PENDING`, `APPROVED`, `PAID`, `DISPUTED`, `CANCELLED`, `OVERDUE`).
8. **`billing_corrections`**: Audit-tracked invoice adjustments with delta amounts and approval trails.
9. **`audit_logs`**: Immutable compliance record (`entity_name`, `entity_id`, `action`, `old_values`, `new_values`, `user_id`, `timestamp`).
10. **`notifications`**: User alert queue for overdue invoices, pending lease approvals, and maintenance milestones.

---

## 4. Key Workflows & Operational Sequences

### End-to-End Lease Contracting & Return
```mermaid
sequenceDiagram
    autonumber
    actor Ops as Operations Manager
    actor Fin as Finance Officer
    participant App as Aero Platform
    participant DB as PostgreSQL

    Ops->>App: Draft New Lease (Customer, Asset, Dates)
    App->>DB: Check Asset Status == AVAILABLE
    App->>DB: Insert Lease (Status: DRAFT)
    Ops->>App: Add Base Rent, Hourly Overage & Maintenance Charges
    Ops->>App: Upload Signed PDF Contract
    Ops->>App: Submit Lease for Approval (Status: PENDING_APPROVAL)
    Fin->>App: Review Lease Terms & Deposit
    Fin->>App: Approve Lease
    App->>DB: Update Lease (Status: ACTIVE)
    App->>DB: Update Asset (Status: ON_LEASE)
    Note over App,DB: Monthly Billing Cycle Runs
    App->>DB: Calculate Base + Utilization -> Generate Invoice
    Fin->>App: Mark Invoice PAID
    Note over Ops,App: End of Lease Term
    Ops->>App: Record Return Inspection (Condition: GOOD, Final Hours/Cycles)
    App->>DB: Update Lease (Status: RETURNED)
    App->>DB: Revert Asset (Status: AVAILABLE)
```

---

## 5. Project Directory & Artifact Layout

```text
aero-jdbc-console/
├── config/
│   └── app.properties                 # PostgreSQL connection & pool settings
├── lib/
│   ├── postgresql-42.7.4.jar          # Official PostgreSQL JDBC Driver
│   └── junit-platform-console-standalone-1.10.2.jar # JUnit 5 Console Runner
├── sql/
│   ├── 01_create_schema.sql           # DDL: Tables, Enums, Constraints, Indexes
│   ├── 02_seed_dummy_data.sql         # DML: Airlines, Aircraft, Leases, Users
│   └── 03_bootstrap_admin.sql         # Seed: Initial System Administrator
├── src/
│   └── com/aero/
│       ├── Main.java                  # Application Bootstrap & CLI Entry Point
│       ├── bo/                        # 11 Validation & Business Objects
│       ├── console/                   # 13 CLI Menus, Forms & Ansi Formatters
│       ├── dao/ & dao/impl/           # 16 DAO Interfaces & JDBC Implementations
│       ├── enums/                     # 13 Business Domain Enums & RBAC Matrix
│       ├── exception/                 # Typed Aero Exception Hierarchy
│       ├── pojo/                      # 17 Data & Query Read Models
│       ├── service/                   # 11 Service Orchestrators & Transaction Logic
│       └── util/                      # DB Pools, File Store, Security, CSV, JSON
├── test/
│   └── com/aero/test/
│       ├── bo/                        # Unit tests for Domain Validation Objects
│       ├── enums/                     # Unit tests for Enums & State Matrix
│       ├── util/                      # Unit tests for Parsers, Policies & Formats
│       └── ...                        # Service and Integration Test Suites
├── build.bat / build.sh               # Compiles pure Java src/ into out/
├── run.bat / run.sh                   # Runs application com.aero.Main
└── test.bat / test.sh                 # Compiles test/ and runs JUnit 5 runner
```

---

## 6. How to Build, Run, and Verify

### Prerequisites
- **JDK 21 LTS** or newer (`java -version`, `javac -version`).
- **PostgreSQL 16+** service running on `localhost:5432` with database `aero`.

### 1. Database Initialization
```bash
# Connect as postgres superuser and run initialization scripts
psql -U postgres -d postgres -c "CREATE DATABASE aero;"
psql -U postgres -d aero -f sql/01_create_schema.sql
psql -U postgres -d aero -f sql/02_seed_dummy_data.sql
```

### 2. Compile Application
```cmd
build.bat
```
*(Compiles all source files into the `out/` directory with zero compiler warnings).*

### 3. Run Application
```cmd
run.bat
```
*Login with default seeded credentials:*
- **Administrator:** `admin` / `Admin@123`
- **Finance Officer:** `finance_user` / `Finance@123`
- **Operations Manager:** `ops_user` / `Ops@1234`
- **Auditor:** `auditor_user` / `Audit@123`

### 4. Run Automated Test Suite
```cmd
test.bat
```
Executes **130+ comprehensive JUnit 5 tests** validating:
- Strict field validations (Email, Phone, Registration formats).
- Non-negative financial calculations and proration math.
- Date logic (start before end date, non-overlapping periods).
- State transition rules and permission enforcement.
- CSV export formatting and JSON serialization.

---

## 7. Key Engineering Highlights & Best Practices

1. **Zero External Framework Overhead:** Built strictly with standard Java SE and JDBC. Fast startup (< 300ms) with low memory footprint.
2. **Defensive SQL Security:** 100% of queries leverage parameterized `PreparedStatement` calls, eliminating SQL injection vectors.
3. **Automated Audit Logging:** High-consequence mutations (lease status changes, billing adjustments, user provisioning) trigger automated, structured JSON audit logs recording before-and-after states.
4. **Resilient Transaction Boundaries:** Multi-record workflows (e.g., generating billing records + recording billing history + auditing) execute within controlled `try-catch-rollback` blocks using `TransactionManager`.
5. **Rich CLI User Experience:** Features clean tabular formatting, pagination for large record sets, colored status indicators, and clear validation feedback.
