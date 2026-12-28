# ADR-0024: poner en el dominio las reglas con invariantes

- **Estado:** aceptado
- **Fecha:** 2026-12-27

## Contexto

En el Proyecto 1 las reglas estaban en los casos de uso y algunas se repetían: el plazo de registro, el
formato del CUI y la edad mínima se comprobaban por separado al registrar y al corregir. La capacidad de la
mesa se protegía dentro de una consulta SQL. El enunciado pide un modelo de dominio rico, como mínimo, en
las reglas con invariantes.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Dejar las reglas en los casos de uso | Sin cambios | Cada caso de uso nuevo debe acordarse de la regla. No cumple el enunciado |
| Modelo rico en todo el sistema | Un solo estilo | Añade clases sin reglas que proteger, por ejemplo en las consultas o en los centros de votación |
| **Modelo rico solo donde hay invariantes** | Cada regla está en un solo lugar y se prueba sin base de datos | Conviven dos estilos |

## Decisión

El caso de uso carga los datos, llama al dominio y guarda. El dominio decide si la operación se permite.

| Regla | Clase | Servicio |
|---|---|---|
| Estados, calendario, plazos de registro y edad mínima del candidato | `Election` | monolito |
| Capacidad de la mesa | `ElectoralTable` | monolito |
| Revisión y corrección de partidos y candidaturas | `ReviewRequest` | monolito |
| Formato del CUI del candidato | `Cui` (value object) | monolito |
| Papeleta: una selección por cargo | `Ballot` | votacion |
| Horario de votación y cuándo se publican los resultados | `Election` | votacion |
| Paso de SIN_PUBLICAR a PRELIMINAR y a DEFINITIVO | `ResultsPublication` | votacion |
| Plazo de empadronamiento | `Election` | empadronamiento |
| Ciudadano habilitado y con 18 años el día de la elección | `Voter` | empadronamiento |
| Ejecución de la SAGA | `RegistrationSaga` | empadronamiento |
| Estados e intentos del correo | `Notification` y `RetryPolicy` | notificacion |

- Las clases de dominio no tienen setters y no usan Spring ni JPA.
- Si una regla necesita datos externos, el caso de uso los obtiene y el dominio la evalúa. Así funciona
  `SchedulingRequirements` al programar la elección.
- Una regla incumplida responde 409 y un dato inválido, 400.

No se aplica a las consultas, los usuarios, los territorios ni los centros de votación, que tienen pocas
reglas. Las reglas que dependen de otras filas, como los nombres únicos, siguen en el caso de uso y en las
restricciones de la base. El código de municipio no es un value object: lo valida el catálogo de territorios.

## Consecuencias

- **Positivas:**
  - Cambiar una regla es cambiar un método.
  - Las reglas se prueban con pruebas unitarias, sin Spring ni base de datos.
- **Negativas:**
  - Hay que convertir entre los datos guardados y el dominio (`toDomain` y `from`).
  - El dominio no evita por sí solo que dos operaciones cambien la misma fila a la vez. Por eso la mesa se
    bloquea al leerla y la base conserva `CHECK (capacity >= 0)`.
