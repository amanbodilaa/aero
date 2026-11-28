-- ============================================================================
-- Aero Service Cost Optimization Platform
-- Script 01 : Schema creation  (PostgreSQL 13 or later)
--
-- Creates : schema "aero", extensions, tables, constraints, indexes, triggers,
--           functions, views, database roles and mandatory reference data
--           (roles, application settings).
-- Run     : psql -d <database> -f 01_create_schema.sql
-- Tip     : run with  psql -v ON_ERROR_STOP=1  so the script stops at the first error.
-- Re-run  : to rebuild from scratch, uncomment the DROP SCHEMA line below.
-- ============================================================================

-- drop schema if exists aero cascade;

begin;

-- ---------------------------------------------------------------------------
-- 1. Extensions (installed in the public schema)
-- ---------------------------------------------------------------------------
create extension if not exists btree_gist;   -- exclusion constraints on (id, date range)
create extension if not exists pg_trgm;      -- fast partial-text search
create extension if not exists citext;       -- case-insensitive e-mail
create extension if not exists pgcrypto;     -- password hashing (used by the demo data script)

create schema if not exists aero;
set search_path = aero, public;

-- ---------------------------------------------------------------------------
-- 2. Code sequences (human-readable business codes such as CUS-0001)
-- ---------------------------------------------------------------------------
create sequence seq_customer_code;
create sequence seq_asset_code;
create sequence seq_lease_code;
create sequence seq_document_code;
create sequence seq_charge_code;
create sequence seq_billing_code;

-- ---------------------------------------------------------------------------
-- 3. Generic trigger function: keep updated_at current
-- ---------------------------------------------------------------------------
create or replace function fn_set_updated_at() returns trigger
language plpgsql as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

-- ===========================================================================
-- 4. ACCESS CONTROL  (US-01 to US-05)
-- ===========================================================================
create table roles (
    id          smallint generated always as identity primary key,
    name        varchar(30)  not null,
    description varchar(250),
    constraint uq_roles_name unique (name)
);

create table users (
    id            bigint generated always as identity primary key,
    name          varchar(100) not null,
    email         citext       not null,
    password_hash varchar(255) not null,
    role_id       smallint     not null references roles (id),
    status        varchar(10)  not null default 'Active',
    last_login_at timestamptz,
    created_at    timestamptz  not null default now(),
    created_by    bigint references users (id),
    updated_at    timestamptz  not null default now(),
    updated_by    bigint references users (id),
    constraint uq_users_email unique (email),
    constraint ck_users_status check (status in ('Active', 'Inactive')),
    constraint ck_users_name check (btrim(name) <> ''),
    constraint ck_users_email_format
        check (email::text ~* '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$')
);
create index ix_users_role   on users (role_id);
create index ix_users_status on users (status);
create trigger trg_users_updated before update on users
    for each row execute function fn_set_updated_at();

create table password_reset_tokens (
    id         bigint generated always as identity primary key,
    user_id    bigint       not null references users (id),
    token_hash varchar(128) not null,
    created_at timestamptz  not null default now(),
    expires_at timestamptz  not null,
    used_at    timestamptz,
    constraint uq_reset_token_hash unique (token_hash),
    constraint ck_reset_token_expiry check (expires_at > created_at)
);
create index ix_reset_tokens_user on password_reset_tokens (user_id);

