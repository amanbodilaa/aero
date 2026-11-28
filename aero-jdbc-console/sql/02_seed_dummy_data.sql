-- ============================================================================
-- Aero Service Cost Optimization Platform
-- Script 02 : Dummy (demo) data   -- run AFTER 01_create_schema.sql
--
-- Loads  : 8 users, 8 customers, 12 assets, 14 leases, 9 documents, 14 charges,
--          21 billing records, status histories, 1 billing correction,
--          alerts, 33 audit entries, 15 error logs and 3 downtime events.
-- All dates are relative to the day the script is run (current_date), so
-- overdue, due-for-return and alert behaviour is always visible.
-- Demo login password for every user:  Demo@1234   (stored as a bcrypt hash)
-- For demonstration only. Run once on an empty schema; do NOT load into production.
-- Run : psql -v ON_ERROR_STOP=1 -d <database> -f 02_seed_dummy_data.sql
-- ============================================================================

begin;
set search_path = aero, public;

-- ---------------------------------------------------------------------------
-- Lookup helpers (temporary, vanish at the end of the session)
-- ---------------------------------------------------------------------------
create function pg_temp.uid(p_email text) returns bigint language sql as
$$ select id from aero.users where email = p_email $$;
create function pg_temp.cid(p_name text) returns bigint language sql as
$$ select id from aero.customers where name = p_name $$;
create function pg_temp.aid(p_serial text) returns bigint language sql as
$$ select id from aero.assets where serial_number = p_serial $$;

-- ---------------------------------------------------------------------------
-- 1. Users (two per role; one Finance user is Inactive)
-- ---------------------------------------------------------------------------
insert into users (name, email, password_hash, role_id, status, last_login_at)
select v.name, v.email, crypt('Demo@1234', gen_salt('bf', 8)), r.id, v.status, v.last_login
  from (values
    ('Anita Sharma', 'anita.sharma@aero.demo', 'Admin',            'Active',   now() - interval '2 hours'),
    ('Rohan Mehta',  'rohan.mehta@aero.demo',  'Admin',            'Active',   now() - interval '3 days'),
    ('Priya Nair',   'priya.nair@aero.demo',   'Operations',       'Active',   now() - interval '1 hour'),
    ('Vikram Rao',   'vikram.rao@aero.demo',   'Operations',       'Active',   now() - interval '1 day'),
    ('Neha Kapoor',  'neha.kapoor@aero.demo',  'Finance',          'Active',   now() - interval '5 hours'),
    ('Karan Joshi',  'karan.joshi@aero.demo',  'Finance',          'Inactive', now() - interval '40 days'),
    ('Sunita Desai', 'sunita.desai@aero.demo', 'Business Manager', 'Active',   now() - interval '4 hours'),
    ('Arjun Patel',  'arjun.patel@aero.demo',  'Business Manager', 'Active',   now() - interval '2 days')
  ) as v(name, email, role_name, status, last_login)
  join roles r on r.name = v.role_name;

update users set created_by = pg_temp.uid('anita.sharma@aero.demo'), created_at = now() - interval '130 days'
 where email <> 'anita.sharma@aero.demo';

-- ---------------------------------------------------------------------------
-- 2. Customers (Orion is Inactive and has no open lease)
-- ---------------------------------------------------------------------------
insert into customers (name, contact_person, email, phone, address, status, created_by, created_at) values
 ('Skyline Charters Pvt Ltd',   'Meera Iyer',     'meera.iyer@skylinecharters.example',  '9876543210',    'Hangar 4, Sardar Vallabhbhai Patel Airport, Ahmedabad, Gujarat', 'Active',   pg_temp.uid('priya.nair@aero.demo'), now() - interval '125 days'),
 ('Meridian Air Cargo',         'Dev Malhotra',   'dev.malhotra@meridiancargo.example',  '+912265551234', 'Cargo Complex, Chhatrapati Shivaji Airport, Mumbai',             'Active',   pg_temp.uid('priya.nair@aero.demo'), now() - interval '125 days'),
 ('Horizon Regional Airways',   'Isha Bansal',    'isha.bansal@horizonair.example',      '9812345678',    'Terminal 2 Office Block, Delhi Airport, New Delhi',              'Active',   pg_temp.uid('vikram.rao@aero.demo'), now() - interval '120 days'),
 ('Pinnacle Aviation Services', 'Rajiv Menon',    'rajiv.menon@pinnacleaviation.example','9845012345',    'Airport Road, Bengaluru, Karnataka',                             'Active',   pg_temp.uid('vikram.rao@aero.demo'), now() - interval '118 days'),
 ('BlueWing Helicopters',       'Tara Singh',     'tara.singh@bluewing.example',         '9890123456',    'Helipad Complex, Juhu, Mumbai',                                  'Active',   pg_temp.uid('priya.nair@aero.demo'), now() - interval '110 days'),
 ('Coastal Air Ambulance',      'Dr. Farhan Ali', 'farhan.ali@coastalairmed.example',    '+914425556789', 'Medical Aviation Wing, Chennai International Airport',            'Active',   pg_temp.uid('priya.nair@aero.demo'), now() - interval '100 days'),
 ('Zenith Flight Academy',      'Pooja Reddy',    'pooja.reddy@zenithacademy.example',   '9701234567',    'Begumpet Airfield, Hyderabad, Telangana',                        'Active',   pg_temp.uid('vikram.rao@aero.demo'), now() - interval '95 days'),
 ('Orion Aerial Surveys',       'Sandeep Kulkarni','sandeep.k@orionsurveys.example',     '9422012345',    'Lohegaon Airfield Road, Pune, Maharashtra',                      'Inactive', pg_temp.uid('vikram.rao@aero.demo'), now() - interval '90 days');

