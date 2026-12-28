# p2SA

Sistema electoral separado en microservicios: `gateway`, `eureka`, `monolito-electora`,
`empadronamiento`, `votacion` y `notificacion`.

## Arranque con Docker Compose

Requisitos: Docker y Docker Compose.

1. Copia `.env.example` como `.env` y complétalo. La clave JWT se puede generar con
   `openssl rand -base64 32`. Nunca subas `.env` a Git.
2. Desde esta carpeta, construye e inicia todo:

   ```powershell
   docker compose up -d --build
   ```

3. Comprueba que todos los servicios estén `healthy`:

   ```powershell
   docker compose ps
   ```

El gateway arranca al final y puede tardar unos segundos más en conocer los servicios registrados
en Eureka; mientras tanto responde con error.

| Qué | URL |
|---|---|
| API (única entrada) | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| Eureka | `http://localhost:8761` |
| RabbitMQ | `http://localhost:15672` |
| Consola de archivos | `http://localhost:9001` |

- **Bases de datos:** un solo servidor PostgreSQL con una base y un usuario por servicio. Los crea
  `docker/postgres/create-databases.sh` la primera vez y Flyway crea las tablas al arrancar.
- **Datos demo:** con `SPRING_PROFILES_ACTIVE=demo`, cada servicio carga su parte de la elección ficticia
  `ELEC-CARGA-2027` (50 empadronados, 30 papeletas, resultados publicados). El monolito además necesita
  `INITIAL_USERS_ENABLED=true` y las cuentas `INITIAL_*`. Los ciudadanos usan la contraseña `hola123456`.
- **Logs:** `docker compose logs -f votacion`. Son JSON con `traceId`.
- **Detener:** `docker compose down`. Con `-v` también borra los datos.

## Colección de peticiones

Los archivos `.http` están en [`request/`](request/) y se ejecutan con la extensión REST Client de VS Code
contra el gateway. Las instrucciones están en su [README](request/README.md).

## Imágenes en Docker Hub

Las seis imágenes se publican en la cuenta [`jhony19`](https://hub.docker.com/u/jhony19), con la etiqueta `2.0.0`:
`elecciones-gateway`, `elecciones-eureka`, `elecciones-monolito`, `elecciones-empadronamiento`,
`elecciones-votacion` y `elecciones-notificacion`.

Para usarlas, define en `.env`:

```properties
DOCKERHUB_USER=jhony19
IMAGE_VERSION=2.0.0
```


```powershell
# Publicar (requiere docker login)
docker compose build
docker compose push gateway eureka monolito empadronamiento votacion notificacion

# Arrancar desde las imágenes publicadas, sin compilar
docker compose pull
docker compose up -d --no-build
```
