-- Datos ficticios minimos del enunciado: eleccion ELEC-CARGA-2027 completa y PUBLICADA.
--
-- Lo ejecuta DemoElectionDataLoader (perfil demo) al arrancar la aplicacion, en una sola transaccion
-- y solo si la eleccion no existe; no hace falta ejecutar nada a mano. Requiere las 51 cuentas del
-- perfil demo (db/demo/R__demo_citizen_accounts.sql) y las cuentas iniciales de administrador y
-- revisor (INITIAL_USERS_ENABLED=true), que figuran como autores de los cambios de estado y revisiones.
--
-- Reproduce lo que hacia el antiguo script de carga por la API (mismos CUI del RENAP del curso,
-- fechas y decisiones), para que la base quede igual que si el flujo se hubiera ejecutado:
--   * 6 partidos: 3 APROBADO, 1 PENDIENTE, 1 OBSERVADO, 1 RECHAZADO (con historial de revision)
--   * 45 candidaturas: 3 presidencias y 39 alcaldias APROBADO, 1 PENDIENTE, 1 OBSERVADO, 1 RECHAZADO
--   * 39 centros y 39 mesas en 39 municipios de 6 departamentos; cada ciudadano queda en la
--     mesa del municipio donde reside segun RENAP
--
-- Solo carga lo que pertenece al monolito. El padron, las papeletas, los resultados y los correos de esta
-- eleccion los cargan las migraciones demo de empadronamiento, votacion y notificacion (db/demo).
-- Todas usan los mismos id fijos desde 900001; un id que cambie aqui debe cambiar tambien alla.
--
-- Marcadores que reemplaza el cargador con los archivos de ejemplo que sube a Silo/MinIO:
--   ${logo_publico}, ${logo_privado}, ${foto_publica}, ${foto_privada}, ${documento}
-- (al aprobar, la aplicacion publica el logo del partido y la foto de la candidatura).

-- ---------------------------------------------------------------- datos de entrada
-- empadronados: lugares que ya ocupan los empadronados que carga empadronamiento.
CREATE TEMP TABLE demo_municipio (orden INT, municipality_code VARCHAR(10), empadronados INT) ON COMMIT DROP;
INSERT INTO demo_municipio (orden, municipality_code, empadronados) VALUES
    (1, '0905', 2),
    (2, '0907', 2),
    (3, '0102', 2),
    (4, '0105', 2),
    (5, '0914', 1),
    (6, '0109', 2),
    (7, '0110', 2),
    (8, '0112', 2),
    (9, '0113', 2),
    (10, '0115', 2),
    (11, '0116', 2),
    (12, '0117', 2),
    (13, '0101', 1),
    (14, '0103', 1),
    (15, '0104', 1),
    (16, '0106', 1),
    (17, '0107', 1),
    (18, '0108', 1),
    (19, '0111', 1),
    (20, '0114', 1),
    (21, '0201', 1),
    (22, '0202', 1),
    (23, '0203', 1),
    (24, '0206', 1),
    (25, '0208', 1),
    (26, '0301', 1),
    (27, '0302', 1),
    (28, '0313', 1),
    (29, '0315', 1),
    (30, '0316', 1),
    (31, '0404', 1),
    (32, '0406', 1),
    (33, '0407', 1),
    (34, '0408', 1),
    (35, '0409', 1),
    (36, '0507', 1),
    (37, '0509', 1),
    (38, '0510', 1),
    (39, '0511', 1);

CREATE TEMP TABLE demo_partido (orden INT, name VARCHAR(100), acronym VARCHAR(10), representative_cui VARCHAR(20),
    state VARCHAR(20), reason TEXT) ON COMMIT DROP;