-- ---------------------------------------------------------------------------
-- 3. Assets (code order AST-0001 .. AST-0012)
-- ---------------------------------------------------------------------------
insert into assets (name, asset_type, serial_number, acquisition_date, status, created_by, created_at) values
 ('Cessna 208 Caravan',            'Aircraft',         'AC-CE208-001',  current_date - 2200, 'Leased',            pg_temp.uid('priya.nair@aero.demo'), now() - interval '120 days'),
 ('ATR 72-600',                    'Aircraft',         'AC-ATR72-014',  current_date - 1800, 'Leased',            pg_temp.uid('priya.nair@aero.demo'), now() - interval '120 days'),
 ('Bell 407 Helicopter',           'Aircraft',         'AC-BL407-007',  current_date - 1500, 'Leased',            pg_temp.uid('priya.nair@aero.demo'), now() - interval '120 days'),
 ('De Havilland Dash 8 Q400',      'Aircraft',         'AC-DH8Q4-022',  current_date - 1300, 'Leased',            pg_temp.uid('vikram.rao@aero.demo'), now() - interval '119 days'),
 ('PW127M Turboprop Engine',       'Engine',           'EN-PW127-310',  current_date - 1100, 'Leased',            pg_temp.uid('vikram.rao@aero.demo'), now() - interval '119 days'),
 ('CFM56-7B Turbofan Engine',      'Engine',           'EN-CFM56-584',  current_date - 1700, 'Leased',            pg_temp.uid('vikram.rao@aero.demo'), now() - interval '119 days'),
 ('Garmin G1000 NXi Avionics Suite','Avionics',        'AV-GRMN-1120',  current_date - 600,  'Leased',            pg_temp.uid('priya.nair@aero.demo'), now() - interval '118 days'),
 ('Collins Pro Line Fusion Suite', 'Avionics',         'AV-COLL-0457',  current_date - 900,  'Under Maintenance', pg_temp.uid('priya.nair@aero.demo'), now() - interval '118 days'),
 ('Pushback Tug TLD-500',          'Ground Equipment', 'GE-TLD50-088',  current_date - 800,  'Leased',            pg_temp.uid('vikram.rao@aero.demo'), now() - interval '117 days'),
 ('Ground Power Unit GPU-90',      'Ground Equipment', 'GE-GPU90-215',  current_date - 700,  'Leased',            pg_temp.uid('vikram.rao@aero.demo'), now() - interval '117 days'),
 ('Beechcraft King Air 350',       'Aircraft',         'AC-KA350-003',  current_date - 2000, 'Available',         pg_temp.uid('priya.nair@aero.demo'), now() - interval '116 days'),
 ('Legacy Cargo Loader',           'Other',            'OT-CLDR-001',   current_date - 4000, 'Retired',           pg_temp.uid('priya.nair@aero.demo'), now() - interval '116 days');

-- ---------------------------------------------------------------------------
-- 4. Leases (code order LSE-0001 .. LSE-0014)
--    1-4 Active | 5-6 Due for Return | 7-9 Overdue | 10-12 Closed | 13-14 Draft
-- ---------------------------------------------------------------------------
insert into leases (customer_id, asset_id, start_date, end_date, status, owner_user_id,
                    actual_return_date, return_condition, closed_at, closed_by, created_by, created_at)