-- ===========================================================================
-- 5. MASTER DATA  (US-06 to US-10)
-- ===========================================================================
create table customers (
    id             bigint generated always as identity primary key,
    code           varchar(20)  not null default ('CUS-' || lpad(nextval('aero.seq_customer_code')::text, 4, '0')),
    name           varchar(100) not null,
    contact_person varchar(80)  not null,
    email          citext       not null,
    phone          varchar(20)  not null,
    address        varchar(250) not null,
    status         varchar(10)  not null default 'Active',
    created_at     timestamptz  not null default now(),
    created_by     bigint references users (id),
    updated_at     timestamptz  not null default now(),
    updated_by     bigint references users (id),
    constraint uq_customers_code unique (code),
    constraint ck_customers_status check (status in ('Active', 'Inactive')),
    constraint ck_customers_name check (btrim(name) <> ''),
    constraint ck_customers_email_format
        check (email::text ~* '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'),
    -- 10 digits, or + followed by 7 to 15 digits
    constraint ck_customers_phone check (phone ~ '^(\+[0-9]{7,15}|[0-9]{10})$')
);
-- duplicate customer = same name + e-mail (case-insensitive)
create unique index ux_customers_name_email on customers (lower(name), email);
create index ix_customers_status    on customers (status);
create index ix_customers_name_trgm on customers using gin (name gin_trgm_ops);
create trigger trg_customers_updated before update on customers
    for each row execute function fn_set_updated_at();

create table assets (
    id               bigint generated always as identity primary key,
    code             varchar(20)  not null default ('AST-' || lpad(nextval('aero.seq_asset_code')::text, 4, '0')),
    name             varchar(100) not null,
    asset_type       varchar(30)  not null,
    serial_number    varchar(50)  not null,
    acquisition_date date         not null,
    status           varchar(20)  not null default 'Available',
    created_at       timestamptz  not null default now(),
    created_by       bigint references users (id),
    updated_at       timestamptz  not null default now(),
    updated_by       bigint references users (id),
    constraint uq_assets_code unique (code),
    constraint uq_assets_serial unique (serial_number),
    constraint ck_assets_type check (asset_type in ('Aircraft', 'Engine', 'Avionics', 'Ground Equipment', 'Other')),
    constraint ck_assets_status check (status in ('Available', 'Leased', 'Under Maintenance', 'Retired')),
    constraint ck_assets_name check (btrim(name) <> '')
);
create index ix_assets_status    on assets (status);
create index ix_assets_type      on assets (asset_type);
create index ix_assets_name_trgm on assets using gin (name gin_trgm_ops);
create trigger trg_assets_updated before update on assets
    for each row execute function fn_set_updated_at();

-- ===========================================================================
-- 6. LEASING  (US-11 to US-20)
-- ===========================================================================
create table leases (
    id                 bigint generated always as identity primary key,
    code               varchar(20) not null default ('LSE-' || lpad(nextval('aero.seq_lease_code')::text, 4, '0')),
    customer_id        bigint      not null references customers (id),
    asset_id           bigint      not null references assets (id),
    start_date         date        not null,
    end_date           date        not null,
    currency           char(3)     not null default 'USD',   -- one currency per lease
    status             varchar(20) not null default 'Draft',
    owner_user_id      bigint      not null references users (id),
    actual_return_date date,
    return_condition   varchar(20),
    closed_at          timestamptz,
    closed_by          bigint references users (id),
    created_at         timestamptz not null default now(),
    created_by         bigint references users (id),
    updated_at         timestamptz not null default now(),
    updated_by         bigint references users (id),
    constraint uq_leases_code unique (code),
    constraint ck_leases_dates check (end_date > start_date),
    constraint ck_leases_currency check (currency ~ '^[A-Z]{3}$'),
    constraint ck_leases_status check (status in ('Draft', 'Active', 'Due for Return', 'Overdue', 'Closed')),
    constraint ck_leases_condition check (return_condition is null
        or return_condition in ('Good', 'Minor Damage', 'Major Damage')),
    constraint ck_leases_return_date check (actual_return_date is null or actual_return_date >= start_date),
    -- a Closed lease must carry its closure details
    constraint ck_leases_closed check (status <> 'Closed'
        or (actual_return_date is not null and return_condition is not null and closed_at is not null)),
    -- no two open leases of one asset may overlap in time (US-11)
    constraint ex_leases_no_overlap exclude using gist
        (asset_id with =, daterange(start_date, end_date, '[]') with &&)
        where (status <> 'Closed')
);
create index ix_leases_customer   on leases (customer_id);
create index ix_leases_asset      on leases (asset_id);
create index ix_leases_status_end on leases (status, end_date);
create index ix_leases_owner      on leases (owner_user_id);
create trigger trg_leases_updated before update on leases
    for each row execute function fn_set_updated_at();

