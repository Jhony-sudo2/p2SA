# ADR-0014: integrar RENAP en cada servicio que valida ciudadanos

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

RENAP se consulta en el autorregistro y en las candidaturas (monolito) y en el empadronamiento. El
enunciado deja a criterio del estudiante dónde ubicar la integración.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Solo en el monolito, y los demás le preguntan | Un solo cliente y una sola credencial | El empadronamiento dependería del monolito para algo que no le pertenece, con dos saltos de red y dos tiempos de espera |
| Un servicio de RENAP | Punto único para límites de frecuencia | Otro servicio que operar, y todos dependerían de él |
| **Un adaptador en cada servicio que lo necesita** | Cada servicio decide con datos vigentes y sin intermediarios | El adaptador está repetido en dos servicios |

## Decisión

El monolito y `empadronamiento` tienen **cada uno su propio adaptador**, detrás de la interfaz `IRenap`, en
`integrations/renap`.

`empadronamiento` solo pide el alcance `citizens:read`. Los catálogos de departamentos y municipios se
siguen sincronizando solo en el monolito.

## Consecuencias

- **Positivas:** la consulta a RENAP no pasa por el monolito, y cada servicio pide solo los permisos que
  usa.
- **Negativas:**
  - `empadronamiento` sigue necesitando al monolito para obtener el CUI de la cuenta.
  - Un cambio en el contrato de RENAP se aplica en dos lugares.
  - Ambos servicios comparten el límite de frecuencia del mismo cliente OAuth2.
  - Los dos necesitan `RENAP_CLIENT_ID` y `RENAP_CLIENT_SECRET` para arrancar.
