# Privacidad del voto en la arquitectura distribuida

**Regla:** ninguna tabla, evento, log, encabezado ni reporte puede relacionar a un ciudadano con sus
selecciones, en ningún servicio.

## Qué sabe cada servicio

| Servicio | Sabe quién es el ciudadano | Sabe si votó | Sabe qué se votó |
|---|---|---|---|
| Monolito | Sí (cuenta, CUI) | No | No |
| `empadronamiento` | Id de usuario, mesa y municipio | No | No |
| `votacion` | Solo el id de usuario | Sí (`voter_participation`) | Sí, sin saber de quién (`ballot`) |
| `notificacion` | Id de usuario y correo | No | No |

`votacion` no guarda nombre, CUI ni correo del votante. Aun así es el único que tiene las dos mitades, y por
eso las medidas se concentran en él.

## Separación dentro de votación

| Registro | Tabla | Contenido |
|---|---|---|
| Participación (**quién**) | `voter_participation` | Elección, usuario, mesa y fecha del voto |
| Papeleta (**qué**) | `ballot` | Id aleatorio, token aleatorio, elección, municipio y día |
| Selección | `ballot_selection` | Cargo y candidatura, o voto en blanco |

`VotacionesPersistenceAdapter.saveParticipationAndAnonymousBallot` guarda las tres en la misma transacción
local, pero sin ninguna referencia entre participación y papeleta.

## Vías de relación y medidas

| Vía | Medida |
|---|---|
| Claves compartidas | `ballot` no guarda usuario, mesa ni id de participación. No hay clave foránea entre ambas |
| Orden de inserción | Los ids de papeleta y selección son aleatorios (`random_bigint_id()`), y el token es un UUID |
| Hora | `ballot.created_at` se trunca al día. La participación sí conserva la fecha y hora |
| Mesa | La papeleta guarda solo el municipio, necesario para contar la alcaldía |
| Respuesta de la API | `POST /votes` devuelve la elección y la fecha, nunca las selecciones. No hay endpoint para consultar un voto emitido |
| **Eventos** | Votar no publica ningún evento. `EleccionCerrada` lo publica el monolito, y `ResultadosDefinitivosPublicados` no lleva conteos |
| **Llamadas entre servicios** | `votacion` solo pide el empadronamiento por elección y usuario. `empadronamiento` nunca recibe selecciones |
| **Encabezados** | Entre servicios viajan el token de servicio, que no identifica al ciudadano, y `traceparent` |
| **Logs y traceId** | El `traceId` une las líneas de una petición en varios servicios. No revela el voto, porque ninguna línea contiene selecciones ni el cuerpo de la petición |
| **Gateway** | No registra el token ni el cuerpo de las peticiones |
| Colas de fallidos | Guardan el evento completo, y ningún evento contiene votos |
| Reportes | El escrutinio agrega por cargo, candidatura y ámbito. No se publican resultados por mesa |
| Correos | No se envía ninguno al votar |
| Datos ficticios | Las papeletas de demostración se insertan sin votante y en orden aleatorio |

## Consulta del padrón durante el voto

`empadronamiento` recibe una consulta cuando un ciudadano abre su papeleta y otra cuando vota. A partir de
ellas podría deducirse que alguien está votando, pero no qué eligió.

## Límites conocidos

- **Municipios con muy pocos votos.** Si todos votaron igual, el resultado municipal revela el voto de cada
  uno. Existe en cualquier escrutinio por municipio, que el enunciado exige.
- **Administrador de la base de datos.** Alguien con acceso directo a `votacion_db` que vigile las tablas
  mientras se vota podría relacionar una participación con la papeleta que aparece a la vez. Las medidas
  protegen los datos guardados, no contra quien observa el servidor en vivo.
- **Contenido en tránsito.** Dentro de la red de Docker, la comunicación es HTTP sin cifrar. En un
  despliegue real debe usarse TLS.
