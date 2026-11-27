# Aero Service Cost Optimization Platform – UI Prototype

A browser-based, interactive prototype for contract management, asset lease tracking, billing verification, and cost optimization dashboards. Covers all 32 User Stories (US-01 through US-32) from the BRD.

## Tech Stack & Architecture
- **Vanilla ES6 Modules, HTML5, CSS3** (No external frameworks, libraries, CDNs, or build tools). Works completely offline.
- **Persistence:** LocalStorage with key prefix `aero.v1`. Seed data loads automatically.
- **Role-Based Access Control:** Preconfigured demo roles (Admin, Operations, Finance, Business Manager).
- **Date Simulation:** Built-in date control in the header to simulate lease expiry, return due windows, and overdue alerts.

## Running the Prototype
Browsers require an HTTP server to load ES modules and HTML fragments.

### On Windows
Run `start.bat` or run:
```bash
python -m http.server 8000
```
Then navigate to `http://localhost:8000`.

### On macOS / Linux
Run `./start.sh` or run:
```bash
python3 -m http.server 8000
```
Then navigate to `http://localhost:8000`.

## Demo Accounts (Password for all accounts: `AeroDemo@2026!`)
- **Admin:** `admin@aero.local` (User administration, audit logs, system monitoring)
- **Operations:** `ops@aero.local` (Customers, assets, lease lifecycle, document upload)
- **Finance:** `finance@aero.local` (Lease charges, billing generation, correction, pending billing)
- **Business Manager:** `manager@aero.local` (Executive dashboards, utilization reports, notifications)

Use the Role dropdown in the header or the quick-login chips on the login screen to switch roles anytime.
