-- Datos de demostracion: SOLO se cargan con el perfil "demo" (application-demo.yaml agrega
-- classpath:db/demo a spring.flyway.locations). Nunca se ejecutan en el perfil por defecto.
--
-- Eleccion ELEC-CARGA-2027 publicada: papeleta con 42 candidaturas aprobadas, 30 participaciones, 30
-- papeletas y resultados DEFINITIVO calculados igual que CloseAndTallyUseCase.
--
-- Privacidad del voto: las participaciones y las papeletas estan en listas separadas y sin el mismo
-- orden, para que ni este archivo ni la base digan que voto cada ciudadano.
--
-- Los id desde 900001 son los que fija el monolito en sus datos demo: ningun servicio lee la base de otro.
-- Migracion repetible: no hace nada si los datos ya existen.

DO $demo$
BEGIN
IF EXISTS (SELECT 1 FROM election WHERE id = 900001 OR code = 'ELEC-CARGA-2027') THEN
    RETURN;
END IF;

-- ---------------------------------------------------------------- eleccion y papeleta
INSERT INTO election (id, code, name, start_date, end_date, state)
VALUES (900001, 'ELEC-CARGA-2027', 'Elecciones generales de carga 2027', '2027-04-11 07:00:00-06',
    '2027-04-11 17:00:00-06', 'PUBLICADA');

-- La foto la nombra el almacenamiento del monolito al subirla y aqui no se conoce; solo se usa en la
-- papeleta, que ya no se consulta en una eleccion publicada.
INSERT INTO election_candidacy (id, election_id, party_code, candidate_cui, public_office,
    municipality_code, department_code, photo_file_id)
SELECT d.id, 900001, d.party_code, d.candidate_cui, d.public_office, d.municipality_code,
       left(d.municipality_code, 2), 'demo/no-disponible.png'
FROM (VALUES
    (900001, 'PAR-DEMO-01', '0100155920907', 'PRESIDENCIA', NULL::varchar),
    (900002, 'PAR-DEMO-02', '0100292350914', 'PRESIDENCIA', NULL),
    (900003, 'PAR-DEMO-03', '2115539680915', 'PRESIDENCIA', NULL),
    (900004, 'PAR-DEMO-01', '2154010910916', 'ALCALDIA', '0905'),
    (900005, 'PAR-DEMO-02', '2192482140917', 'ALCALDIA', '0907'),
    (900006, 'PAR-DEMO-03', '2269424600919', 'ALCALDIA', '0102'),
    (900007, 'PAR-DEMO-01', '2346367060921', 'ALCALDIA', '0105'),
    (900008, 'PAR-DEMO-02', '2384838290922', 'ALCALDIA', '0914'),
    (900009, 'PAR-DEMO-03', '2461780750924', 'ALCALDIA', '0109'),
    (900010, 'PAR-DEMO-01', '2500251980901', 'ALCALDIA', '0110'),
    (900011, 'PAR-DEMO-02', '2538723210902', 'ALCALDIA', '0112'),
    (900012, 'PAR-DEMO-03', '2615665670904', 'ALCALDIA', '0113'),
    (900013, 'PAR-DEMO-01', '2654136900905', 'ALCALDIA', '0115'),
    (900014, 'PAR-DEMO-02', '2692608130906', 'ALCALDIA', '0116'),
    (900015, 'PAR-DEMO-03', '2731079360907', 'ALCALDIA', '0117'),
    (900016, 'PAR-DEMO-01', '2769550590908', 'ALCALDIA', '0101'),
    (900017, 'PAR-DEMO-02', '2808021820909', 'ALCALDIA', '0103'),
    (900018, 'PAR-DEMO-03', '2884964280101', 'ALCALDIA', '0104'),
    (900019, 'PAR-DEMO-01', '3000377970104', 'ALCALDIA', '0106'),
    (900020, 'PAR-DEMO-02', '3077320430106', 'ALCALDIA', '0107'),
    (900021, 'PAR-DEMO-03', '3192734120109', 'ALCALDIA', '0108'),
    (900022, 'PAR-DEMO-01', '3269676580111', 'ALCALDIA', '0111'),
    (900023, 'PAR-DEMO-02', '3308147810112', 'ALCALDIA', '0114'),
    (900024, 'PAR-DEMO-03', '3346619040113', 'ALCALDIA', '0201'),
    (900025, 'PAR-DEMO-01', '3423561500115', 'ALCALDIA', '0202'),
    (900026, 'PAR-DEMO-02', '3462032730116', 'ALCALDIA', '0203'),
    (900027, 'PAR-DEMO-03', '3500503960117', 'ALCALDIA', '0206'),
    (900028, 'PAR-DEMO-01', '3577446420102', 'ALCALDIA', '0208'),
    (900029, 'PAR-DEMO-02', '3615917650103', 'ALCALDIA', '0301'),
    (900030, 'PAR-DEMO-03', '3692860110105', 'ALCALDIA', '0302'),
    (900031, 'PAR-DEMO-01', '3769802570107', 'ALCALDIA', '0313'),
    (900032, 'PAR-DEMO-02', '3808273800108', 'ALCALDIA', '0315'),
    (900033, 'PAR-DEMO-03', '3962158720112', 'ALCALDIA', '0316'),
    (900034, 'PAR-DEMO-01', '4000629950113', 'ALCALDIA', '0404'),
    (900035, 'PAR-DEMO-02', '4039101180114', 'ALCALDIA', '0406'),
    (900036, 'PAR-DEMO-03', '4077572410115', 'ALCALDIA', '0407'),
    (900037, 'PAR-DEMO-01', '4116043640116', 'ALCALDIA', '0408'),
    (900038, 'PAR-DEMO-02', '4154514870117', 'ALCALDIA', '0409'),
    (900039, 'PAR-DEMO-03', '4231457330206', 'ALCALDIA', '0507'),
    (900040, 'PAR-DEMO-01', '4308399790208', 'ALCALDIA', '0509'),
    (900041, 'PAR-DEMO-02', '4346871020201', 'ALCALDIA', '0510'),
    (900042, 'PAR-DEMO-03', '4385342250202', 'ALCALDIA', '0511')
) AS d(id, party_code, candidate_cui, public_office, municipality_code);

