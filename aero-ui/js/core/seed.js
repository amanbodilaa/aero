/**
 * seed.js - Seed data loader covering all states and edge cases
 * User Stories: US-01 to US-32
 */
import { CONFIG } from './config.js';
import { Store } from './store.js';

export function initializeSeedData(force = false) {
  const seededKey = CONFIG.STORAGE_PREFIX + 'seeded';
  if (!force && localStorage.getItem(seededKey) === 'true') {
    return;
  }

  Store.reset();

  // 1. Users (US-01, US-02, US-03)
  const users = [
    { id: 'USR-0001', name: 'System Admin', email: 'admin@aero.local', role: CONFIG.ROLES.ADMIN, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0002', name: 'Backup Admin', email: 'admin2@aero.local', role: CONFIG.ROLES.ADMIN, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0003', name: 'David Ops', email: 'ops@aero.local', role: CONFIG.ROLES.OPERATIONS, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0004', name: 'Sarah Flight', email: 'ops2@aero.local', role: CONFIG.ROLES.OPERATIONS, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0005', name: 'Frank Finance', email: 'finance@aero.local', role: CONFIG.ROLES.FINANCE, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0006', name: 'Fiona Billing', email: 'finance2@aero.local', role: CONFIG.ROLES.FINANCE, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0007', name: 'Marcus Manager', email: 'manager@aero.local', role: CONFIG.ROLES.BUSINESS_MANAGER, status: CONFIG.USER_STATUS.ACTIVE, password: 'AeroDemo@2026!' },
    { id: 'USR-0008', name: 'Inactive User', email: 'inactive@aero.local', role: CONFIG.ROLES.OPERATIONS, status: CONFIG.USER_STATUS.INACTIVE, password: 'AeroDemo@2026!' }
  ];
  Store.saveRaw('users', users);

  // 2. Customers (US-06, US-07, US-08)
  const customers = [
    { id: 'CUS-0001', name: 'Delta Horizon Airlines', contactPerson: 'Robert Hayes', email: 'robert@deltahorizon.com', phone: '+14155552671', address: '100 Gateway Blvd, San Francisco, CA', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0002', name: 'Global Express Cargo', contactPerson: 'Elena Rostova', email: 'elena@globalexpress.com', phone: '+13125559812', address: '45 Cargo Terminal Way, Chicago, IL', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0003', name: 'SkyRoute Regional', contactPerson: 'James Peterson', email: 'jpeterson@skyroute.net', phone: '+12065551134', address: '88 Flight Line Rd, Seattle, WA', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0004', name: 'AeroWest Charter', contactPerson: 'Monica Bell', email: 'mbell@aerowest.com', phone: '+17025554490', address: '302 Jetway Dr, Las Vegas, NV', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0005', name: 'Pacific Wings Transport', contactPerson: 'Kenji Sato', email: 'kenji@pacificwings.com', phone: '+18085557766', address: '12 Harbor Airport Rd, Honolulu, HI', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0006', name: 'Apex Aviation Services', contactPerson: 'Claire Dunphy', email: 'claire@apexaviation.com', phone: '+12145558832', address: '500 Skyway Blvd, Dallas, TX', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0007', name: 'Nordic TransAir', contactPerson: 'Lars Lindholm', email: 'lars@nordictrans.com', phone: '+16175550091', address: '77 Terminal Loop, Boston, MA', status: CONFIG.CUSTOMER_STATUS.ACTIVE },
    { id: 'CUS-0008', name: 'Legacy Airways (Inactive)', contactPerson: 'Thomas Vance', email: 'tvance@legacyair.com', phone: '+13055556621', address: '99 Old Runway Rd, Miami, FL', status: CONFIG.CUSTOMER_STATUS.INACTIVE }
  ];
  Store.saveRaw('customers', customers);

  // 3. Assets (US-09, US-10)
  const assets = [
    { id: 'AST-0001', name: 'Boeing 737-800', type: 'Aircraft', serialNumber: 'B737-800-4421', acquisitionDate: '2023-01-15', defaultRate: 45000, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.LEASED },
    { id: 'AST-0002', name: 'Airbus A320neo', type: 'Aircraft', serialNumber: 'A320N-9842', acquisitionDate: '2023-03-20', defaultRate: 52000, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.LEASED },
    { id: 'AST-0003', name: 'Boeing 777-300ER', type: 'Aircraft', serialNumber: 'B777-3ER-1102', acquisitionDate: '2022-08-10', defaultRate: 85000, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.LEASED },
    { id: 'AST-0004', name: 'Embraer E190', type: 'Aircraft', serialNumber: 'E190-7819', acquisitionDate: '2023-06-12', defaultRate: 38000, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.AVAILABLE },
    { id: 'AST-0005', name: 'CFM LEAP-1B Turbofan', type: 'Engine', serialNumber: 'ENG-LEAP-9031', acquisitionDate: '2023-02-18', defaultRate: 1200, defaultFrequency: 'Daily', status: CONFIG.ASSET_STATUS.LEASED },
    { id: 'AST-0006', name: 'Rolls-Royce Trent 1000', type: 'Engine', serialNumber: 'ENG-TRENT-4401', acquisitionDate: '2022-11-05', defaultRate: 1500, defaultFrequency: 'Daily', status: CONFIG.ASSET_STATUS.UNDER_MAINTENANCE },
    { id: 'AST-0007', name: 'Honeywell Primus Epic Avionics', type: 'Avionics', serialNumber: 'AV-PE-5509', acquisitionDate: '2023-04-10', defaultRate: 18000, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.LEASED },
    { id: 'AST-0008', name: 'Collins Aerospace Pro Line', type: 'Avionics', serialNumber: 'AV-CPL-2281', acquisitionDate: '2023-05-15', defaultRate: 14000, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.AVAILABLE },
    { id: 'AST-0009', name: 'TLD Aircraft Towbarless Tractor', type: 'Ground Equipment', serialNumber: 'GND-TLD-3392', acquisitionDate: '2022-09-01', defaultRate: 400, defaultFrequency: 'Daily', status: CONFIG.ASSET_STATUS.LEASED },
    { id: 'AST-0010', name: 'Hobart Ground Power Unit 90kVA', type: 'Ground Equipment', serialNumber: 'GND-HOB-1188', acquisitionDate: '2023-07-22', defaultRate: 350, defaultFrequency: 'Daily', status: CONFIG.ASSET_STATUS.AVAILABLE },
    { id: 'AST-0011', name: 'Auxiliary Power Unit APU-131', type: 'Other', serialNumber: 'OTH-APU-7721', acquisitionDate: '2021-12-01', defaultRate: 500, defaultFrequency: 'Daily', status: CONFIG.ASSET_STATUS.AVAILABLE },
    { id: 'AST-0012', name: 'Retired DC-9 Cargo Frame', type: 'Aircraft', serialNumber: 'DC9-RET-0012', acquisitionDate: '2015-04-10', defaultRate: 0, defaultFrequency: 'Monthly', status: CONFIG.ASSET_STATUS.RETIRED }
  ];
  Store.saveRaw('assets', assets);

  // 4. Leases (US-11, 12, 13, 16, 17, 18, 19)
  // Seed dates relative to late 2026
  const leases = [
    { id: 'LSE-0001', customerId: 'CUS-0001', assetId: 'AST-0001', startDate: '2026-01-01', endDate: '2026-12-31', status: CONFIG.LEASE_STATUS.ACTIVE, ownerUserId: 'USR-0003', actualReturnDate: null, returnCondition: null, closedAt: null },
    { id: 'LSE-0002', customerId: 'CUS-0002', assetId: 'AST-0002', startDate: '2026-03-01', endDate: '2026-12-04', status: CONFIG.LEASE_STATUS.DUE_FOR_RETURN, ownerUserId: 'USR-0003', actualReturnDate: null, returnCondition: null, closedAt: null }, // Due in 7 days from Nov 27
    { id: 'LSE-0003', customerId: 'CUS-0003', assetId: 'AST-0003', startDate: '2026-02-15', endDate: '2026-12-15', status: CONFIG.LEASE_STATUS.DUE_FOR_RETURN, ownerUserId: 'USR-0004', actualReturnDate: null, returnCondition: null, closedAt: null }, // Due in 18 days
    { id: 'LSE-0004', customerId: 'CUS-0004', assetId: 'AST-0005', startDate: '2026-01-10', endDate: '2026-11-20', status: CONFIG.LEASE_STATUS.OVERDUE, ownerUserId: 'USR-0003', actualReturnDate: null, returnCondition: null, closedAt: null }, // Overdue by 7 days
    { id: 'LSE-0005', customerId: 'CUS-0005', assetId: 'AST-0007', startDate: '2026-04-01', endDate: '2026-11-10', status: CONFIG.LEASE_STATUS.OVERDUE, ownerUserId: 'USR-0004', actualReturnDate: null, returnCondition: null, closedAt: null }, // Overdue by 17 days
    { id: 'LSE-0006', customerId: 'CUS-0006', assetId: 'AST-0009', startDate: '2026-05-01', endDate: '2026-10-31', status: CONFIG.LEASE_STATUS.OVERDUE, ownerUserId: 'USR-0003', actualReturnDate: null, returnCondition: null, closedAt: null }, // Overdue by 27 days
    { id: 'LSE-0007', customerId: 'CUS-0007', assetId: 'AST-0004', startDate: '2025-06-01', endDate: '2026-06-01', status: CONFIG.LEASE_STATUS.CLOSED, ownerUserId: 'USR-0003', actualReturnDate: '2026-06-01', returnCondition: 'Good', closedAt: '2026-06-02T10:00:00Z' },
    { id: 'LSE-0008', customerId: 'CUS-0001', assetId: 'AST-0004', startDate: '2026-12-20', endDate: '2027-06-20', status: CONFIG.LEASE_STATUS.DRAFT, ownerUserId: 'USR-0004', actualReturnDate: null, returnCondition: null, closedAt: null },
    { id: 'LSE-0009', customerId: 'CUS-0002', assetId: 'AST-0010', startDate: '2025-08-01', endDate: '2026-08-01', status: CONFIG.LEASE_STATUS.CLOSED, ownerUserId: 'USR-0003', actualReturnDate: '2026-08-01', returnCondition: 'Good', closedAt: '2026-08-02T09:30:00Z' },
    { id: 'LSE-0010', customerId: 'CUS-0003', assetId: 'AST-0008', startDate: '2025-09-01', endDate: '2026-09-01', status: CONFIG.LEASE_STATUS.CLOSED, ownerUserId: 'USR-0004', actualReturnDate: '2026-09-03', returnCondition: 'Minor Damage', closedAt: '2026-09-05T14:15:00Z' },
    { id: 'LSE-0011', customerId: 'CUS-0004', assetId: 'AST-0011', startDate: '2026-02-01', endDate: '2026-10-15', status: CONFIG.LEASE_STATUS.CLOSED, ownerUserId: 'USR-0003', actualReturnDate: '2026-10-15', returnCondition: 'Good', closedAt: '2026-10-16T11:00:00Z' },
    { id: 'LSE-0012', customerId: 'CUS-0005', assetId: 'AST-0011', startDate: '2027-01-15', endDate: '2027-07-15', status: CONFIG.LEASE_STATUS.DRAFT, ownerUserId: 'USR-0003', actualReturnDate: null, returnCondition: null, closedAt: null },
    { id: 'LSE-0013', customerId: 'CUS-0006', assetId: 'AST-0001', startDate: '2024-01-01', endDate: '2025-01-01', status: CONFIG.LEASE_STATUS.CLOSED, ownerUserId: 'USR-0004', actualReturnDate: '2025-01-01', returnCondition: 'Good', closedAt: '2025-01-02T16:00:00Z' },
    { id: 'LSE-0014', customerId: 'CUS-0002', assetId: 'AST-0002', startDate: '2024-06-01', endDate: '2025-06-01', status: CONFIG.LEASE_STATUS.CLOSED, ownerUserId: 'USR-0003', actualReturnDate: '2025-06-01', returnCondition: 'Good', closedAt: '2025-06-02T10:00:00Z' }
  ];
  Store.saveRaw('leases', leases);

  // 5. Documents (US-14, 15)
  const documents = [
    { id: 'DOC-0001', leaseId: 'LSE-0001', fileName: 'Delta_737_Master_Lease_Agreement.pdf', docType: 'Contract', version: 1, sizeBytes: 2450000, mimeType: 'application/pdf', uploadedBy: 'USR-0003', uploadedAt: '2026-01-02T10:30:00Z' },
    { id: 'DOC-0002', leaseId: 'LSE-0001', fileName: 'Delta_737_Maintenance_Addendum.pdf', docType: 'Amendment', version: 1, sizeBytes: 1120000, mimeType: 'application/pdf', uploadedBy: 'USR-0003', uploadedAt: '2026-04-15T14:20:00Z' },
    { id: 'DOC-0003', leaseId: 'LSE-0002', fileName: 'A320neo_GlobalExpress_Agreement_v1.docx', docType: 'Contract', version: 1, sizeBytes: 3100000, mimeType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', uploadedBy: 'USR-0003', uploadedAt: '2026-02-28T09:15:00Z' },
    { id: 'DOC-0004', leaseId: 'LSE-0002', fileName: 'A320neo_GlobalExpress_Agreement_v1.docx', docType: 'Contract', version: 2, sizeBytes: 3180000, mimeType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', uploadedBy: 'USR-0003', uploadedAt: '2026-03-05T11:45:00Z' },
    { id: 'DOC-0005', leaseId: 'LSE-0004', fileName: 'CFM_Leap_Engine_Lease_Contract.pdf', docType: 'Contract', version: 1, sizeBytes: 1840000, mimeType: 'application/pdf', uploadedBy: 'USR-0003', uploadedAt: '2026-01-11T16:00:00Z' }
  ];
  Store.saveRaw('documents', documents);

  // 6. Charges (US-22, 23)
  const charges = [
    { id: 'CHG-0001', leaseId: 'LSE-0001', chargeType: 'Base Lease Rate', rate: 45000, currency: 'USD', frequency: 'Monthly', effectiveDate: '2026-01-01' },
    { id: 'CHG-0002', leaseId: 'LSE-0001', chargeType: 'Maintenance', rate: 5000, currency: 'USD', frequency: 'Monthly', effectiveDate: '2026-01-01' },
    { id: 'CHG-0003', leaseId: 'LSE-0002', chargeType: 'Base Lease Rate', rate: 52000, currency: 'USD', frequency: 'Monthly', effectiveDate: '2026-03-01' },
    { id: 'CHG-0004', leaseId: 'LSE-0002', chargeType: 'Insurance', rate: 250, currency: 'USD', frequency: 'Daily', effectiveDate: '2026-03-01' },
    { id: 'CHG-0005', leaseId: 'LSE-0003', chargeType: 'Base Lease Rate', rate: 85000, currency: 'USD', frequency: 'Monthly', effectiveDate: '2026-02-15' },
    { id: 'CHG-0006', leaseId: 'LSE-0004', chargeType: 'Base Lease Rate', rate: 1200, currency: 'USD', frequency: 'Daily', effectiveDate: '2026-01-10' },
    { id: 'CHG-0007', leaseId: 'LSE-0005', chargeType: 'Base Lease Rate', rate: 18000, currency: 'USD', frequency: 'Monthly', effectiveDate: '2026-04-01' },
    { id: 'CHG-0008', leaseId: 'LSE-0006', chargeType: 'Base Lease Rate', rate: 400, currency: 'USD', frequency: 'Daily', effectiveDate: '2026-05-01' }
  ];
  Store.saveRaw('charges', charges);

  // 7. Billing Records (US-24, 25, 26, 27)
  const billing = [
    { id: 'BIL-0001', leaseId: 'LSE-0001', periodStart: '2026-01-01', periodEnd: '2026-01-31', amount: 50000, billingDate: '2026-02-01', status: CONFIG.BILLING_STATUS.CLOSED, expectedAmount: 50000, variance: 0, cancellationReason: null },
    { id: 'BIL-0002', leaseId: 'LSE-0001', periodStart: '2026-02-01', periodEnd: '2026-02-28', amount: 50000, billingDate: '2026-03-01', status: CONFIG.BILLING_STATUS.CLOSED, expectedAmount: 50000, variance: 0, cancellationReason: null },
    { id: 'BIL-0003', leaseId: 'LSE-0001', periodStart: '2026-03-01', periodEnd: '2026-03-31', amount: 50000, billingDate: '2026-04-01', status: CONFIG.BILLING_STATUS.INVOICED, expectedAmount: 50000, variance: 0, cancellationReason: null },
    { id: 'BIL-0004', leaseId: 'LSE-0001', periodStart: '2026-04-01', periodEnd: '2026-04-30', amount: 52000, billingDate: '2026-05-01', status: CONFIG.BILLING_STATUS.INVOICED, expectedAmount: 50000, variance: 2000, cancellationReason: null }, // Variance example
    { id: 'BIL-0005', leaseId: 'LSE-0001', periodStart: '2026-05-01', periodEnd: '2026-05-31', amount: 50000, billingDate: '2026-06-01', status: CONFIG.BILLING_STATUS.PENDING, expectedAmount: 50000, variance: 0, cancellationReason: null },
    { id: 'BIL-0006', leaseId: 'LSE-0001', periodStart: '2026-06-01', periodEnd: '2026-06-30', amount: 50000, billingDate: '2026-07-01', status: CONFIG.BILLING_STATUS.DRAFT, expectedAmount: 50000, variance: 0, cancellationReason: null }, // Draft older than 30 days
    { id: 'BIL-0007', leaseId: 'LSE-0002', periodStart: '2026-03-01', periodEnd: '2026-03-31', amount: 59750, billingDate: '2026-04-01', status: CONFIG.BILLING_STATUS.CLOSED, expectedAmount: 59750, variance: 0, cancellationReason: null },
    { id: 'BIL-0008', leaseId: 'LSE-0002', periodStart: '2026-04-01', periodEnd: '2026-04-30', amount: 59500, billingDate: '2026-05-01', status: CONFIG.BILLING_STATUS.INVOICED, expectedAmount: 59500, variance: 0, cancellationReason: null },
    { id: 'BIL-0009', leaseId: 'LSE-0002', periodStart: '2026-05-01', periodEnd: '2026-05-31', amount: 59750, billingDate: '2026-06-01', status: CONFIG.BILLING_STATUS.PENDING, expectedAmount: 59750, variance: 0, cancellationReason: null },
    { id: 'BIL-0010', leaseId: 'LSE-0003', periodStart: '2026-02-15', periodEnd: '2026-03-14', amount: 85000, billingDate: '2026-03-15', status: CONFIG.BILLING_STATUS.CLOSED, expectedAmount: 85000, variance: 0, cancellationReason: null },
    { id: 'BIL-0011', leaseId: 'LSE-0003', periodStart: '2026-03-15', periodEnd: '2026-04-14', amount: 85000, billingDate: '2026-04-15', status: CONFIG.BILLING_STATUS.INVOICED, expectedAmount: 85000, variance: 0, cancellationReason: null },
    { id: 'BIL-0012', leaseId: 'LSE-0004', periodStart: '2026-01-10', periodEnd: '2026-01-31', amount: 26400, billingDate: '2026-02-01', status: CONFIG.BILLING_STATUS.CLOSED, expectedAmount: 26400, variance: 0, cancellationReason: null },
    { id: 'BIL-0013', leaseId: 'LSE-0004', periodStart: '2026-02-01', periodEnd: '2026-02-28', amount: 33600, billingDate: '2026-03-01', status: CONFIG.BILLING_STATUS.INVOICED, expectedAmount: 33600, variance: 0, cancellationReason: null },
    { id: 'BIL-0014', leaseId: 'LSE-0004', periodStart: '2026-03-01', periodEnd: '2026-03-31', amount: 37200, billingDate: '2026-04-01', status: CONFIG.BILLING_STATUS.PENDING, expectedAmount: 37200, variance: 0, cancellationReason: null },
    { id: 'BIL-0015', leaseId: 'LSE-0005', periodStart: '2026-04-01', periodEnd: '2026-04-30', amount: 18000, billingDate: '2026-05-01', status: CONFIG.BILLING_STATUS.CLOSED, expectedAmount: 18000, variance: 0, cancellationReason: null },
    { id: 'BIL-0016', leaseId: 'LSE-0005', periodStart: '2026-05-01', periodEnd: '2026-05-31', amount: 18000, billingDate: '2026-06-01', status: CONFIG.BILLING_STATUS.INVOICED, expectedAmount: 18000, variance: 0, cancellationReason: null },
    { id: 'BIL-0017', leaseId: 'LSE-0006', periodStart: '2026-05-01', periodEnd: '2026-05-31', amount: 12400, billingDate: '2026-06-01', status: CONFIG.BILLING_STATUS.PENDING, expectedAmount: 12400, variance: 0, cancellationReason: null },
    { id: 'BIL-0018', leaseId: 'LSE-0006', periodStart: '2026-06-01', periodEnd: '2026-06-30', amount: 12000, billingDate: '2026-07-01', status: CONFIG.BILLING_STATUS.CANCELLED, expectedAmount: 12000, variance: 0, cancellationReason: 'Re-negotiated maintenance window adjustment' },
    { id: 'BIL-0019', leaseId: 'LSE-0004', periodStart: '2026-04-01', periodEnd: '2026-04-30', amount: 36000, billingDate: '2026-05-01', status: CONFIG.BILLING_STATUS.DRAFT, expectedAmount: 36000, variance: 0, cancellationReason: null }, // Blocks LSE-0004 closure
    { id: 'BIL-0020', leaseId: 'LSE-0002', periodStart: '2026-06-01', periodEnd: '2026-06-30', amount: 59500, billingDate: '2026-07-01', status: CONFIG.BILLING_STATUS.DRAFT, expectedAmount: 59500, variance: 0, cancellationReason: null }
  ];
  Store.saveRaw('billing', billing);

  // 8. Billing Corrections (US-26)
  const billingCorrections = [
    {
      id: 'COR-0001',
      billingId: 'BIL-0004',
      date: '2026-05-03T11:20:00Z',
      userId: 'USR-0005',
      reason: 'Rate adjustment for late maintenance credit',
      oldValues: { amount: 50000, variance: 0 },
      newValues: { amount: 52000, variance: 2000 }
    }
  ];
  Store.saveRaw('billing_corrections', billingCorrections);

  // 9. Error Logs & Downtime (US-32)
  const errorLogs = [
    { id: 'ERR-0001', timestamp: '2026-11-20T08:14:22Z', module: 'AuthService', severity: 'Warning', message: 'Failed login attempt for unknown user: guest@aero.local' },
    { id: 'ERR-0002', timestamp: '2026-11-21T14:30:11Z', module: 'BillingService', severity: 'Info', message: 'Batch variance check calculated across 20 records' },
    { id: 'ERR-0003', timestamp: '2026-11-22T02:00:04Z', module: 'SystemScheduler', severity: 'Error', message: 'Timeout contacting external ERP synchronization endpoint' },
    { id: 'ERR-0004', timestamp: '2026-11-23T10:15:40Z', module: 'DocManager', severity: 'Warning', message: 'Attempted upload exceeding size threshold rejected' },
    { id: 'ERR-0005', timestamp: '2026-11-24T18:45:00Z', module: 'DatabasePool', severity: 'Critical', message: 'Connection pool exhausted during peak reporting query' },
    { id: 'ERR-0006', timestamp: '2026-11-25T09:05:12Z', module: 'NotificationEngine', severity: 'Info', message: 'Daily lease expiration scan completed in 142ms' },
    { id: 'ERR-0007', timestamp: '2026-11-25T11:22:33Z', module: 'AuthService', severity: 'Warning', message: 'Expired password reset token presented: RST-7721' },
    { id: 'ERR-0008', timestamp: '2026-11-26T16:02:19Z', module: 'RouteGuard', severity: 'Warning', message: 'Access denied: USR-0003 attempted to access /users' },
    { id: 'ERR-0009', timestamp: '2026-11-27T04:10:00Z', module: 'BackupDaemon', severity: 'Info', message: 'Nightly incremental database snapshot completed (340MB)' },
    { id: 'ERR-0010', timestamp: '2026-11-27T12:00:15Z', module: 'MetricsService', severity: 'Info', message: 'Management dashboard cache warm-up triggered' }
  ];
  Store.saveRaw('error_logs', errorLogs);

  const downtimeEvents = [
    { id: 'DWN-0001', start: '2026-10-15T01:00:00Z', end: '2026-10-15T01:25:00Z', durationMinutes: 25, note: 'Scheduled database indexing and security patch update' },
    { id: 'DWN-0002', start: '2026-11-05T03:10:00Z', end: '2026-11-05T03:32:00Z', durationMinutes: 22, note: 'Primary hosting router firmware failover test' },
    { id: 'DWN-0003', start: '2026-11-24T18:45:00Z', end: '2026-11-24T18:58:00Z', durationMinutes: 13, note: 'Emergency restart after connection pool saturation' }
  ];
  Store.saveRaw('downtime_events', downtimeEvents);

  // 10. Audit Entries (US-31)
  const audits = [
    { id: 'AUD-0001', timestamp: '2026-11-01T09:00:00Z', displayDate: '2026-11-01', userId: 'USR-0001', userName: 'System Admin', role: 'Admin', action: 'LOGIN_SUCCESS', entityType: 'auth', entityId: 'USR-0001', oldValue: '-', newValue: '-', reason: 'Successful login' },
    { id: 'AUD-0002', timestamp: '2026-11-01T10:15:00Z', displayDate: '2026-11-01', userId: 'USR-0001', userName: 'System Admin', role: 'Admin', action: 'CREATE', entityType: 'users', entityId: 'USR-0007', oldValue: '-', newValue: '{"email":"manager@aero.local"}', reason: 'Onboarded Business Manager' },
    { id: 'AUD-0003', timestamp: '2026-11-02T11:00:00Z', displayDate: '2026-11-02', userId: 'USR-0003', userName: 'David Ops', role: 'Operations', action: 'CREATE', entityType: 'leases', entityId: 'LSE-0008', oldValue: '-', newValue: '{"assetId":"AST-0004"}', reason: 'Drafted Q4 charter lease' },
    { id: 'AUD-0004', timestamp: '2026-11-03T14:30:00Z', displayDate: '2026-11-03', userId: 'USR-0005', userName: 'Frank Finance', role: 'Finance', action: 'UPDATE', entityType: 'billing', entityId: 'BIL-0004', oldValue: '{"amount":50000}', newValue: '{"amount":52000}', reason: 'Maintenance credit rate correction' },
    { id: 'AUD-0005', timestamp: '2026-11-05T09:45:00Z', displayDate: '2026-11-05', userId: 'USR-0003', userName: 'David Ops', role: 'Operations', action: 'DOWNLOAD', entityType: 'documents', entityId: 'DOC-0001', oldValue: '-', newValue: '-', reason: 'Downloaded lease agreement for review' },
    { id: 'AUD-0006', timestamp: '2026-11-26T16:02:19Z', displayDate: '2026-11-26', userId: 'USR-0003', userName: 'David Ops', role: 'Operations', action: 'ACCESS_DENIED', entityType: 'route', entityId: '/users', oldValue: '-', newValue: '-', reason: 'Unauthorized access blocked by route guard' }
  ];
  Store.saveRaw('audits', audits);

  localStorage.setItem(seededKey, 'true');
  console.log('Seed data successfully initialized.');
}
