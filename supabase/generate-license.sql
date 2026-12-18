-- Run this in the Supabase SQL Editor each time you need to issue one new license.
-- It stores only the SHA-256 hash and returns the plaintext key once in the result.
with entropy as (
    select extensions.gen_random_bytes(15) as bytes
),
generated as (
    select string_agg(
        substr('ABCDEFGHJKLMNPQRSTUVWXYZ23456789',
               (get_byte(bytes, position) % 32) + 1, 1),
        '' order by position
    ) as license_key
    from entropy
    cross join generate_series(0, 14) as position
),
inserted as (
    insert into public.aimking_licenses (key_hash)
    select encode(
        extensions.digest(convert_to(license_key, 'UTF8'), 'sha256'),
        'hex'
    )
    from generated
    returning id
)
select
    substr(license_key, 1, 5) || '-' ||
    substr(license_key, 6, 5) || '-' ||
    substr(license_key, 11, 5) as new_license_key,
    id as license_id
from generated
cross join inserted;
