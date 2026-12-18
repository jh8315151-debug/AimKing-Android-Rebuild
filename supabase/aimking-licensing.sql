-- AimKing replacement licensing backend (Supabase)
-- Run this entire file once in Supabase SQL Editor as project owner.
-- The Android app uses only the publishable/anon key. Never embed service_role.

create extension if not exists pgcrypto with schema extensions;

create table if not exists public.aimking_licenses (
    id uuid primary key default gen_random_uuid(),
    key_hash text not null unique,
    device_id text,
    activated_at timestamptz,
    revoked_at timestamptz,
    created_at timestamptz not null default now()
);

alter table public.aimking_licenses enable row level security;
revoke all on public.aimking_licenses from anon, authenticated;
grant usage on schema public to anon, authenticated;

create or replace function public.aimking_activate_license(p_license_key text, p_device_id text)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, extensions
as $$
declare
    v_hash text;
    v_device text;
    v_revoked timestamptz;
begin
    if p_license_key is null or length(regexp_replace(upper(p_license_key), '[^A-Z0-9]', '', 'g')) <> 15
       or p_device_id is null or length(p_device_id) < 16 or length(p_device_id) > 128 then
        return jsonb_build_object('ok', false, 'status', 'invalid_input');
    end if;

    v_hash := encode(extensions.digest(convert_to(upper(regexp_replace(p_license_key, '[^A-Za-z0-9]', '', 'g')), 'UTF8'), 'sha256'), 'hex');

    -- Row lock ensures two different devices cannot win simultaneous activation.
    select device_id, revoked_at into v_device, v_revoked
      from public.aimking_licenses
     where key_hash = v_hash
     for update;

    if not found then
        return jsonb_build_object('ok', false, 'status', 'invalid_key');
    end if;
    if v_revoked is not null then
        return jsonb_build_object('ok', false, 'status', 'revoked');
    end if;
    if v_device is not null and v_device <> p_device_id then
        return jsonb_build_object('ok', false, 'status', 'already_bound');
    end if;

    update public.aimking_licenses
       set device_id = p_device_id,
           activated_at = coalesce(activated_at, now())
     where key_hash = v_hash;

    return jsonb_build_object('ok', true, 'status', 'active');
end;
$$;

create or replace function public.aimking_check_license(p_device_id text)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
declare
    v_count integer;
begin
    if p_device_id is null or length(p_device_id) < 16 or length(p_device_id) > 128 then
        return jsonb_build_object('ok', false, 'status', 'invalid_device');
    end if;
    select count(*) into v_count
      from public.aimking_licenses
     where device_id = p_device_id and revoked_at is null;
    return jsonb_build_object('ok', v_count > 0, 'status', case when v_count > 0 then 'active' else 'inactive' end);
end;
$$;

revoke all on function public.aimking_activate_license(text, text) from public;
revoke all on function public.aimking_check_license(text) from public;
grant execute on function public.aimking_activate_license(text, text) to anon, authenticated;
grant execute on function public.aimking_check_license(text) to anon, authenticated;

-- Owner-only maintenance is performed in the Supabase SQL Editor.
-- To issue a license, first generate a 15-character key using a secure generator,
-- then run (replace YOUR-15-CHAR-KEY):
-- insert into public.aimking_licenses(key_hash)
-- values (encode(extensions.digest(convert_to(upper(regexp_replace('YOUR-15-CHAR-KEY', '[^A-Za-z0-9]', '', 'g')), 'UTF8'), 'sha256'), 'hex'));
