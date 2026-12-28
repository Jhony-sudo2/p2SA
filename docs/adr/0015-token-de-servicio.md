# ADR-0015: autenticar las llamadas internas con un token firmado por quien llama

- **Estado:** aceptado
- **Fecha:** 2026-12-25

## Contexto

Las llamadas entre servicios deben autenticarse con una credencial que identifique al servicio, expire
pronto y tenga un rol propio. Algunas llamadas no tienen usuario: la compensación programada o la búsqueda
del correo al recibir un evento.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Propagar el token del usuario | Nada que emitir | No existe usuario en compensaciones ni eventos. Un usuario podría llamar a los endpoints internos |
| Token de servicio emitido por el monolito | Emisión centralizada | Una llamada más. Si el monolito cae, `votacion` tampoco puede llamar a `empadronamiento` |
| TLS mutuo | Identidad fuerte sin secreto compartido | Emitir y renovar certificados. Desproporcionado para el alcance |
| **Token firmado por el servicio que llama** | Sin llamadas adicionales. Funciona sin usuario | Todos comparten la clave de firma |

## Decisión

Cada servicio firma **su propio JWT** con el secreto compartido (`ServiceTokenIssuer`) y lo envía en cada
llamada interna (`ServiceFeignConfiguration`).

| Claim | Valor |
|---|---|
| `sub` | Nombre del servicio que llama |
| `type` | `SERVICE` |
| `exp` | 2 minutos |

Los endpoints `/internal/v1` solo aceptan tokens `SERVICE`; con un token de usuario, aunque sea
administrador, responden `403`. Los endpoints de usuario los rechazan porque no llevan usuario ni roles.

## Consecuencias

- **Positivas:** el interceptor se declara por cliente, no de forma global, así que el token nunca se
  envía a RENAP.
- **Negativas:** quien obtenga el secreto puede hacerse pasar por cualquier servicio. Se acepta porque el
  enunciado fija un secreto compartido, que se mantiene fuera de Git.
