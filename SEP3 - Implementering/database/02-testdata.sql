-- Testdata til walking skeleton. Vagterne ligger altid en uge frem i tiden.
-- Vagt 1 kræver dansk og børneattest og har tre ansøgere:
--   Anna   har begge kompetencer og er tilgængelig hele vagten  -> relevant
--   Bo     mangler dansk                                        -> ikke relevant (D1)
--   Cecilie er kun tilgængelig fra kl. 10                       -> ikke relevant (D2)

INSERT INTO bruger (id, navn, email, adgangskode_hash, rolle) VALUES
    (1, 'Strandskolen', 'kontor@strandskolen.dk', 'ikke-i-brug-i-skelet', 'ARBEJDSGIVER'),
    (2, 'Anna Andersen', 'anna@vikar.dk', 'ikke-i-brug-i-skelet', 'VIKAR'),
    (3, 'Bo Berg', 'bo@vikar.dk', 'ikke-i-brug-i-skelet', 'VIKAR'),
    (4, 'Cecilie Clausen', 'cecilie@vikar.dk', 'ikke-i-brug-i-skelet', 'VIKAR');

INSERT INTO kompetence (id, navn) VALUES
    (1, 'dansk'),
    (2, 'børneattest');

INSERT INTO vikar_kompetence (vikar_id, kompetence_id) VALUES
    (2, 1), (2, 2),
    (3, 2),
    (4, 1), (4, 2);

INSERT INTO tilgaengelighed (vikar_id, starttidspunkt, sluttidspunkt) VALUES
    (2, date_trunc('day', now()) + interval '7 days 7 hours', date_trunc('day', now()) + interval '7 days 17 hours'),
    (3, date_trunc('day', now()) + interval '7 days 7 hours', date_trunc('day', now()) + interval '7 days 17 hours'),
    (4, date_trunc('day', now()) + interval '7 days 10 hours', date_trunc('day', now()) + interval '7 days 17 hours');

INSERT INTO vagt (id, arbejdsgiver_id, starttidspunkt, sluttidspunkt, beskrivelse) VALUES
    (1, 1, date_trunc('day', now()) + interval '7 days 8 hours', date_trunc('day', now()) + interval '7 days 12 hours', 'Dansk i 4.b'),
    (2, 1, date_trunc('day', now()) + interval '8 days 8 hours', date_trunc('day', now()) + interval '8 days 14 hours', 'Matematik i 6.a');

INSERT INTO vagt_kompetencekrav (vagt_id, kompetence_id) VALUES
    (1, 1), (1, 2),
    (2, 2);

INSERT INTO ansoegning (vikar_id, vagt_id) VALUES
    (2, 1), (3, 1), (4, 1),
    (3, 2);

-- id'erne er sat manuelt, så sekvenserne skal fortsætte efter dem
SELECT setval('bruger_id_seq', (SELECT max(id) FROM bruger));
SELECT setval('kompetence_id_seq', (SELECT max(id) FROM kompetence));
SELECT setval('vagt_id_seq', (SELECT max(id) FROM vagt));
