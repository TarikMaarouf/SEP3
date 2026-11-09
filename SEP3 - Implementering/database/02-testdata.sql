-- Test data for the demo. The shifts are always one to two weeks ahead in time.
-- The data itself (names, competences, descriptions) is in Danish, as the users would enter it.
-- All users have the password Test1234 (stored as a BCrypt hash, NFR-03).
--
-- Shift 1 (Strandskolen) requires dansk and børneattest and has three applicants:
--   Anna    has both competences and is available for the whole shift -> relevant
--   Bo      lacks dansk                                               -> not relevant (D1)
--   Cecilie is only available from 10 o'clock                         -> not relevant (D2)
-- Shift 4 (Bakkeskolen) is assigned to Anna, so it is one of her upcoming shifts.

INSERT INTO app_user (id, name, email, password_hash, role) VALUES
    (1, 'Strandskolen', 'kontor@strandskolen.dk', '$2a$10$k79L/Rf984MOXsZxS6S0quX21puASqccfKZpTbisN3fVPdqBXYqAO', 'EMPLOYER'),
    (2, 'Anna Andersen', 'anna@vikar.dk', '$2a$10$k79L/Rf984MOXsZxS6S0quX21puASqccfKZpTbisN3fVPdqBXYqAO', 'SUBSTITUTE'),
    (3, 'Bo Berg', 'bo@vikar.dk', '$2a$10$k79L/Rf984MOXsZxS6S0quX21puASqccfKZpTbisN3fVPdqBXYqAO', 'SUBSTITUTE'),
    (4, 'Cecilie Clausen', 'cecilie@vikar.dk', '$2a$10$k79L/Rf984MOXsZxS6S0quX21puASqccfKZpTbisN3fVPdqBXYqAO', 'SUBSTITUTE'),
    (5, 'Bakkeskolen', 'kontor@bakkeskolen.dk', '$2a$10$k79L/Rf984MOXsZxS6S0quX21puASqccfKZpTbisN3fVPdqBXYqAO', 'EMPLOYER');

INSERT INTO competence (id, name) VALUES
    (1, 'dansk'),
    (2, 'børneattest'),
    (3, 'matematik'),
    (4, 'engelsk');

INSERT INTO substitute_competence (substitute_id, competence_id) VALUES
    (2, 1), (2, 2), (2, 4),
    (3, 2), (3, 3),
    (4, 1), (4, 2);

INSERT INTO availability (substitute_id, start_time, end_time) VALUES
    (2, date_trunc('day', now()) + interval '7 days 7 hours', date_trunc('day', now()) + interval '7 days 17 hours'),
    (2, date_trunc('day', now()) + interval '9 days 7 hours', date_trunc('day', now()) + interval '9 days 17 hours'),
    (3, date_trunc('day', now()) + interval '7 days 7 hours', date_trunc('day', now()) + interval '7 days 17 hours'),
    (3, date_trunc('day', now()) + interval '8 days 7 hours', date_trunc('day', now()) + interval '8 days 17 hours'),
    (4, date_trunc('day', now()) + interval '7 days 10 hours', date_trunc('day', now()) + interval '7 days 17 hours');

INSERT INTO shift (id, employer_id, start_time, end_time, description, status) VALUES
    (1, 1, date_trunc('day', now()) + interval '7 days 8 hours', date_trunc('day', now()) + interval '7 days 12 hours', 'Dansk i 4.b', 'OPEN'),
    (2, 1, date_trunc('day', now()) + interval '8 days 8 hours', date_trunc('day', now()) + interval '8 days 14 hours', 'Matematik i 6.a', 'OPEN'),
    (3, 5, date_trunc('day', now()) + interval '10 days 9 hours', date_trunc('day', now()) + interval '10 days 13 hours', 'Engelsk i 7.c', 'OPEN'),
    (4, 5, date_trunc('day', now()) + interval '9 days 8 hours', date_trunc('day', now()) + interval '9 days 15 hours', 'Dansk og læsebånd i 2.a', 'ASSIGNED');

INSERT INTO shift_required_competence (shift_id, competence_id) VALUES
    (1, 1), (1, 2),
    (2, 2), (2, 3),
    (3, 4),
    (4, 1);

INSERT INTO application (substitute_id, shift_id, status) VALUES
    (2, 1, 'PENDING'), (3, 1, 'PENDING'), (4, 1, 'PENDING'),
    (3, 2, 'PENDING'),
    (2, 4, 'APPROVED');

-- The ids are set manually, so the sequences must continue after them
SELECT setval('app_user_id_seq', (SELECT max(id) FROM app_user));
SELECT setval('competence_id_seq', (SELECT max(id) FROM competence));
SELECT setval('shift_id_seq', (SELECT max(id) FROM shift));
