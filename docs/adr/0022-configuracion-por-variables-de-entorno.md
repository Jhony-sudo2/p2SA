# ADR-0022: configurar los servicios con variables de entorno

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

La configuración debe ser externa, distinta por ambiente y sin secretos en Git. Spring Cloud Config Server
es opcional y no otorga puntos.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Config Server | Configuración centralizada e historial de cambios | Otro servicio del que dependen todos para arrancar. Los secretos necesitan cifrado aparte |
| Un perfil de Spring por ambiente, en Git | Sencillo | Los secretos quedarían en el repositorio |
| **Variables de entorno** | Sin infraestructura adicional. Docker Compose las entrega desde un archivo ignorado por Git | Cambiar un valor requiere reiniciar el servicio |

## Decisión

Toda la configuración que cambia entre ambientes se lee de **variables de entorno**. Los valores por defecto
de `application.yaml` solo sirven para ejecutar en local; los secretos de RENAP, SMTP y JWT no tienen valor.

- `.env.example` en la raíz documenta las variables de Compose; cada servicio tiene el suyo para ejecutarlo
  por separado.
- `.env` está en `.gitignore`.

## Consecuencias

- **Positivas:** la misma imagen de Docker sirve en cualquier ambiente.
- **Negativas:**
  - Los valores que comparten varios servicios, como `JWT_SECRET_KEY`, deben coincidir. Compose lo resuelve
    porque los toma del mismo archivo.
  - Una variable nueva debe agregarse también a `compose.yaml` para que llegue al contenedor.