create table lease_status_history (
    id          bigint generated always as identity primary key,
    lease_id    bigint      not null references leases (id),
    from_status varchar(20),
    to_status   varchar(20) not null,
    changed_at  timestamptz not null default now(),
    changed_by  bigint references users (id),          -- null = automatic daily job
    note        varchar(250),
    constraint ck_lsh_from check (from_status is null
        or from_status in ('Draft', 'Active', 'Due for Return', 'Overdue', 'Closed')),
    constraint ck_lsh_to check (to_status in ('Draft', 'Active', 'Due for Return', 'Overdue', 'Closed'))
);
create index ix_lsh_lease on lease_status_history (lease_id, changed_at);

create table lease_documents (
    id            bigint generated always as identity primary key,
    code          varchar(20)  not null default ('DOC-' || lpad(nextval('aero.seq_document_code')::text, 4, '0')),
    lease_id      bigint       not null references leases (id),
    file_name     varchar(255) not null,
    document_type varchar(20)  not null,
    version_no    integer      not null default 1,
    mime_type     varchar(100) not null,
    size_bytes    bigint       not null,
    storage_key   varchar(500) not null,      -- location of the file in the file store (not in the database)
    checksum      varchar(64),
    uploaded_by   bigint       not null references users (id),
    uploaded_at   timestamptz  not null default now(),
    constraint uq_documents_code unique (code),
    constraint uq_documents_version unique (lease_id, file_name, version_no),
    constraint ck_documents_type check (document_type in ('Contract', 'Amendment', 'Other')),
    constraint ck_documents_version check (version_no >= 1),
    constraint ck_documents_size check (size_bytes > 0 and size_bytes <= 10485760),   -- 10 MB
    constraint ck_documents_mime check (mime_type in
        ('application/pdf',
         'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
         'image/jpeg', 'image/png'))
);
create index ix_documents_lease on lease_documents (lease_id);

-- ===========================================================================
-- 7. BILLING  (US-22 to US-27)
-- ===========================================================================
create table lease_charges (
    id             bigint generated always as identity primary key,
    code           varchar(20)   not null default ('CHG-' || lpad(nextval('aero.seq_charge_code')::text, 4, '0')),
    lease_id       bigint        not null references leases (id),
    charge_type    varchar(30)   not null,
    rate           numeric(14,2) not null,
    frequency      varchar(10)   not null,
    effective_date date          not null,
    created_at     timestamptz   not null default now(),
    created_by     bigint references users (id),
    updated_at     timestamptz   not null default now(),
    updated_by     bigint references users (id),
    constraint uq_charges_code unique (code),
    constraint ck_charges_type check (charge_type in ('Base Lease Rate', 'Maintenance', 'Insurance', 'Other')),
    constraint ck_charges_rate check (rate > 0),
    constraint ck_charges_frequency check (frequency in ('Daily', 'Monthly'))
);
create index ix_charges_lease on lease_charges (lease_id);
create trigger trg_charges_updated before update on lease_charges
    for each row execute function fn_set_updated_at();

