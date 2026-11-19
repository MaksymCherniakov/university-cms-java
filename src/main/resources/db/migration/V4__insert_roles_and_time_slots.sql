-- Initial data that the application needs in every environment (SPEC section 5): the role names and the pair grid.

-- The rights of every role are defined in the application code; the table only has the names.
insert into roles (name)
values ('OWNER'),
       ('ADMIN'),
       ('STAFF'),
       ('TEACHER'),
       ('STUDENT');

-- The pair grid. Rule 8: the next pair starts not earlier than the end of the previous pair plus its break
-- (10 to 25 minutes), e.g. pair 1 ends at 10:00, break 15 min, pair 2 starts at 10:15.
insert into time_slots (pair_number, start_time, end_time, break_minutes)
values (1, '08:30', '10:00', 15),
       (2, '10:15', '11:45', 15),
       (3, '12:00', '13:30', 20),
       (4, '13:50', '15:20', 10),
       (5, '15:30', '17:00', 10),
       (6, '17:10', '18:40', 10);