INSERT INTO demo_partido (orden, name, acronym, representative_cui, state, reason) VALUES
    (1, 'Partido Alianza Democratica', 'PAD', '0010043860905', 'APROBADO', NULL),
    (2, 'Movimiento Union Nacional', 'MUN', '2923435510102', 'APROBADO', NULL),
    (3, 'Frente Progresista Ciudadano', 'FPC', '3038849200105', 'APROBADO', NULL),
    (4, 'Partido Verde Comunitario', 'PVC', '3846745030109', 'PENDIENTE', NULL),
    (5, 'Coalicion Esperanza Rural', 'CER', '3231205350110', 'OBSERVADO', 'Falta el acta notarial de constitucion'),
    (6, 'Union Patriotica Independiente', 'UPI', '3885216260110', 'RECHAZADO', 'La documentacion no corresponde al partido');

CREATE TEMP TABLE demo_candidatura (orden INT, partido INT, candidate_cui VARCHAR(20), public_office VARCHAR(20),
    municipality_code VARCHAR(10), state VARCHAR(20), reason TEXT) ON COMMIT DROP;
INSERT INTO demo_candidatura (orden, partido, candidate_cui, public_office, municipality_code, state, reason) VALUES
    (1, 1, '0100155920907', 'PRESIDENCIA', NULL, 'APROBADO', NULL),
    (2, 2, '0100292350914', 'PRESIDENCIA', NULL, 'APROBADO', NULL),
    (3, 3, '2115539680915', 'PRESIDENCIA', NULL, 'APROBADO', NULL),
    (4, 1, '2154010910916', 'ALCALDIA', '0905', 'APROBADO', NULL),
    (5, 2, '2192482140917', 'ALCALDIA', '0907', 'APROBADO', NULL),
    (6, 3, '2269424600919', 'ALCALDIA', '0102', 'APROBADO', NULL),
    (7, 1, '2346367060921', 'ALCALDIA', '0105', 'APROBADO', NULL),
    (8, 2, '2384838290922', 'ALCALDIA', '0914', 'APROBADO', NULL),
    (9, 3, '2461780750924', 'ALCALDIA', '0109', 'APROBADO', NULL),
    (10, 1, '2500251980901', 'ALCALDIA', '0110', 'APROBADO', NULL),
    (11, 2, '2538723210902', 'ALCALDIA', '0112', 'APROBADO', NULL),
    (12, 3, '2615665670904', 'ALCALDIA', '0113', 'APROBADO', NULL),
    (13, 1, '2654136900905', 'ALCALDIA', '0115', 'APROBADO', NULL),
    (14, 2, '2692608130906', 'ALCALDIA', '0116', 'APROBADO', NULL),
    (15, 3, '2731079360907', 'ALCALDIA', '0117', 'APROBADO', NULL),
    (16, 1, '2769550590908', 'ALCALDIA', '0101', 'APROBADO', NULL),
    (17, 2, '2808021820909', 'ALCALDIA', '0103', 'APROBADO', NULL),
    (18, 3, '2884964280101', 'ALCALDIA', '0104', 'APROBADO', NULL),
    (19, 1, '3000377970104', 'ALCALDIA', '0106', 'APROBADO', NULL),
    (20, 2, '3077320430106', 'ALCALDIA', '0107', 'APROBADO', NULL),
    (21, 3, '3192734120109', 'ALCALDIA', '0108', 'APROBADO', NULL),
    (22, 1, '3269676580111', 'ALCALDIA', '0111', 'APROBADO', NULL),
    (23, 2, '3308147810112', 'ALCALDIA', '0114', 'APROBADO', NULL),
    (24, 3, '3346619040113', 'ALCALDIA', '0201', 'APROBADO', NULL),
    (25, 1, '3423561500115', 'ALCALDIA', '0202', 'APROBADO', NULL),
    (26, 2, '3462032730116', 'ALCALDIA', '0203', 'APROBADO', NULL),
    (27, 3, '3500503960117', 'ALCALDIA', '0206', 'APROBADO', NULL),
    (28, 1, '3577446420102', 'ALCALDIA', '0208', 'APROBADO', NULL),
    (29, 2, '3615917650103', 'ALCALDIA', '0301', 'APROBADO', NULL),
    (30, 3, '3692860110105', 'ALCALDIA', '0302', 'APROBADO', NULL),
    (31, 1, '3769802570107', 'ALCALDIA', '0313', 'APROBADO', NULL),
    (32, 2, '3808273800108', 'ALCALDIA', '0315', 'APROBADO', NULL),
    (33, 3, '3962158720112', 'ALCALDIA', '0316', 'APROBADO', NULL),
    (34, 1, '4000629950113', 'ALCALDIA', '0404', 'APROBADO', NULL),
    (35, 2, '4039101180114', 'ALCALDIA', '0406', 'APROBADO', NULL),
    (36, 3, '4077572410115', 'ALCALDIA', '0407', 'APROBADO', NULL),
    (37, 1, '4116043640116', 'ALCALDIA', '0408', 'APROBADO', NULL),
    (38, 2, '4154514870117', 'ALCALDIA', '0409', 'APROBADO', NULL),
    (39, 3, '4231457330206', 'ALCALDIA', '0507', 'APROBADO', NULL),
    (40, 1, '4308399790208', 'ALCALDIA', '0509', 'APROBADO', NULL),
    (41, 2, '4346871020201', 'ALCALDIA', '0510', 'APROBADO', NULL),
    (42, 3, '4385342250202', 'ALCALDIA', '0511', 'APROBADO', NULL),
    (43, 2, '4423813480203', 'ALCALDIA', '0905', 'PENDIENTE', NULL),
    (44, 3, '4500755940313', 'ALCALDIA', '0907', 'OBSERVADO', 'La fotografia no es legible'),
    (45, 1, '4577698400315', 'ALCALDIA', '0102', 'RECHAZADO', 'La constancia legal esta vencida');