create table billing_records (
    id                  bigint generated always as identity primary key,
    code                varchar(20)   not null default ('BIL-' || lpad(nextval('aero.seq_billing_code')::text, 4, '0')),
    lease_id            bigint        not null references leases (id),
    period_start        date          not null,
    period_end          date          not null,
    amount              numeric(14,2),            -- may be empty only while the record is a Draft
    billing_date        date,                     -- may be empty only while the record is a Draft
    status              varchar(10)   not null default 'Draft',
    expected_amount     numeric(14,2),            -- snapshot taken when the record was saved
    variance            numeric(14,2) generated always as (amount - expected_amount) stored,
    cancellation_reason varchar(250),
    created_at          timestamptz   not null default now(),
    created_by          bigint references users (id),
    updated_at          timestamptz   not null default now(),
    updated_by          bigint references users (id),
    constraint uq_billing_code unique (code),
    constraint ck_billing_status check (status in ('Draft', 'Pending', 'Invoiced', 'Closed', 'Cancelled')),
    constraint ck_billing_period check (period_end >= period_start),
    constraint ck_billing_amount check (amount is null or amount > 0),
    constraint ck_billing_expected check (expected_amount is null or expected_amount >= 0),
    -- only Draft (and Cancelled) records may be incomplete
    constraint ck_billing_complete check (status in ('Draft', 'Cancelled')
        or (amount is not null and billing_date is not null)),
    constraint ck_billing_cancel_reason check (status <> 'Cancelled'
        or (cancellation_reason is not null and btrim(cancellation_reason) <> '')),
    -- duplicate / overlapping billing periods on one lease are not allowed (US-24)
    constraint ex_billing_no_overlap exclude using gist
        (lease_id with =, daterange(period_start, period_end, '[]') with &&)
        where (status <> 'Cancelled')
);
create index ix_billing_lease_status on billing_records (lease_id, status);
create index ix_billing_status       on billing_records (status);
create trigger trg_billing_updated before update on billing_records
    for each row execute function fn_set_updated_at();

create table billing_status_history (
    id          bigint generated always as identity primary key,
    billing_id  bigint      not null references billing_records (id),
    from_status varchar(10),
    to_status   varchar(10) not null,
    changed_at  timestamptz not null default now(),
    changed_by  bigint references users (id),
    reason      varchar(250),
    constraint ck_bsh_from check (from_status is null
        or from_status in ('Draft', 'Pending', 'Invoiced', 'Closed', 'Cancelled')),
    constraint ck_bsh_to check (to_status in ('Draft', 'Pending', 'Invoiced', 'Closed', 'Cancelled'))
);
create index ix_bsh_billing on billing_status_history (billing_id, changed_at);

create table billing_corrections (
    id           bigint generated always as identity primary key,
    billing_id   bigint       not null references billing_records (id),
    reason       varchar(250) not null,
    old_values   jsonb        not null,
    new_values   jsonb        not null,
    corrected_by bigint       not null references users (id),
    corrected_at timestamptz  not null default now(),
    constraint ck_corrections_reason check (btrim(reason) <> '')
);
create index ix_corrections_billing on billing_corrections (billing_id);

-- ===========================================================================
-- 8. NOTIFICATIONS, AUDIT AND MONITORING  (US-20, US-31, US-32)
-- ===========================================================================
create table notifications (
    id                bigint generated always as identity primary key,
    user_id           bigint       not null references users (id),
    lease_id          bigint       not null references leases (id),
    notification_type varchar(20)  not null,
    event_date        date         not null,
    message           varchar(300) not null,
    is_read           boolean      not null default false,
    read_at           timestamptz,
    created_at        timestamptz  not null default now(),
    constraint ck_notifications_type check (notification_type in
        ('Upcoming-30', 'Upcoming-15', 'Upcoming-7', 'Overdue')),
    constraint ck_notifications_read check (is_read = (read_at is not null)),
    -- one alert per recipient, lease, type and day: job re-runs never duplicate
    constraint uq_notifications_dedupe unique (user_id, lease_id, notification_type, event_date)
);
create index ix_notifications_user_unread on notifications (user_id, is_read);