select pg_temp.cid(v.customer), pg_temp.aid(v.serial), v.start_date, v.end_date, v.status,
       pg_temp.uid(v.owner), v.ret, v.cond, v.closed_at,
       case when v.status = 'Closed' then pg_temp.uid(v.owner) end,
       pg_temp.uid(v.owner), v.created_at
  from (values
    ( 1, 'Skyline Charters Pvt Ltd',   'AC-CE208-001', current_date - 90,  current_date + 120, 'Active',         'priya.nair@aero.demo', null::date,         null::varchar,  null::timestamptz,                                  (current_date - 95)::timestamptz),
    ( 2, 'Meridian Air Cargo',         'AC-ATR72-014', current_date - 60,  current_date + 200, 'Active',         'priya.nair@aero.demo', null,               null,           null,                                               (current_date - 65)::timestamptz),
    ( 3, 'Horizon Regional Airways',   'AC-DH8Q4-022', current_date - 30,  current_date + 60,  'Active',         'vikram.rao@aero.demo', null,               null,           null,                                               (current_date - 35)::timestamptz),
    ( 4, 'Coastal Air Ambulance',      'AV-GRMN-1120', current_date - 20,  current_date + 90,  'Active',         'vikram.rao@aero.demo', null,               null,           null,                                               (current_date - 25)::timestamptz),
    ( 5, 'Pinnacle Aviation Services', 'GE-TLD50-088', current_date - 80,  current_date + 7,   'Due for Return', 'vikram.rao@aero.demo', null,               null,           null,                                               (current_date - 85)::timestamptz),
    ( 6, 'BlueWing Helicopters',       'AC-BL407-007', current_date - 150, current_date + 15,  'Due for Return', 'priya.nair@aero.demo', null,               null,           null,                                               (current_date - 155)::timestamptz),
    ( 7, 'Coastal Air Ambulance',      'EN-PW127-310', current_date - 200, current_date - 5,   'Overdue',        'priya.nair@aero.demo', null,               null,           null,                                               (current_date - 205)::timestamptz),
    ( 8, 'Skyline Charters Pvt Ltd',   'EN-CFM56-584', current_date - 120, current_date - 15,  'Overdue',        'priya.nair@aero.demo', null,               null,           null,                                               (current_date - 125)::timestamptz),
    ( 9, 'Pinnacle Aviation Services', 'GE-GPU90-215', current_date - 100, current_date - 40,  'Overdue',        'vikram.rao@aero.demo', null,               null,           null,                                               (current_date - 105)::timestamptz),
    (10, 'Zenith Flight Academy',      'AC-KA350-003', current_date - 400, current_date - 250, 'Closed',         'priya.nair@aero.demo', current_date - 248, 'Good',         (current_date - 248 + time '10:00')::timestamptz,   (current_date - 405)::timestamptz),
    (11, 'BlueWing Helicopters',       'AV-COLL-0457', current_date - 300, current_date - 100, 'Closed',         'vikram.rao@aero.demo', current_date - 98,  'Major Damage', (current_date - 98 + time '11:30')::timestamptz,    (current_date - 305)::timestamptz),
    (12, 'Orion Aerial Surveys',       'AC-ATR72-014', current_date - 365, current_date - 90,  'Closed',         'priya.nair@aero.demo', current_date - 88,  'Minor Damage', (current_date - 88 + time '09:15')::timestamptz,    (current_date - 370)::timestamptz),
    (13, 'Horizon Regional Airways',   'AC-KA350-003', current_date + 10,  current_date + 190, 'Draft',          'priya.nair@aero.demo', null,               null,           null,                                               (current_date - 3)::timestamptz),
    (14, 'Zenith Flight Academy',      'AV-GRMN-1120', current_date + 100, current_date + 200, 'Draft',          'vikram.rao@aero.demo', null,               null,           null,                                               (current_date - 2)::timestamptz)
  ) as v(seq, customer, serial, start_date, end_date, status, owner, ret, cond, closed_at, created_at)
 order by v.seq;

-- Lease status history
insert into lease_status_history (lease_id, from_status, to_status, changed_at, changed_by, note)
select id, null, 'Draft', created_at, created_by, 'Lease created' from leases;

insert into lease_status_history (lease_id, from_status, to_status, changed_at, changed_by, note)
select id, 'Draft', 'Active', start_date::timestamptz + interval '8 hours', null, 'Automatic daily status update'
  from leases where status <> 'Draft';

insert into lease_status_history (lease_id, from_status, to_status, changed_at, changed_by, note)
select id, 'Active', 'Due for Return', (end_date - 30)::timestamptz, null, 'Automatic daily status update'
  from leases where status in ('Due for Return', 'Overdue');

