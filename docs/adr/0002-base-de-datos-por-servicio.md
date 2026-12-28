# ADR-0002: una base de datos por servicio en un mismo servidor PostgreSQL

- **Estado:** aceptado
- **Fecha:** 2026-12-24

## Contexto

Cada servicio debe tener su propia base de datos, con credenciales y migraciones propias. No se acepta
separar por esquemas de una misma base, como hacía el monolito. Sí se permite compartir el servidor.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Un esquema por servicio en una sola base | Sin cambios respecto al Proyecto 1 | No lo permite el enunciado. Una consulta puede cruzar esquemas |
| Un servidor PostgreSQL por servicio | Aislamiento total de recursos y fallos | Cuatro contenedores de base de datos en una sola máquina, más memoria y más respaldos |
| **Una base y un usuario por servicio en un solo servidor** | PostgreSQL no permite consultas entre bases. Cada usuario solo se conecta a la suya. Un solo contenedor | Si el servidor cae, caen todas las bases |

## Decisión

Un servidor PostgreSQL 16 con **cuatro bases y cuatro usuarios**:

| Servicio | Base | Usuario |
|---|---|---|
| `monolito-electora` | `elecciones` | `elecciones` |
| `empadronamiento` | `empadronamiento_db` | `empadronamiento` |
| `votacion` | `votacion_db` | `votacion` |
| `notificacion` | `notificacion_db` | `notificacion` |

Las crea `docker/postgres/create-databases.sh` la primera vez que arranca el contenedor. Las tablas las
crea Flyway desde cada servicio.

## Consecuencias

- **Positivas:** ningún servicio puede leer las tablas de otro, ni por error. Se comprobó en Docker que un
  usuario no puede entrar a la base de otro servicio.
- **Negativas:**
  - El servidor es un punto único de fallo.
  - Los identificadores de otro servicio (`user_id`, `electoral_table_id`) son lógicos: no hay claves
    foráneas que los validen.
- **Evolución:** separar los servidores solo requiere cambiar `DB_URL` de cada servicio.