create table audit_logs (
    id          bigint generated always as identity primary key,
    occurred_at timestamptz  not null default now(),
    user_id     bigint,                  -- deliberately no foreign key: the log must never be blocked
    user_name   varchar(100) not null,   -- copied in so history stays correct if the user changes
    role_name   varchar(30)  not null,
    action      varchar(40)  not null,
    entity_type varchar(30)  not null,
    entity_id   bigint,
    entity_code varchar(30),
    old_values  jsonb,
    new_values  jsonb,
    reason      varchar(250),
    ip_address  inet
);
create index ix_audit_time   on audit_logs (occurred_at desc);
create index ix_audit_user   on audit_logs (user_id, occurred_at desc);
create index ix_audit_entity on audit_logs (entity_type, entity_id);

create or replace function fn_audit_immutable() returns trigger
language plpgsql as $$
begin
    raise exception 'audit_logs is append-only: % is not allowed', tg_op
        using errcode = 'insufficient_privilege';
end;
$$;
create trigger trg_audit_no_change before update or delete on audit_logs
    for each row execute function fn_audit_immutable();
create trigger trg_audit_no_truncate before truncate on audit_logs
    for each statement execute function fn_audit_immutable();

create table system_error_logs (
    id          bigint generated always as identity primary key,
    occurred_at timestamptz  not null default now(),
    module      varchar(50)  not null,
    severity    varchar(10)  not null,
    message     varchar(500) not null,
    details     jsonb,
    constraint ck_error_severity check (severity in ('Info', 'Warning', 'Error', 'Critical'))
);
create index ix_errors_time on system_error_logs (occurred_at desc);
create index ix_errors_sev  on system_error_logs (severity);

create table downtime_events (
    id         bigint generated always as identity primary key,
    started_at timestamptz not null,
    ended_at   timestamptz,                  -- null = still ongoing
    note       varchar(250),
    constraint ck_downtime_range check (ended_at is null or ended_at > started_at)
);
create index ix_downtime_start on downtime_events (started_at desc);

create table app_settings (
    key         varchar(100) primary key,
    value       jsonb        not null,
    description varchar(250),
    updated_by  bigint references users (id),
    updated_at  timestamptz  not null default now()
);
create trigger trg_settings_updated before update on app_settings
    for each row execute function fn_set_updated_at();

-- ===========================================================================
-- 9. REFERENCE DATA (required for the application to work)
-- ===========================================================================
insert into roles (name, description) values
    ('Admin',            'Manages users, audit history and system monitoring'),
    ('Operations',       'Manages customers, assets, leases, documents and operational views'),
    ('Finance',          'Manages lease charges and billing records'),
    ('Business Manager', 'Reviews leases, utilization, overdue returns and billing summaries');

insert into app_settings (key, value, description) values
    ('currency',             '"USD"',                                 'Default currency for new leases'),
    ('duration_inclusive',   'true',                                  'Lease duration counts the end date (end - start + 1)'),
    ('due_for_return_days',  '30',                                    'Days before end date when a lease becomes Due for Return'),
    ('alert_days',           '[30, 15, 7]',                           'Days before end date that trigger an alert (allowed: 30, 15, 7)'),
    ('days_per_month',       '30',                                    'Divisor used to price Monthly charges for part periods'),
    ('password_min_length',  '8',                                     'Minimum password length'),
    ('reset_token_minutes',  '30',                                    'Password reset link validity'),
    ('page_size',            '10',                                    'Default rows per page'),
    ('document_max_bytes',   '10485760',                              'Maximum upload size (10 MB)'),
    ('document_types',       '["PDF", "DOCX", "JPG", "PNG"]',         'Allowed upload formats');

-- ===========================================================================
-- 10. BUSINESS-RULE TRIGGERS
-- ===========================================================================

-- 10.1 Billing may only be raised for eligible leases and inside the lease dates (US-24)
create or replace function fn_billing_validate() returns trigger
language plpgsql set search_path = aero, public as $$
declare
    l record;
