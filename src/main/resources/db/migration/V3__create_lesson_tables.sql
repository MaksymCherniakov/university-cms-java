create table lesson_series
(

    id               bigint generated always as identity primary key,
    lesson_frequency varchar(20) not null,
    until_date       date        not null,

    constraint ck_lesson_series_lesson_frequency check (lesson_frequency in ('EVERY_WEEK', 'EVERY_TWO_WEEKS'))

);

-- A series creates many lessons at once, so ids come from a sequence: Hibernate reserves 50 ids at once
-- (allocationSize = 50 in the Lesson entity) and can batch the INSERT statements.
create sequence lessons_seq increment by 50;

create table lessons
(

    id           bigint primary key,
    subject_id   bigint      not null,
    teacher_id   bigint      not null,
    room_id      bigint      not null,
    time_slot_id bigint      not null,
    lesson_date  date        not null,
    cancelled    boolean     not null default false,
    type         varchar(20) not null,
    series_id    bigint,

    constraint fk_lessons_subject   foreign key (subject_id)    references subjects (id),
    constraint fk_lessons_teacher   foreign key (teacher_id)    references teachers (id),
    constraint fk_lessons_room      foreign key (room_id)       references rooms (id),
    constraint fk_lessons_time_slot foreign key (time_slot_id)  references time_slots (id),
    constraint fk_lessons_series    foreign key (series_id)     references lesson_series (id),

    constraint ck_lessons_type check (type in ('LECTURE', 'PRACTICE', 'LAB'))

);

-- A teacher and a room cannot have two lessons on the same date in the same pair.
-- A cancelled lesson does not count, so the pair is free.
create unique index uq_lessons_teacher_slot
    on lessons (teacher_id, lesson_date, time_slot_id)
    where not cancelled;

create unique index uq_lessons_room_slot
    on lessons (room_id, lesson_date, time_slot_id)
    where not cancelled;

-- Schedule pages filter lessons by date, teacher or room (cancelled lessons are shown too).
create index idx_lessons_date on lessons (lesson_date);
create index idx_lessons_teacher_date on lessons (teacher_id, lesson_date);
create index idx_lessons_room_date on lessons (room_id, lesson_date);
create index idx_lessons_subject on lessons (subject_id);
create index idx_lessons_time_slot on lessons (time_slot_id);
create index idx_lessons_series on lessons (series_id);

-- One lesson can be for several groups. "A group cannot have two lessons at the same time" and
-- "at least one group per lesson" cannot be expressed by a constraint here, so the service layer checks them.
create table lesson_groups
(

    lesson_id bigint not null,
    group_id  bigint not null,

    primary key (lesson_id, group_id),

    constraint fk_lesson_groups_lesson  foreign key (lesson_id) references lessons (id),
    constraint fk_lesson_groups_group   foreign key (group_id)  references student_groups (id)

);

create index idx_lesson_groups_group on lesson_groups (group_id);