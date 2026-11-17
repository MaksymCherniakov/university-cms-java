create table roles
(

    id   bigint generated always as identity primary key,
    name varchar(50) not null,

    constraint uq_roles_name unique (name)

);

-- "user" is a reserved word in PostgreSQL, so the table for the entity User is called users.
create table users
(
    id                       bigint generated always as identity primary key,
    email                    varchar(255) not null,
    password_hash            varchar(255) not null,
    password_change_required boolean      not null default false,
    first_name               varchar(100) not null,
    last_name                varchar(100) not null,
    active                   boolean      not null default true,
    -- The application stores email trimmed and in lower case; the database rejects any other value.
    constraint ck_users_email_normalized check (email = lower(trim(email)))
);

-- Email is compared without regard to case.
create unique index uq_users_email_lower on users (lower(email));

create table user_roles
(

    user_id bigint not null,
    role_id bigint not null,

    primary key (user_id, role_id),

    constraint fk_user_roles_user foreign key (user_id) references users (id),
    constraint fk_user_roles_role foreign key (role_id) references roles (id)

);

create index idx_user_roles_role on user_roles (role_id);

-- A student belongs to at most one group, so group_id can be null.
-- Students are added in bulk, so ids come from a sequence: Hibernate reserves 50 ids at once
-- (allocationSize = 50 in the Student entity) and can batch the INSERT statements.
create sequence students_seq increment by 50;

create table students
(

    id       bigint primary key,
    user_id  bigint not null,
    group_id bigint,

    constraint uq_students_user unique (user_id),

    constraint fk_students_user     foreign key (user_id)   references users (id),
    constraint fk_students_group    foreign key (group_id)  references student_groups (id)

);

create index idx_students_group on students (group_id);

create table teachers
(

    id            bigint generated always as identity primary key,
    user_id       bigint not null,
    department_id bigint not null,

    constraint uq_teachers_user unique (user_id),

    constraint fk_teachers_user         foreign key (user_id)       references users (id),
    constraint fk_teachers_department   foreign key (department_id) references departments (id)

);

create index idx_teachers_department on teachers (department_id);
