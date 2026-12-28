# ADR-0016: validar el JWT en los servicios extraídos con una biblioteca común

- **Estado:** aceptado
- **Fecha:** 2026-12-25

## Contexto

Además del Gateway, cada servicio debe validar la autenticación y la autorización, porque una petición
puede llegarle directamente. Los tres servicios extraídos necesitan las mismas reglas: `401` sin
credencial válida, `403` sin permiso, `@RequireRole` y separación entre usuarios y servicios.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Confiar en el Gateway | Sin código en los servicios | No lo permite el enunciado. Una petición directa entraría sin control |
| Copiar el código del monolito en cada servicio | Sin dependencias compartidas | Una corrección de seguridad se repite en tres lugares y es fácil olvidar uno |
| Spring Security como servidor de recursos | Estándar y mantenido | Otra forma de declarar permisos, distinta de la que ya usa el código |
| **Biblioteca común** | Una sola implementación y las mismas anotaciones en todos | Los servicios quedan ligados a su versión |

## Decisión

`empadronamiento`, `votacion` y `notificacion` usan la biblioteca **`common-security` 1.0.3** (JitPack).
Las rutas públicas de cada uno se declaran en `security.public.routes`; el resto exige token.

El monolito conserva su propio código de seguridad del Proyecto 1.

## Consecuencias

- **Positivas:** los servicios responden igual ante los mismos errores de acceso.
- **Negativas:**
  - Hay dos implementaciones: la de la biblioteca y la del monolito.
  - La biblioteca responde los `401` y `403` con un formato propio. Cada servicio los cambia a Problem
    Details con `SecurityProblemFilter`.
  - La primera compilación descarga la biblioteca de JitPack.
  - Una ruta pública mal escrita se ignora sin aviso. El efecto es seguro: la ruta queda protegida.