insert into lease_status_history (lease_id, from_status, to_status, changed_at, changed_by, note)
select id, 'Due for Return', 'Overdue', (end_date + 1)::timestamptz, null, 'Automatic daily status update'
  from leases where status = 'Overdue';

insert into lease_status_history (lease_id, from_status, to_status, changed_at, changed_by, note)
select id, 'Active', 'Closed', closed_at, closed_by, 'Asset returned and lease closed'
  from leases where status = 'Closed';

-- ---------------------------------------------------------------------------
-- 5. Lease documents (metadata only; files live in the external file store)
-- ---------------------------------------------------------------------------
insert into lease_documents (lease_id, file_name, document_type, version_no, mime_type, size_bytes,
                             storage_key, checksum, uploaded_by, uploaded_at)
select l.id, v.file_name, v.doc_type, v.version_no, 'application/pdf', v.size_bytes,
       'leases/' || l.code || '/v' || v.version_no || '/' || v.file_name,
       md5(v.file_name || v.version_no), pg_temp.uid(v.uploader), l.created_at + v.after
  from (values
    ('LSE-0001', 'Skyline_Cessna208_Lease_Agreement.pdf', 'Contract',  1, 482133, 'priya.nair@aero.demo', interval '1 day'),
    ('LSE-0001', 'Skyline_Cessna208_Amendment_1.pdf',     'Amendment', 1, 128904, 'priya.nair@aero.demo', interval '40 days'),
    ('LSE-0002', 'Meridian_ATR72_Lease_Agreement.pdf',    'Contract',  1, 611250, 'priya.nair@aero.demo', interval '1 day'),
    ('LSE-0003', 'Horizon_Dash8_Lease_Agreement.pdf',     'Contract',  1, 534870, 'vikram.rao@aero.demo', interval '1 day'),
    ('LSE-0004', 'Coastal_Garmin_Lease_Agreement.pdf',    'Contract',  1, 301442, 'vikram.rao@aero.demo', interval '1 day'),
    ('LSE-0005', 'Pinnacle_Tug_Lease_Agreement.pdf',      'Contract',  1, 276540, 'vikram.rao@aero.demo', interval '1 day'),
    ('LSE-0005', 'Pinnacle_Tug_Lease_Agreement.pdf',      'Contract',  2, 281902, 'vikram.rao@aero.demo', interval '30 days'),
    ('LSE-0007', 'Coastal_PW127_Lease_Agreement.pdf',     'Contract',  1, 398765, 'priya.nair@aero.demo', interval '1 day'),
    ('LSE-0010', 'Zenith_KingAir350_Lease_Agreement.pdf', 'Contract',  1, 455012, 'priya.nair@aero.demo', interval '1 day')
  ) as v(lease_code, file_name, doc_type, version_no, size_bytes, uploader, after)
  join leases l on l.code = v.lease_code;

-- ---------------------------------------------------------------------------
-- 6. Lease charges (the closed-lease check is paused only for this historical load)
-- ---------------------------------------------------------------------------
alter table lease_charges disable trigger trg_charge_lease_open;

insert into lease_charges (lease_id, charge_type, rate, frequency, effective_date, created_by, created_at)
select l.id, v.charge_type, v.rate, v.frequency, l.start_date, pg_temp.uid('neha.kapoor@aero.demo'), l.created_at + interval '2 days'
  from (values
    ('LSE-0001', 'Base Lease Rate',  450.00, 'Daily'),
    ('LSE-0001', 'Insurance',        350.00, 'Monthly'),
    ('LSE-0002', 'Base Lease Rate', 8500.00, 'Monthly'),
    ('LSE-0003', 'Base Lease Rate',  620.00, 'Daily'),
    ('LSE-0004', 'Base Lease Rate', 1200.00, 'Monthly'),
    ('LSE-0005', 'Base Lease Rate',   95.00, 'Daily'),
    ('LSE-0006', 'Base Lease Rate', 3800.00, 'Monthly'),
    ('LSE-0006', 'Maintenance',      250.00, 'Monthly'),
    ('LSE-0007', 'Base Lease Rate', 2100.00, 'Monthly'),
    ('LSE-0008', 'Base Lease Rate', 6400.00, 'Monthly'),
    ('LSE-0009', 'Base Lease Rate',   38.00, 'Daily'),
    ('LSE-0010', 'Base Lease Rate', 3000.00, 'Monthly'),
    ('LSE-0011', 'Base Lease Rate', 1800.00, 'Monthly'),
    ('LSE-0012', 'Base Lease Rate', 7200.00, 'Monthly')
  ) as v(lease_code, charge_type, rate, frequency)
  join leases l on l.code = v.lease_code;