-- ---------------------------------------------------------------- participacion
INSERT INTO voter_participation (election_id, user_id, electoral_table_id, voted_at)
SELECT 900001, d.user_id, d.electoral_table_id, d.voted_at
FROM (VALUES
    (900001, 900001, TIMESTAMPTZ '2027-04-11 08:00:00-06'),
    (900002, 900002, TIMESTAMPTZ '2027-04-11 08:10:00-06'),
    (900003, 900001, TIMESTAMPTZ '2027-04-11 08:20:00-06'),
    (900004, 900002, TIMESTAMPTZ '2027-04-11 08:30:00-06'),
    (900005, 900003, TIMESTAMPTZ '2027-04-11 08:40:00-06'),
    (900006, 900004, TIMESTAMPTZ '2027-04-11 08:50:00-06'),
    (900007, 900003, TIMESTAMPTZ '2027-04-11 09:00:00-06'),
    (900008, 900004, TIMESTAMPTZ '2027-04-11 09:10:00-06'),
    (900009, 900005, TIMESTAMPTZ '2027-04-11 09:20:00-06'),
    (900011, 900006, TIMESTAMPTZ '2027-04-11 09:30:00-06'),
    (900012, 900006, TIMESTAMPTZ '2027-04-11 09:40:00-06'),
    (900013, 900007, TIMESTAMPTZ '2027-04-11 09:50:00-06'),
    (900014, 900007, TIMESTAMPTZ '2027-04-11 10:00:00-06'),
    (900015, 900008, TIMESTAMPTZ '2027-04-11 10:10:00-06'),
    (900016, 900008, TIMESTAMPTZ '2027-04-11 10:20:00-06'),
    (900017, 900009, TIMESTAMPTZ '2027-04-11 10:30:00-06'),
    (900018, 900009, TIMESTAMPTZ '2027-04-11 10:40:00-06'),
    (900019, 900010, TIMESTAMPTZ '2027-04-11 10:50:00-06'),
    (900020, 900010, TIMESTAMPTZ '2027-04-11 11:00:00-06'),
    (900021, 900011, TIMESTAMPTZ '2027-04-11 11:10:00-06'),
    (900022, 900011, TIMESTAMPTZ '2027-04-11 11:20:00-06'),
    (900023, 900012, TIMESTAMPTZ '2027-04-11 11:30:00-06'),
    (900024, 900012, TIMESTAMPTZ '2027-04-11 11:40:00-06'),
    (900025, 900013, TIMESTAMPTZ '2027-04-11 11:50:00-06'),
    (900026, 900014, TIMESTAMPTZ '2027-04-11 12:00:00-06'),
    (900027, 900015, TIMESTAMPTZ '2027-04-11 12:10:00-06'),
    (900028, 900016, TIMESTAMPTZ '2027-04-11 12:20:00-06'),
    (900029, 900017, TIMESTAMPTZ '2027-04-11 12:30:00-06'),
    (900030, 900018, TIMESTAMPTZ '2027-04-11 12:40:00-06'),
    (900031, 900019, TIMESTAMPTZ '2027-04-11 12:50:00-06')
) AS d(user_id, electoral_table_id, voted_at);