-- ---------------------------------------------------------------- eleccion y calendario
INSERT INTO elections.elections (id, code, name, party_registration_deadline, candidacy_registration_deadline,
    voter_registration_deadline, start_date, end_date, state, created_at, updated_at, version)
VALUES (900001, 'ELEC-CARGA-2027', 'Elecciones generales de carga 2027', '2027-01-05 23:59:00-06',
    '2027-02-05 23:59:00-06', '2027-03-05 23:59:00-06', '2027-04-11 07:00:00-06', '2027-04-11 17:00:00-06',
    'PUBLICADA', '2026-12-20 08:00:00-06', '2027-04-12 09:00:00-06', 4);

CREATE TEMP TABLE demo_ref ON COMMIT DROP AS
SELECT e.id AS election_id,
       (SELECT min(u.id) FROM users.users u WHERE u.role = 'ADMIN') AS admin_id,
       (SELECT min(u.id) FROM users.users u WHERE u.role = 'REVIEWER') AS reviewer_id
FROM elections.elections e
WHERE e.code = 'ELEC-CARGA-2027';

INSERT INTO elections.election_change (election_id, previous_state, new_state, changed_at, changed_by_user_id)
SELECT r.election_id, c.previous_state, c.new_state, c.changed_at, r.admin_id
FROM demo_ref r
CROSS JOIN (VALUES
    (1, 'CONFIGURACION', 'PROGRAMADA', TIMESTAMPTZ '2027-02-06 08:00:00-06'),
    (2, 'PROGRAMADA', 'ABIERTA', TIMESTAMPTZ '2027-04-11 07:00:00-06'),
    (3, 'ABIERTA', 'CERRADA', TIMESTAMPTZ '2027-04-11 17:00:00-06'),
    (4, 'CERRADA', 'PUBLICADA', TIMESTAMPTZ '2027-04-12 09:00:00-06')
) AS c(orden, previous_state, new_state, changed_at)
ORDER BY c.orden;

-- ---------------------------------------------------------------- centros de votacion y mesas
INSERT INTO elections.polling_station (id, election_id, code, name, address, department_code, municipality_code,
    created_at)
SELECT 900000 + m.orden, r.election_id, 'CV-' || m.municipality_code || '-01',
       'Escuela Oficial Urbana Mixta ' || m.municipality_code,
       'Calle principal, municipio ' || m.municipality_code,
       left(m.municipality_code, 2), m.municipality_code, TIMESTAMPTZ '2026-12-21 09:00:00-06'