alter table lease_charges enable trigger trg_charge_lease_open;

-- ---------------------------------------------------------------------------
-- 7. Billing records (code order BIL-0001 .. BIL-0021)
--    amount = expected + adj ; adj NULL = incomplete Draft (no amount / date)
--    Scenarios: variance (BIL-0005), corrected record (BIL-0011), cancelled and
--    re-billed period (BIL-0013/14), Draft older than 30 days (BIL-0017) which
--    also blocks closure of LSE-0007.
-- ---------------------------------------------------------------------------
insert into billing_records (lease_id, period_start, period_end, amount, billing_date, status,
                             expected_amount, cancellation_reason, created_by, created_at)
select l.id, v.ps, v.pe,
       case when v.adj is null then null else round(fn_expected_billing(l.id, v.ps, v.pe) + v.adj, 2) end,
       v.bdate, v.status, fn_expected_billing(l.id, v.ps, v.pe), v.reason,
       pg_temp.uid('neha.kapoor@aero.demo'),
       coalesce(v.created_at, least(v.pe, current_date - 1)::timestamptz)
  from (values
    ( 1, 'LSE-0001', current_date - 90,  current_date - 61,  0::numeric, current_date - 58, 'Closed',    null::varchar,                         null::timestamptz),
    ( 2, 'LSE-0001', current_date - 60,  current_date - 31,  0,          current_date - 28, 'Invoiced',  null,                                  null),
    ( 3, 'LSE-0001', current_date - 30,  current_date - 1,   0,          current_date + 3,  'Pending',   null,                                  null),
    ( 4, 'LSE-0002', current_date - 60,  current_date - 31,  0,          current_date - 29, 'Closed',    null,                                  null),
    ( 5, 'LSE-0002', current_date - 30,  current_date - 1,   150,        current_date - 2,  'Invoiced',  null,                                  null),
    ( 6, 'LSE-0003', current_date - 30,  current_date - 16,  0,          current_date - 14, 'Pending',   null,                                  null),
    ( 7, 'LSE-0003', current_date - 15,  current_date - 1,   0,          current_date + 5,  'Draft',     null,                                  null),
    ( 8, 'LSE-0004', current_date - 20,  current_date - 1,   null,       null,              'Draft',     null,                                  null),
    ( 9, 'LSE-0005', current_date - 80,  current_date - 51,  0,          current_date - 49, 'Closed',    null,                                  null),
    (10, 'LSE-0005', current_date - 50,  current_date - 21,  0,          current_date - 19, 'Invoiced',  null,                                  null),
    (11, 'LSE-0005', current_date - 20,  current_date - 1,   0,          current_date + 1,  'Pending',   null,                                  null),
    (12, 'LSE-0006', current_date - 150, current_date - 121, 0,          current_date - 119,'Closed',    null,                                  null),
    (13, 'LSE-0006', current_date - 120, current_date - 91,  0,          current_date - 89, 'Cancelled', 'Duplicate invoice raised in error',   null),
    (14, 'LSE-0006', current_date - 120, current_date - 91,  0,          current_date - 88, 'Closed',    null,                                  null),
    (15, 'LSE-0006', current_date - 90,  current_date - 61,  0,          current_date - 59, 'Closed',    null,                                  null),
    (16, 'LSE-0007', current_date - 200, current_date - 171, 0,          current_date - 169,'Closed',    null,                                  null),
    (17, 'LSE-0007', current_date - 60,  current_date - 31,  null,       null,              'Draft',     null,                                  (current_date - 45)::timestamptz),
    (18, 'LSE-0008', current_date - 120, current_date - 91,  0,          current_date - 89, 'Closed',    null,                                  null),
    (19, 'LSE-0008', current_date - 90,  current_date - 61,  0,          current_date - 59, 'Invoiced',  null,                                  null),
    (20, 'LSE-0009', current_date - 100, current_date - 71,  0,          current_date - 69, 'Closed',    null,                                  null),
    (21, 'LSE-0010', current_date - 400, current_date - 371, 0,          current_date - 369,'Closed',    null,                                  null)
  ) as v(seq, lease_code, ps, pe, adj, bdate, status, reason, created_at)
  join leases l on l.code = v.lease_code
 order by v.seq;

-- Billing status history
insert into billing_status_history (billing_id, from_status, to_status, changed_at, changed_by, reason)
select id, null, 'Draft', created_at, created_by, 'Billing record created' from billing_records;

