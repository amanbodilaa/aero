-- ============================================================================
-- Aero Service Cost Optimization Platform
-- Script 03 : Bootstrap initial administrator
-- Run AFTER 01_create_schema.sql
-- ============================================================================

set search_path = aero, public;

insert into users (name, email, password_hash, role_id, status)
select 'System Administrator',
       'admin@aero.com',
       crypt('Admin@1234', gen_salt('bf', 8)),
       id,
       'Active'
  from roles
 where name = 'Admin'
on conflict (email) do nothing;