begin
    select status, start_date, end_date into l from leases where id = new.lease_id;
    if l.status not in ('Active', 'Due for Return', 'Overdue', 'Closed') then
        raise exception 'Billing records require an Active, Due for Return, Overdue or Closed lease (lease is %)', l.status
            using errcode = 'check_violation';
    end if;
    if new.period_start < l.start_date or new.period_end > l.end_date then
        raise exception 'Billing period % to % must fall within the lease period % to %',
            new.period_start, new.period_end, l.start_date, l.end_date
            using errcode = 'check_violation';
    end if;
    return new;
end;
$$;
create trigger trg_billing_validate before insert or update of lease_id, period_start, period_end
    on billing_records for each row execute function fn_billing_validate();

-- 10.2 Charges cannot be added to a closed lease and cannot start before the lease (US-22)
-- 10.2 Charges cannot be added to a closed lease, must not antedate the lease start, and cannot be modified once billing exists (US-22)
create or replace function fn_charge_validate() returns trigger
language plpgsql set search_path = aero, public as $$
declare
    l record;
    has_b boolean;
begin
    select status, start_date into l from leases where id = new.lease_id;
    if l.status = 'Closed' then
        raise exception 'Charges cannot be added to or modified on a closed lease' using errcode = 'check_violation';
    end if;
    if new.effective_date < l.start_date then
        raise exception 'Effective date % is before the lease start date %', new.effective_date, l.start_date
            using errcode = 'check_violation';
    end if;
    if tg_op = 'UPDATE' then
        select exists(select 1 from billing_records where lease_id = new.lease_id and status <> 'Cancelled') into has_b;
        if has_b then
            raise exception 'Charge rates cannot be modified once billing records exist for this lease'
                using errcode = 'check_violation';
        end if;
    end if;
    return new;
end;
$$;
create trigger trg_charge_lease_open before insert or update on lease_charges
    for each row execute function fn_charge_validate();

-- 10.3 A customer with an open lease cannot be deactivated (US-08)
create or replace function fn_customer_deactivation_guard() returns trigger
language plpgsql set search_path = aero, public as $$
declare
    v_code varchar;
begin
    if new.status = 'Inactive' and old.status = 'Active' then
        select code into v_code from leases
         where customer_id = new.id and status <> 'Closed' limit 1;
        if v_code is not null then
            raise exception 'Customer % has an open lease (%) and cannot be deactivated', new.code, v_code
                using errcode = 'check_violation';
        end if;
    end if;
    return new;
end;
$$;
create trigger trg_customer_deactivation before update of status on customers
    for each row execute function fn_customer_deactivation_guard();

-- ===========================================================================
-- 11. CALCULATION FUNCTIONS
-- ===========================================================================
create or replace function fn_setting_text(p_key text) returns text
language sql stable set search_path = aero, public as $$
    select value #>> '{}' from app_settings where key = p_key;
$$;

-- Lease duration in days (US-16). Inclusive of the end date unless the setting says otherwise.
create or replace function fn_lease_duration_days(p_start date, p_end date) returns integer
language sql stable set search_path = aero, public as $$
    select (p_end - p_start)
           + case when coalesce(fn_setting_text('duration_inclusive'), 'true')::boolean then 1 else 0 end;
$$;

-- Expected billing for a period (US-23).
-- Daily charge   : rate x days in the period
-- Monthly charge : rate x (days / days_per_month)
-- Rounded half-up to 2 decimals.
create or replace function fn_expected_billing(p_lease_id bigint, p_start date, p_end date) returns numeric
language sql stable set search_path = aero, public as $$
    select coalesce(round(sum(
               case c.frequency
                   when 'Daily'   then c.rate * ((p_end - greatest(p_start, c.effective_date)) + 1)
                   when 'Monthly' then c.rate * (((p_end - greatest(p_start, c.effective_date)) + 1)::numeric
                                                 / coalesce(fn_setting_text('days_per_month')::numeric, 30))
               end), 2), 0)
      from lease_charges c
     where c.lease_id = p_lease_id
       and c.effective_date <= p_end;