insert into billing_status_history (billing_id, from_status, to_status, changed_at, changed_by, reason)
select id, 'Draft', 'Pending', created_at + interval '1 hour', created_by, null
  from billing_records where status in ('Pending', 'Invoiced', 'Closed');

insert into billing_status_history (billing_id, from_status, to_status, changed_at, changed_by, reason)
select id, 'Pending', 'Invoiced', created_at + interval '2 hours', created_by, null
  from billing_records where status in ('Invoiced', 'Closed');

insert into billing_status_history (billing_id, from_status, to_status, changed_at, changed_by, reason)
select id, 'Invoiced', 'Closed', created_at + interval '3 hours', created_by, null
  from billing_records where status = 'Closed';

insert into billing_status_history (billing_id, from_status, to_status, changed_at, changed_by, reason)
select id, 'Draft', 'Cancelled', created_at + interval '1 hour', created_by, cancellation_reason
  from billing_records where status = 'Cancelled';

-- One corrected record: BIL-0011 originally billed 19 days instead of 20
insert into billing_corrections (billing_id, reason, old_values, new_values, corrected_by, corrected_at)
select b.id, 'Daily rate applied to 19 days instead of 20',
       jsonb_build_object('amount', b.amount - 95.00, 'billing_date', b.billing_date),
       jsonb_build_object('amount', b.amount,         'billing_date', b.billing_date),
       pg_temp.uid('neha.kapoor@aero.demo'), b.created_at + interval '1 day'
  from billing_records b where b.code = 'BIL-0011';

-- ---------------------------------------------------------------------------
-- 8. Notifications (generated by the real job function, then one marked read)
-- ---------------------------------------------------------------------------
select fn_refresh_lease_statuses(current_date);       -- returns 0 when the seed is consistent
select fn_generate_lease_notifications(current_date);

update notifications set is_read = true, read_at = now() - interval '1 hour'
 where id = (select min(n.id) from notifications n where n.user_id = pg_temp.uid('sunita.desai@aero.demo'));

-- ---------------------------------------------------------------------------
-- 9. Audit history (append-only table; ids and names resolved from the data)
-- ---------------------------------------------------------------------------
insert into audit_logs (occurred_at, user_id, user_name, role_name, action, entity_type, entity_id,
                        entity_code, old_values, new_values, reason, ip_address)
