# Sistema electoral modular

Backend REST de una simulación electoral. En el Proyecto 2 conserva usuarios, elecciones, centros, mesas,
partidos, candidaturas y archivos; el empadronamiento, la votación y las notificaciones son servicios aparte.

- **Arquitectura:** monolito modular con Vertical Slice Architecture y Request-Endpoint-Response.
- **Persistencia:** PostgreSQL y Flyway.
- **Seguridad:** JWT.
- **Integraciones reales:** RENAP simulado y almacenamiento de objetos S3 (Silo).

**Documentación:** está en la carpeta [`docs/`](../docs/README.md) de la raíz.

## Requisitos

- Docker y Docker Compose.
- Para compilar y probar fuera de Docker: JDK 21 (el Maven Wrapper descarga Maven).
- Credenciales de RENAP entregadas por el curso.

## Arranque

El monolito arranca con el resto del sistema desde la carpeta raíz del repositorio; los pasos y la
publicación en Docker Hub están en el [README principal](../README.md).

- **Cuentas operativas:** con `INITIAL_USERS_ENABLED=true` y las variables `INITIAL_*`, se crean una
  sola vez al arrancar; un arranque posterior no sobrescribe contraseñas.
- **Migraciones:** Flyway migra el esquema al arrancar.

## Perfil de demostración y datos ficticios mínimos

El `compose.yaml` de la raíz arranca por defecto con `SPRING_PROFILES_ACTIVE=demo`. Con `INITIAL_USERS_ENABLED=true`
y las cuentas `INITIAL_*` definidas, la aplicación queda con los datos mínimos del enunciado **sin
ejecutar ningún script**:

- Flyway agrega `db/demo` y carga 51 cuentas de ciudadano, con CUI del RENAP del curso y la
  contraseña ficticia `hola123456`.
- Al terminar el arranque, `DemoElectionDataLoader` ejecuta `demo/eleccion-datos-minimos.sql` en una
  transacción y crea la elección `ELEC-CARGA-2027` completa y PUBLICADA:
  - 3 partidos aprobados, y solicitudes pendientes, observadas y rechazadas;
  - 39 centros y 39 mesas en 39 municipios de 6 departamentos;
  - el padrón, las papeletas, los resultados y los correos los cargan los otros servicios.
- Solo carga si la elección no existe, así que reiniciar no duplica nada.

Sin Docker (`.\mvnw.cmd spring-boot:run`), el perfil también se toma de `SPRING_PROFILES_ACTIVE` en
`.env`. Para arrancar sin datos de demostración, define `SPRING_PROFILES_ACTIVE=default` en `.env`. Tabla
completa en el [manual técnico](../docs/manual-tecnico.md#11-datos-ficticios) y detalle de las cuentas en
[request/README.md](../request/README.md#perfil-de-demostración).

## Colección de peticiones

- **Herramienta:** extensión **REST Client** de VS Code (archivos `.http` en [`request/`](../request/) de la raíz).
- **Orden de ejecución:**
  1. `request/00-flujo-completo-demostracion.http`: flujo completo de arriba hacia abajo, con casos
     positivos y negativos.
  2. Como alternativa, los archivos `flujo-*.http` por módulo, en el orden de la tabla de
     [request/README.md](../request/README.md#archivos-por-modulo).
- **Variables:** cada archivo hace su propio login y captura tokens e ids con `# @name`. Las variables
  no contienen secretos; solo hay que ajustar `@reviewerPassword` (y las credenciales del
  administrador si difieren) a tu `.env`, y poner los CUI reservados de RENAP que entrega el curso.
- **Base de datos:** el sistema admite una sola elección sin publicar, así que el flujo completo debe
  ejecutarse sobre una base sin otra elección en curso.

## Pruebas

```powershell
.\mvnw.cmd test            # unitarias y de API + reporte JaCoCo
.\mvnw.cmd clean verify    # además, integración con Testcontainers y verificación de cobertura (≥ 50 %)
```

- Las pruebas de integración requieren Docker.
- El reporte queda en `target/site/jacoco/index.html`.

## Almacenamiento de archivos

`STORAGE_PROVIDER=minio` (el valor de Compose) usa Silo mediante la API S3, con un bucket privado y
otro público.

- `GET /api/files?fileId=…` solo entrega logotipos y fotografías aprobados.
- `GET /api/v1/files?fileId=…` exige JWT. El representante accede a sus documentos; revisores y
  administradores, a cualquiera.
- Existe un adaptador de carpeta local (`STORAGE_PROVIDER=local`) como alternativa autorizada.

## Documentación

| Documento | Contenido |
|---|---|
| [Manual técnico](../docs/manual-tecnico.md) | Arquitectura, seguridad, resiliencia, configuración, datos ficticios y pruebas |
| [Propiedad de los datos](../docs/propiedad-de-datos.md) | Qué datos conserva el monolito |
| [Contratos de la API](../docs/contratos-api.md) | Endpoints, con los internos identificados |
| [Decisiones de arquitectura](../docs/README.md#decisiones-de-arquitectura-adr) | ADR |
| [Privacidad del voto](../docs/privacidad-del-voto.md) | Cómo se evita relacionar a un ciudadano con sus selecciones |