$$;

-- Asset utilization for a date range (US-21): leased days / days in range
create or replace function fn_asset_utilization(p_from date, p_to date)
returns table (asset_id bigint, asset_code text, asset_name text, asset_type text, asset_status text,
               leased_days integer, available_days integer, utilization_pct numeric)
language sql stable set search_path = aero, public as $$
    select a.id, a.code::text, a.name::text, a.asset_type::text, a.status::text,
           x.leased_days::integer,
           (p_to - p_from + 1)::integer,
           round(100.0 * x.leased_days / (p_to - p_from + 1), 2)
      from assets a
      cross join lateral (
            select coalesce(sum(greatest(0,
                       least(case when l.status = 'Closed' then coalesce(l.actual_return_date, l.end_date)
                                  else l.end_date end, p_to)
                       - greatest(l.start_date, p_from) + 1)), 0) as leased_days
              from leases l
             where l.asset_id = a.id and l.status <> 'Draft'
      ) x
     order by a.code;
$$;

-- ===========================================================================
-- 12. SCHEDULED-JOB FUNCTIONS (run daily, e.g. with pg_cron or the app scheduler)
-- ===========================================================================

-- Moves leases through Draft -> Active -> Due for Return -> Overdue and records history.
-- Returns the number of leases changed.
create or replace function fn_refresh_lease_statuses(p_today date default current_date) returns integer
language plpgsql set search_path = aero, public as $$
declare
    r       record;
    v_new   text;
    v_count integer := 0;
    v_due   integer := coalesce(fn_setting_text('due_for_return_days')::integer, 30);
begin
    for r in select id, status, start_date, end_date, asset_id
               from leases where status <> 'Closed' for update
    loop
        if r.status = 'Draft' and r.start_date > p_today then
            continue;                                  -- not started yet
        end if;
        if r.end_date < p_today then
            v_new := 'Overdue';
        elsif r.end_date - p_today <= v_due then
            v_new := 'Due for Return';
        else
            v_new := 'Active';
        end if;
        if v_new <> r.status then
            update leases set status = v_new where id = r.id;
            insert into lease_status_history (lease_id, from_status, to_status, changed_by, note)
            values (r.id, r.status, v_new, null, 'Automatic daily status update');
            if r.status = 'Draft' then
                update assets set status = 'Leased' where id = r.asset_id;
            end if;
            v_count := v_count + 1;
        end if;
    end loop;
    return v_count;
end;
$$;

-- Creates upcoming-end and overdue alerts for the lease owner and all active Business Managers.
-- Safe to run repeatedly: the unique key prevents duplicates. Returns rows created.
create or replace function fn_generate_lease_notifications(p_today date default current_date) returns integer
language plpgsql set search_path = aero, public as $$
declare
    v_alerts integer[];
    v_rows   integer;
    v_total  integer := 0;
begin
    select array_agg(x::integer) into v_alerts
      from jsonb_array_elements_text((select value from app_settings where key = 'alert_days')) x;

    insert into notifications (user_id, lease_id, notification_type, event_date, message)
    select rcp.user_id, l.id, 'Upcoming-' || (l.end_date - p_today), p_today,
           format('Lease %s (%s) ends in %s days on %s.', l.code, a.name,
                  l.end_date - p_today, to_char(l.end_date, 'DD-Mon-YYYY'))
      from leases l
      join assets a on a.id = l.asset_id
      cross join lateral (
            select l.owner_user_id as user_id
            union
            select u.id from users u join roles r on r.id = u.role_id
             where r.name = 'Business Manager' and u.status = 'Active'
      ) rcp
     where l.status in ('Active', 'Due for Return')
       and (l.end_date - p_today) = any (v_alerts)
    on conflict do nothing;
    get diagnostics v_rows = row_count;
    v_total := v_total + v_rows;

    insert into notifications (user_id, lease_id, notification_type, event_date, message)
    select rcp.user_id, l.id, 'Overdue', p_today,
           format('Lease %s (%s) is overdue by %s days.', l.code, a.name, p_today - l.end_date)
      from leases l
      join assets a on a.id = l.asset_id
      cross join lateral (
            select l.owner_user_id as user_id
            union
            select u.id from users u join roles r on r.id = u.role_id
             where r.name = 'Business Manager' and u.status = 'Active'
      ) rcp
     where l.status not in ('Draft', 'Closed') and l.end_date < p_today
    on conflict do nothing;
    get diagnostics v_rows = row_count;
    v_total := v_total + v_rows;

    return v_total;