FROM demo_municipio m
CROSS JOIN demo_ref r
ORDER BY m.orden;

-- Capacidad 30; la columna guarda los lugares libres (cada empadronamiento la reduce en 1).
INSERT INTO elections.electoral_table (id, polling_station_id, code, capacity, created_at)
SELECT 900000 + m.orden, ps.id, 'MESA-01', 30 - m.empadronados,
       TIMESTAMPTZ '2026-12-21 09:30:00-06'
FROM demo_municipio m
JOIN elections.polling_station ps ON ps.municipality_code = m.municipality_code
JOIN demo_ref r ON r.election_id = ps.election_id
ORDER BY m.orden;

-- ---------------------------------------------------------------- partidos politicos
INSERT INTO elections.political_party (id, code, election_id, created_by_user_id, name, acronym, logo_file_id,
    documentation_file_id, phone, state, created_at, updated_at, version)
SELECT 900000 + p.orden, 'PAR-DEMO-0' || p.orden, r.election_id, u.id, p.name, p.acronym,
       CASE WHEN p.state = 'APROBADO' THEN '${logo_publico}' ELSE '${logo_privado}' END,
       '${documento}', (55552000 + p.orden - 1)::text, p.state, TIMESTAMPTZ '2027-01-02 10:00:00-06',
       CASE WHEN p.state = 'PENDIENTE' THEN NULL ELSE TIMESTAMPTZ '2027-01-03 09:00:00-06' END,
       CASE WHEN p.state = 'PENDIENTE' THEN 0 ELSE 1 END
FROM demo_partido p
JOIN users.users u ON u.cui = p.representative_cui
CROSS JOIN demo_ref r
ORDER BY p.orden;

INSERT INTO elections.review_history (political_party_id, previous_state, new_state, reason, reviewed_by_user_id,
    reviewed_at)
SELECT pp.id, 'PENDIENTE', p.state, p.reason, r.reviewer_id, TIMESTAMPTZ '2027-01-03 09:00:00-06'
FROM demo_partido p
JOIN demo_ref r ON TRUE
JOIN elections.political_party pp ON pp.election_id = r.election_id AND pp.acronym = p.acronym
WHERE p.state <> 'PENDIENTE'
ORDER BY p.orden;

-- ---------------------------------------------------------------- candidaturas
INSERT INTO elections.candidacy (id, election_id, political_party_id, created_by_user_id, candidate_cui, public_office,
    municipality_code, photo_file_id, legal_document_file_id, state, created_at, updated_at, version)
SELECT 900000 + c.orden, r.election_id, pp.id, pp.created_by_user_id, c.candidate_cui, c.public_office, c.municipality_code,
       CASE WHEN c.state = 'APROBADO' THEN '${foto_publica}' ELSE '${foto_privada}' END,
       '${documento}', c.state, TIMESTAMPTZ '2027-01-20 10:00:00-06',
       CASE WHEN c.state = 'PENDIENTE' THEN NULL ELSE TIMESTAMPTZ '2027-01-25 09:00:00-06' END,
       CASE WHEN c.state = 'PENDIENTE' THEN 0 ELSE 1 END
FROM demo_candidatura c
JOIN demo_partido p ON p.orden = c.partido
JOIN demo_ref r ON TRUE
JOIN elections.political_party pp ON pp.election_id = r.election_id AND pp.acronym = p.acronym
ORDER BY c.orden;

INSERT INTO elections.review_history (candidacy_id, previous_state, new_state, reason, reviewed_by_user_id,
    reviewed_at)
SELECT ca.id, 'PENDIENTE', c.state, c.reason, r.reviewer_id, TIMESTAMPTZ '2027-01-25 09:00:00-06'
FROM demo_candidatura c
JOIN demo_ref r ON TRUE
JOIN elections.candidacy ca ON ca.election_id = r.election_id AND ca.candidate_cui = c.candidate_cui
WHERE c.state <> 'PENDIENTE'
ORDER BY c.orden;