-- ---------------------------------------------------------------- papeletas anonimas
-- presidency_id NULL = presidencia en blanco. La alcaldia es la unica candidatura del municipio.
CREATE TEMP TABLE demo_ballot ON COMMIT DROP AS
SELECT gen_random_uuid()::text AS ballot_token, d.municipality_code, d.presidency_id, d.mayor_blank
FROM (VALUES
    ('0101', 900003, FALSE),
    ('0102', 900001, TRUE),
    ('0102', NULL, FALSE),
    ('0103', NULL, FALSE),
    ('0104', 900002, FALSE),
    ('0105', 900002, FALSE),
    ('0105', 900003, FALSE),
    ('0106', 900001, FALSE),
    ('0107', 900003, TRUE),
    ('0108', 900002, FALSE),
    ('0109', 900001, FALSE),
    ('0109', 900001, FALSE),
    ('0110', 900001, FALSE),
    ('0110', 900002, FALSE),
    ('0111', 900001, FALSE),
    ('0112', 900003, TRUE),
    ('0112', NULL, FALSE),
    ('0113', 900001, FALSE),
    ('0113', 900002, FALSE),
    ('0115', 900002, FALSE),
    ('0115', 900003, FALSE),
    ('0116', 900001, FALSE),
    ('0116', 900001, TRUE),
    ('0117', 900001, FALSE),
    ('0117', 900002, FALSE),
    ('0905', 900001, FALSE),
    ('0905', 900001, FALSE),
    ('0907', 900002, FALSE),
    ('0907', 900003, FALSE),
    ('0914', 900002, FALSE)
) AS d(municipality_code, presidency_id, mayor_blank);

INSERT INTO ballot (ballot_token, election_id, municipality_code, created_at)
SELECT ballot_token, 900001, municipality_code, TIMESTAMPTZ '2027-04-11 00:00:00+00'
FROM demo_ballot
ORDER BY random();

INSERT INTO ballot_selection (ballot_id, public_office, candidacy_id, is_blank)
SELECT b.id, 'PRESIDENCIA', d.presidency_id, d.presidency_id IS NULL
FROM demo_ballot d
JOIN ballot b ON b.ballot_token = d.ballot_token
ORDER BY random();

INSERT INTO ballot_selection (ballot_id, public_office, candidacy_id, is_blank)
SELECT b.id, 'ALCALDIA', CASE WHEN d.mayor_blank THEN NULL ELSE c.id END, d.mayor_blank
FROM demo_ballot d
JOIN ballot b ON b.ballot_token = d.ballot_token
JOIN election_candidacy c ON c.election_id = 900001 AND c.public_office = 'ALCALDIA'
    AND c.municipality_code = d.municipality_code
ORDER BY random();

-- ---------------------------------------------------------------- resultados DEFINITIVO
-- Presidencia nacional, por departamento y por municipio, y alcaldia por municipio; porcentaje sobre
-- las papeletas del ambito, con 2 decimales.
CREATE TEMP TABLE demo_scope ON COMMIT DROP AS
SELECT 'PRESIDENCIA' AS public_office, 'NACIONAL' AS scope, 'NACIONAL' AS scope_code
UNION ALL
SELECT DISTINCT 'PRESIDENCIA', 'DEPARTAMENTAL', department_code
FROM election_candidacy WHERE election_id = 900001 AND public_office = 'ALCALDIA'
UNION ALL
SELECT o.public_office, 'MUNICIPAL', c.municipality_code
FROM election_candidacy c
CROSS JOIN (VALUES ('PRESIDENCIA'), ('ALCALDIA')) AS o(public_office)
WHERE c.election_id = 900001 AND c.public_office = 'ALCALDIA';

CREATE TEMP TABLE demo_scope_selection ON COMMIT DROP AS
SELECT s.public_office, s.scope, s.scope_code, bs.candidacy_id, bs.is_blank
FROM demo_scope s
JOIN ballot b ON b.election_id = 900001
    AND (s.scope = 'NACIONAL'
        OR (s.scope = 'DEPARTAMENTAL' AND left(b.municipality_code, 2) = s.scope_code)
        OR (s.scope = 'MUNICIPAL' AND b.municipality_code = s.scope_code))
JOIN ballot_selection bs ON bs.ballot_id = b.id AND bs.public_office = s.public_office;

INSERT INTO election_result (election_id, public_office, scope, scope_code, blank_votes, blank_percentage,
    total_votes, publication_state, calculated_at, published_at)
SELECT 900001, s.public_office, s.scope, s.scope_code, t.blank_votes,
       coalesce(round(t.blank_votes * 100.0 / nullif(t.total_votes, 0), 2), 0), t.total_votes,
       'DEFINITIVO', TIMESTAMPTZ '2027-04-11 17:00:00-06', TIMESTAMPTZ '2027-04-12 09:00:00-06'
FROM demo_scope s
CROSS JOIN LATERAL (
    SELECT count(*) AS total_votes, count(*) FILTER (WHERE x.is_blank) AS blank_votes
    FROM demo_scope_selection x
    WHERE x.public_office = s.public_office AND x.scope = s.scope AND x.scope_code = s.scope_code
) AS t;

INSERT INTO election_result_detail (election_result_id, candidacy_id, votes, percentage)
SELECT r.id, c.id, v.votes, coalesce(round(v.votes * 100.0 / nullif(r.total_votes, 0), 2), 0)
FROM election_result r
JOIN election_candidacy c ON c.election_id = r.election_id AND c.public_office = r.public_office
    AND (r.public_office = 'PRESIDENCIA' OR c.municipality_code = r.scope_code)
CROSS JOIN LATERAL (
    SELECT count(*) AS votes
    FROM demo_scope_selection x
    WHERE x.public_office = r.public_office AND x.scope = r.scope AND x.scope_code = r.scope_code
      AND x.candidacy_id = c.id
) AS v
WHERE r.election_id = 900001;
END
$demo$;