end;
$$;

-- ===========================================================================
-- 13. VIEWS (shared figures so every dashboard and report reconciles)
-- ===========================================================================
create or replace view v_lease_overview as
select l.id, l.code, l.status, l.start_date, l.end_date, l.currency,
       fn_lease_duration_days(l.start_date, l.end_date) as duration_days,
       c.id as customer_id, c.code as customer_code, c.name as customer_name,
       a.id as asset_id, a.code as asset_code, a.name as asset_name, a.asset_type,
       o.name as owner_name,
       l.actual_return_date, l.return_condition, l.closed_at,
       (l.status not in ('Draft', 'Closed') and l.end_date < current_date) as is_overdue,
       case when l.status not in ('Draft', 'Closed') and l.end_date < current_date
            then current_date - l.end_date else 0 end as days_overdue
  from leases l
  join customers c on c.id = l.customer_id
  join assets a    on a.id = l.asset_id
  join users o     on o.id = l.owner_user_id;

create or replace view v_overdue_leases as
select * from v_lease_overview where is_overdue order by days_overdue desc;

create or replace view v_billing_summary as
select status,
       count(*)                          as record_count,
       coalesce(sum(amount), 0)          as total_amount,
       coalesce(sum(expected_amount), 0) as total_expected,
       coalesce(sum(variance), 0)        as total_variance
  from billing_records
 group by status;

create or replace view v_pending_billing as
select b.id, b.code, b.lease_id, l.code as lease_code, c.id as customer_id, c.name as customer_name,
       b.period_start, b.period_end, b.amount, b.billing_date, b.status, b.expected_amount, b.created_at,
       (current_date - b.created_at::date) as days_pending,
       (b.amount is null or b.billing_date is null or b.expected_amount is null) as is_incomplete
  from billing_records b
  join leases l    on l.id = b.lease_id
  join customers c on c.id = l.customer_id
 where b.status <> 'Cancelled'
   and (b.status in ('Draft', 'Pending')
        or b.amount is null or b.billing_date is null or b.expected_amount is null);

-- ===========================================================================
-- 14. DATABASE ROLES AND PRIVILEGES
--     aero_app      : used by the application. No DELETE anywhere; history and audit
--                     tables are insert-only.
--     aero_readonly : reporting / support access.
--     Both are created without a login. Grant LOGIN and set a password separately,
--     e.g.  alter role aero_app login password '...';
-- ===========================================================================
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'aero_app') then
        create role aero_app nologin;
    end if;
    if not exists (select 1 from pg_roles where rolname = 'aero_readonly') then
        create role aero_readonly nologin;
    end if;
end;
$$;

grant usage on schema aero to aero_app, aero_readonly;
grant select, insert, update on all tables in schema aero to aero_app;
revoke update on audit_logs, lease_status_history, billing_status_history, billing_corrections,
                 system_error_logs, downtime_events, notifications from aero_app;
grant update (is_read, read_at) on notifications to aero_app;
grant update (ended_at, note) on downtime_events to aero_app;
grant usage, select on all sequences in schema aero to aero_app;
grant select on all tables in schema aero to aero_readonly;

commit;