select now() - v.ago,
       u.id, u.name, r.name, v.action, v.entity_type,
       case v.entity_type
            when 'Lease'    then (select id from leases          where code = v.code)
            when 'Billing'  then (select id from billing_records where code = v.code)
            when 'Customer' then (select id from customers       where code = v.code)
            when 'Asset'    then (select id from assets          where code = v.code)
            when 'Document' then (select id from lease_documents where code = v.code)
       end,
       v.code, v.old_v::jsonb, v.new_v::jsonb, v.reason, v.ip::inet
  from (values
    (interval '130 days', 'anita.sharma@aero.demo', 'Create',        'User',     null,       null,                                   '{"email":"priya.nair@aero.demo","role":"Operations"}', null,                           '10.0.1.11'),
    (interval '130 days', 'anita.sharma@aero.demo', 'Create',        'User',     null,       null,                                   '{"email":"neha.kapoor@aero.demo","role":"Finance"}',   null,                           '10.0.1.11'),
    (interval '129 days', 'anita.sharma@aero.demo', 'Create',        'User',     null,       null,                                   '{"email":"sunita.desai@aero.demo","role":"Business Manager"}', null,               '10.0.1.11'),
    (interval '60 days',  'anita.sharma@aero.demo', 'Role Change',   'User',     null,       '{"role":"Operations"}',                '{"role":"Finance"}',                                   'Moved to the finance team',    '10.0.1.11'),
    (interval '40 days',  'anita.sharma@aero.demo', 'Deactivate',    'User',     null,       '{"status":"Active"}',                  '{"status":"Inactive"}',                                'User left the organisation',   '10.0.1.11'),
    (interval '125 days', 'priya.nair@aero.demo',   'Create',        'Customer', 'CUS-0001', null,                                   '{"name":"Skyline Charters Pvt Ltd"}',                  null,                           '10.0.2.21'),
    (interval '125 days', 'priya.nair@aero.demo',   'Create',        'Customer', 'CUS-0002', null,                                   '{"name":"Meridian Air Cargo"}',                        null,                           '10.0.2.21'),
    (interval '90 days',  'vikram.rao@aero.demo',   'Deactivate',    'Customer', 'CUS-0008', '{"status":"Active"}',                  '{"status":"Inactive"}',                                'Contract ended, no further business', '10.0.2.22'),
    (interval '120 days', 'priya.nair@aero.demo',   'Create',        'Asset',    'AST-0001', null,                                   '{"serial_number":"AC-CE208-001","status":"Available"}',null,                           '10.0.2.21'),
    (interval '120 days', 'priya.nair@aero.demo',   'Create',        'Asset',    'AST-0002', null,                                   '{"serial_number":"AC-ATR72-014","status":"Available"}',null,                           '10.0.2.21'),
    (interval '98 days',  'vikram.rao@aero.demo',   'Update',        'Asset',    'AST-0008', '{"status":"Leased"}',                  '{"status":"Under Maintenance"}',                       'Returned with major damage',   '10.0.2.22'),
    (interval '95 days',  'priya.nair@aero.demo',   'Create',        'Lease',    'LSE-0001', null,                                   '{"status":"Draft","customer":"CUS-0001","asset":"AST-0001"}', null,                   '10.0.2.21'),
    (interval '90 days',  'priya.nair@aero.demo',   'Status Change', 'Lease',    'LSE-0001', '{"status":"Draft"}',                   '{"status":"Active"}',                                  null,                           '10.0.2.21'),
    (interval '64 days',  'priya.nair@aero.demo',   'Create',        'Lease',    'LSE-0002', null,                                   '{"status":"Draft","customer":"CUS-0002","asset":"AST-0002"}', null,                   '10.0.2.21'),
    (interval '45 days',  'priya.nair@aero.demo',   'Update',        'Lease',    'LSE-0001', '{"end_date":"extended"}',              '{"end_date":"updated"}',                               'Customer extended the term',   '10.0.2.21'),
    (interval '98 days',  'vikram.rao@aero.demo',   'Status Change', 'Lease',    'LSE-0011', '{"status":"Active"}',                  '{"status":"Closed","return_condition":"Major Damage"}','Asset returned and lease closed','10.0.2.22'),
    (interval '60 days',  'priya.nair@aero.demo',   'Upload',        'Document', 'DOC-0001', null,                                   '{"file":"Skyline_Cessna208_Lease_Agreement.pdf","version":1}', null,                  '10.0.2.21'),
    (interval '30 days',  'vikram.rao@aero.demo',   'Upload',        'Document', 'DOC-0007', '{"version":1}',                        '{"version":2}',                                        'Amended contract uploaded',    '10.0.2.22'),
    (interval '20 days',  'sunita.desai@aero.demo', 'Download',      'Document', 'DOC-0001', null,                                   null,                                                   null,                           '10.0.3.31'),
    (interval '58 days',  'neha.kapoor@aero.demo',  'Create',        'Billing',  'BIL-0001', null,                                   '{"status":"Draft"}',                                   null,                           '10.0.4.41'),
    (interval '28 days',  'neha.kapoor@aero.demo',  'Status Change', 'Billing',  'BIL-0002', '{"status":"Pending"}',                 '{"status":"Invoiced"}',                                null,                           '10.0.4.41'),
    (interval '89 days',  'neha.kapoor@aero.demo',  'Status Change', 'Billing',  'BIL-0013', '{"status":"Pending"}',                 '{"status":"Cancelled"}',                               'Duplicate invoice raised in error', '10.0.4.41'),
    (interval '2 days',   'neha.kapoor@aero.demo',  'Correction',    'Billing',  'BIL-0011', '{"amount":1805.00}',                   '{"amount":1900.00}',                                   'Daily rate applied to 19 days instead of 20', '10.0.4.41'),
    (interval '2 days',   'neha.kapoor@aero.demo',  'Create',        'Billing',  'BIL-0005', null,                                   '{"status":"Draft","variance":150.00}',                 null,                           '10.0.4.41'),
    (interval '10 days',  'priya.nair@aero.demo',   'Access Denied', 'Session',  null,       null,                                   '{"route":"billing"}',                                  'Role not permitted',           '10.0.2.21'),
    (interval '8 days',   'anita.sharma@aero.demo', 'Login',         'Session',  null,       null,                                   null,                                                   null,                           '10.0.1.11'),
    (interval '7 days',   'sunita.desai@aero.demo', 'Login',         'Session',  null,       null,                                   null,                                                   null,                           '10.0.3.31'),
    (interval '6 days',   'neha.kapoor@aero.demo',  'Login',         'Session',  null,       null,                                   null,                                                   null,                           '10.0.4.41'),
    (interval '5 days',   'priya.nair@aero.demo',   'Login',         'Session',  null,       null,                                   null,                                                   null,                           '10.0.2.21'),
    (interval '5 days',   'priya.nair@aero.demo',   'Logout',        'Session',  null,       null,                                   null,                                                   null,                           '10.0.2.21'),
    (interval '3 days',   'arjun.patel@aero.demo',  'Login',         'Session',  null,       null,                                   null,                                                   null,                           '10.0.3.32'),
    (interval '1 day',    'anita.sharma@aero.demo', 'Password Reset','User',     null,       null,                                   '{"email":"rohan.mehta@aero.demo"}',                    'Reset link used',              '10.0.1.11'),
    (interval '1 hour',   'priya.nair@aero.demo',   'Login',         'Session',  null,       null,                                   null,                                                   null,                           '10.0.2.21')
  ) as v(ago, email, action, entity_type, code, old_v, new_v, reason, ip)
  join users u on u.email = v.email
  join roles r on r.id = u.role_id;

