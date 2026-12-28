# ADR-0018: proteger con un circuit breaker la consulta del padrón

- **Estado:** aceptado
- **Fecha:** 2026-12-27

## Contexto

Durante la jornada, cada papeleta y cada voto consultan a `empadronamiento`. Si ese servicio no responde,
cada votante esperaría todos los reintentos y ocuparía un hilo y una conexión a la base. Muchos votantes a
la vez agotarían los recursos de `votacion`.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Solo tiempos máximos y reintentos | Ya existen | Cada petición vuelve a esperar aunque el servicio lleve minutos caído |
| Respuesta alternativa (*fallback*) | El usuario no ve un error | No hay un valor válido: aceptar un voto sin verificar el padrón rompe la regla principal |
| **Circuit breaker** | Con el servicio caído, responde de inmediato y le da tiempo de recuperarse | Rechaza peticiones durante unos segundos aunque el servicio ya haya vuelto |

## Decisión

Un **circuit breaker** de Resilience4j en la llamada `votacion → empadronamiento`:

| Parámetro | Valor | Variable |
|---|---|---|
| Llamadas observadas | 10 | `CIRCUIT_BREAKER_WINDOW_SIZE` |
| Mínimo para evaluar | 10 | `CIRCUIT_BREAKER_MINIMUM_CALLS` |
| Porcentaje de fallos que lo abre | 50 % | `CIRCUIT_BREAKER_FAILURE_RATE` |
| Tiempo abierto | 10 s | `CIRCUIT_BREAKER_OPEN_TIME` |
| Llamadas de prueba | 2 | `CIRCUIT_BREAKER_TRIAL_CALLS` |

Cuentan como fallo la falta de respuesta y los errores `5xx`. Un `4xx` no cuenta: el servicio está vivo.
Con el circuito abierto se responde `503` sin llamar y sin reintentar.

Cada reintento cuenta como una llamada: una petición fallida son 3 fallos. Con un mínimo bajo, una o dos
peticiones bastarían para abrirlo; por eso el mínimo es 10.

## Consecuencias

- **Positivas:** una caída de `empadronamiento` no arrastra a `votacion`. Se recupera sin intervención.
- **Negativas:** cada réplica de `votacion` tiene su propio circuito.
- Pruebas en `ResilienceTest`; la demostración está en [demostraciones.md](../demostraciones.md).
