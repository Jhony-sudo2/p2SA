-- Datos de demostracion: SOLO se cargan con el perfil "demo" (application-demo.yaml agrega
-- classpath:db/demo a spring.flyway.locations). Nunca se ejecutan en el perfil por defecto.
--
-- 13 notificaciones de ejemplo de la eleccion ELEC-CARGA-2027: revisiones y empadronamientos. Ninguna queda
-- PENDIENTE, asi que cargar estos datos no envia correos.
--
-- Los id desde 900001 son los que fija el monolito en sus datos demo: ningun servicio lee la base de otro.
-- Migracion repetible: no hace nada si los datos ya existen.

INSERT INTO notification (recipient_user_id, recipient_email, related_type, related_id, template, subject,
    body, status, attempts, created_at, last_attempt_at, failure_summary)
SELECT d.user_id, '${demo_email_local}+' || d.suffix || '@${demo_email_domain}', d.related_type, d.related_id,
       d.template, d.subject, d.body, d.status, d.attempts, d.created_at, d.created_at, d.failure_summary
FROM (VALUES
    (900001, '01', 'PARTY', '900001', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     'Se reviso tu partido politico (ID 900001). Estado: APROBADO.',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-03 09:00:00-06', NULL),
    (900005, '05', 'PARTY', '900002', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     'Se reviso tu partido politico (ID 900002). Estado: APROBADO.',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-03 09:00:00-06', NULL),
    (900006, '06', 'PARTY', '900003', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     'Se reviso tu partido politico (ID 900003). Estado: APROBADO.',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-03 09:00:00-06', NULL),
    (900013, '13', 'PARTY', '900005', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     E'Se reviso tu partido politico (ID 900005). Estado: OBSERVADO.\nMotivo: Falta el acta notarial de constitucion',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-03 09:00:00-06', NULL),
    (900014, '14', 'PARTY', '900006', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     E'Se reviso tu partido politico (ID 900006). Estado: RECHAZADO.\nMotivo: La documentacion no corresponde al partido',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-03 09:00:00-06', NULL),
    (900001, '01', 'CANDIDACY', '900001', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     'Se reviso tu candidatura (ID 900001). Estado: APROBADO.',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-25 09:00:00-06', NULL),
    (900006, '06', 'CANDIDACY', '900044', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     E'Se reviso tu candidatura (ID 900044). Estado: OBSERVADO.\nMotivo: La fotografia no es legible',
     'ENVIADA', 1, TIMESTAMPTZ '2027-01-25 09:00:00-06', NULL),
    (900001, '01', 'CANDIDACY', '900045', 'ELECTION_REVIEW_COMPLETED', 'Actualizacion de solicitud electoral',
     E'Se reviso tu candidatura (ID 900045). Estado: RECHAZADO.\nMotivo: La constancia legal esta vencida',
     'FALLIDA', 5, TIMESTAMPTZ '2027-01-25 09:00:00-06', 'MailSendException'),
    (900001, '01', 'ELECTORAL_REGISTRATION_CONFIRMED', '900001', 'ELECTORAL_REGISTRATION_CONFIRMED', 'Confirmación de empadronamiento electoral',
     E'Tu empadronamiento para la elección 900001 fue confirmado.\nCentro: CV-0905-01\nMesa: MESA-01\nFecha de asignación: 11/02/2027',
     'ENVIADA', 1, TIMESTAMPTZ '2027-02-11 00:00:00-06', NULL),
    (900002, '02', 'ELECTORAL_REGISTRATION_CONFIRMED', '900002', 'ELECTORAL_REGISTRATION_CONFIRMED', 'Confirmación de empadronamiento electoral',
     E'Tu empadronamiento para la elección 900001 fue confirmado.\nCentro: CV-0907-01\nMesa: MESA-01\nFecha de asignación: 12/02/2027',
     'ENVIADA', 1, TIMESTAMPTZ '2027-02-12 00:00:00-06', NULL),
    (900003, '03', 'ELECTORAL_REGISTRATION_CONFIRMED', '900003', 'ELECTORAL_REGISTRATION_CONFIRMED', 'Confirmación de empadronamiento electoral',
     E'Tu empadronamiento para la elección 900001 fue confirmado.\nCentro: CV-0905-01\nMesa: MESA-01\nFecha de asignación: 13/02/2027',
     'ENVIADA', 1, TIMESTAMPTZ '2027-02-13 00:00:00-06', NULL),
    (900004, '04', 'ELECTORAL_REGISTRATION_CONFIRMED', '900004', 'ELECTORAL_REGISTRATION_CONFIRMED', 'Confirmación de empadronamiento electoral',
     E'Tu empadronamiento para la elección 900001 fue confirmado.\nCentro: CV-0907-01\nMesa: MESA-01\nFecha de asignación: 14/02/2027',
     'ENVIADA', 1, TIMESTAMPTZ '2027-02-14 00:00:00-06', NULL),
    (900005, '05', 'ELECTORAL_REGISTRATION_CONFIRMED', '900005', 'ELECTORAL_REGISTRATION_CONFIRMED', 'Confirmación de empadronamiento electoral',
     E'Tu empadronamiento para la elección 900001 fue confirmado.\nCentro: CV-0102-01\nMesa: MESA-01\nFecha de asignación: 15/02/2027',
     'ENVIADA', 1, TIMESTAMPTZ '2027-02-15 00:00:00-06', NULL)
) AS d(user_id, suffix, related_type, related_id, template, subject, body, status, attempts, created_at,
    failure_summary)
WHERE NOT EXISTS (SELECT 1 FROM notification n
                  WHERE n.related_type = d.related_type AND n.related_id = d.related_id);