-- ---------------------------------------------------------------------------
-- 10. System monitoring
-- ---------------------------------------------------------------------------
insert into system_error_logs (occurred_at, module, severity, message, details) values
 (now() - interval '25 days',  'Authentication', 'Warning',  'Repeated failed login attempts for one account',          '{"attempts":5}'),
 (now() - interval '22 days',  'Documents',      'Error',    'File upload rejected: size above 10 MB',                  '{"size_mb":12.4}'),
 (now() - interval '20 days',  'Billing',        'Error',    'Duplicate billing period rejected for a lease',           '{"lease":"LSE-0006"}'),
 (now() - interval '18 days',  'Reports',        'Warning',  'Utilization report took longer than 4 seconds',           '{"seconds":4.3}'),
 (now() - interval '15 days',  'Scheduler',      'Info',     'Daily lease status job completed',                        '{"changed":2}'),
 (now() - interval '14 days',  'Notifications',  'Warning',  'Alert generation skipped: no active recipients for a lease', '{"lease":"LSE-0005"}'),
 (now() - interval '12 days',  'Database',       'Critical', 'Database connection pool exhausted',                      '{"pool_size":20}'),
 (now() - interval '12 days',  'Database',       'Info',     'Database connection pool recovered',                      null),
 (now() - interval '9 days',   'Authentication', 'Error',    'Password reset token expired before use',                 '{"user":"rohan.mehta@aero.demo"}'),
 (now() - interval '7 days',   'Dashboard',      'Warning',  'Dashboard load slower than target (5 seconds)',           '{"seconds":5.8}'),
 (now() - interval '6 days',   'Scheduler',      'Info',     'Daily lease status job completed',                        '{"changed":0}'),
 (now() - interval '4 days',   'Documents',      'Error',    'Document storage location temporarily unreachable',       '{"retry":3}'),
 (now() - interval '3 days',   'Billing',        'Error',    'Billing period outside lease dates rejected',             '{"lease":"LSE-0003"}'),
 (now() - interval '2 days',   'Scheduler',      'Info',     'Daily lease status job completed',                        '{"changed":1}'),
 (now() - interval '1 day',    'Reports',        'Warning',  'Export file generation retried once',                     '{"retries":1}');

insert into downtime_events (started_at, ended_at, note) values
 (now() - interval '45 days', now() - interval '45 days' + interval '35 minutes',  'Planned maintenance window'),
 (now() - interval '12 days', now() - interval '12 days' + interval '18 minutes',  'Database connection pool exhausted'),
 (now() - interval '4 days',  now() - interval '4 days'  + interval '9 minutes',   'Document storage outage');

commit;

-- ---------------------------------------------------------------------------
-- Quick check (optional): row counts per table
-- ---------------------------------------------------------------------------
select 'users' as table_name, count(*) from aero.users
union all select 'customers',              count(*) from aero.customers
union all select 'assets',                 count(*) from aero.assets
union all select 'leases',                 count(*) from aero.leases
union all select 'lease_status_history',   count(*) from aero.lease_status_history
union all select 'lease_documents',        count(*) from aero.lease_documents
union all select 'lease_charges',          count(*) from aero.lease_charges
union all select 'billing_records',        count(*) from aero.billing_records
union all select 'billing_status_history', count(*) from aero.billing_status_history
union all select 'billing_corrections',    count(*) from aero.billing_corrections
union all select 'notifications',          count(*) from aero.notifications
union all select 'audit_logs',             count(*) from aero.audit_logs
union all select 'system_error_logs',      count(*) from aero.system_error_logs
union all select 'downtime_events',        count(*) from aero.downtime_events;
