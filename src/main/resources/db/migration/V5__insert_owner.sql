-- The OWNER account (SPEC section 2 and 5): the only way to create it. The email and the password come from the
-- environment variables OWNER_EMAIL and OWNER_PASSWORD (Flyway placeholders owner_email and owner_password, see
-- application.yaml), so they are not stored in the repository. The password is hashed here with BCrypt ($2a$),
-- which BCryptPasswordEncoder of Spring Security reads, so the database never keeps the password itself.
--
-- A migration runs only once. If OWNER_PASSWORD is empty when it runs, no OWNER is created (the tests and the CI
-- job do not need one), and the OWNER must be created by hand later. The values are put into ordinary SQL strings,
-- so the email and the password must not contain a single quote.
create extension if not exists pgcrypto;

with owner_user as (
    insert into users (email, password_hash, password_change_required, first_name, last_name, active)
    select lower(trim('${owner_email}')),
           crypt('${owner_password}', gen_salt('bf', 10)),
           false,
           'Main',
           'Owner',
           true
    where '${owner_password}' <> ''
    returning id)
insert
into user_roles (user_id, role_id)
select owner_user.id, roles.id
from owner_user
         cross join roles
where roles.name = 'OWNER';
