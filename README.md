# Emulator Server API

[![SonarCloud](https://sonarcloud.io/images/project_badges/sonarcloud-black.svg)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=reliability_rating)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=security_rating)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=sqale_rating)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Technical Debt](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=sqale_index)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Bugs](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=bugs)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Vulnerabilities](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=vulnerabilities)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Code Smells](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=code_smells)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Duplicated Lines (%)](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=duplicated_lines_density)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Lines of Code](https://sonarcloud.io/api/project_badges/measure?project=jonnattangc_java.server&metric=ncloc)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)
[![Quality gate](https://sonarcloud.io/api/project_badges/quality_gate?project=jonnattangc_java.server)](https://sonarcloud.io/summary/new_code?id=jonnattangc_java.server)

---

## Resumen

Emulador de APIs de terceros construido para apoyar el desarrollo mobile y pruebas de integración. Expone endpoints REST que replican el comportamiento de servicios de pago, tokenización, autenticación y gestión de tarjetas, y persiste transacciones, tarjetas, usuarios y configuraciones en MySQL.

## Tecnologías

| Componente          | Versión  |
|---------------------|----------|
| Java                | 25       |
| Spring Boot         | 4.0.5    |
| Springdoc OpenAPI   | 3.3.0    |
| MySQL Connector     | 8.0.33   |
| Lombok              | 1.18.48  |
| BouncyCastle        | 1.70     |
| Apache HttpClient   | 4.5.14   |
| Log4j2              | 2.21.0   |
| JUnit               | 4.13.1   |
| Maven               | 3.9      |

## Arquitectura

Proyecto Maven multi-módulo:

| Módulo            | Responsabilidad                                                                 |
|-------------------|----------------------------------------------------------------------------------|
| `server.app`      | Aplicación Spring Boot. Controllers REST y punto de entrada (`Application.java`). |
| `server.services` | Lógica de negocio, configuración, seguridad, criptografía y utilidades.          |
| `server.dao`      | Repositorios Spring Data JPA.                                                    |
| `server.domain`   | Entidades JPA (`Card`, `Transaction`, `User`, `Device`, `Configuration`) y enums. |
| `server.json`     | DTOs de request/response y serialización Jackson.                                |

```
java.server/
├── server.app/          # Controllers y bootstrap Spring Boot
├── server.services/     # Servicios, configuración y utilidades
├── server.dao/          # Repositorios JPA
├── server.domain/       # Entidades y enums
├── server.json/         # DTOs
├── Dockerfile
├── docker-compose.yml
└── pom.xml              # POM raíz
```

## Endpoints

> Base path: `${CONTEXT}` (por defecto `/emulator`). Todos los ejemplos omiten el context path.

### Documentación interactiva

Con la aplicación en ejecución, la documentación OpenAPI y Swagger UI está disponible en:

- **Swagger UI:** `http://localhost:8050/emulator/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8050/emulator/v3/api-docs/api`
- **OpenAPI YAML:** `http://localhost:8050/emulator/v3/api-docs/api.yaml`
- **Actuator:** `http://localhost:8050/emulator/v3/api-docs/actuator`

La especificación incluye requests, responses, headers, parámetros y códigos de estado de todos los controladores. Para ejecutar `/door/open` o `/validate/{imei}` desde Swagger UI, presiona **Authorize** e ingresa el valor completo del header `Authorization` con el formato `Basic <MOBILE_AUTH_KEY>`.

### Condominio — Puertas y vecinos

| Método | Path               | Request                | Response                  | Descripción                                      |
|--------|--------------------|------------------------|---------------------------|--------------------------------------------------|
| POST   | `/door/open`       | `DoorRequestDTO`       | `DoorResponseDTO`         | Abre una puerta después de validar al vecino.    |
| GET    | `/validate/{imei}` | Header `Authorization` | `ValidateImeiResponseDTO` | Valida un dispositivo y obtiene sus datos.       |
| POST   | `/save`            | `NeighbourRequestDTO`  | `Boolean`                 | Registra un vecino y su dispositivo.             |

### Configuración dinámica — `/config`

| Método | Path              | Request                          | Response                          | Descripción                                   |
|--------|-------------------|----------------------------------|-----------------------------------|-----------------------------------------------|
| POST   | `/config/create`  | `AppConfigurationRequestDTO`     | `String`                          | Crea configuración para un endpoint.          |
| POST   | `/config/update`  | `AppConfigurationRequestDTO`     | `String`                          | Actualiza configuración existente.            |
| POST   | `/config/save`    | `AppConfigurationRequestDTO`     | `String`                          | Persiste la configuración.                    |
| GET    | `/config/list`    | —                                | `AppListConfigurationDTOResponse` | Lista todas las configuraciones.              |

### CXP (proxy ChileExpress) — `/cxp`

| Método | Path        | Request                 | Response            | Descripción                                              |
|--------|-------------|-------------------------|---------------------|----------------------------------------------------------|
| POST   | `/cxp/**`   | `HttpServletRequest`    | `ICxpResponse`      | Reenvía POST al backend CXP configurado dinámicamente.   |
| GET    | `/cxp/**`   | `HttpServletRequest`    | `String`            | Reenvía GET al backend CXP configurado dinámicamente.    |

### EDR — controlador unico `EdrController` (contexto `/edr`)

Un unico controlador emula todos los servicios externos que consume el backend EDR. Cada ruta conserva el path real del servicio, por lo que para usar el emulador basta con cambiar la baseurl de cada servicio al host del emulador (ver tabla mas abajo). Las respuestas siguen el contrato que el backend deserializa.

| Servicio | Metodo | Path (bajo `/edr`) | Descripcion |
|---|---|---|---|
| Login | POST | `/login/ticket`, `/login/beanuj`, `/login/tickettest` | Login de prueba TRT / TRJ |
| Login SWT | POST | `/sitefinity/Authenticate/SWT`, `/Sitefinity/Authenticate/SWT` | Ticket SWT (credenciales en form o headers) |
| OAuth / SSO | POST | `/connect/token` | access_token (client_credentials) |
| TecApi pagos | POST | `/pay/ptm/v1/authorizations`, `/pay/ptm/v1/voids` | Autorizar y reversar |
| TecApi pagos | GET | `/pay/ptm/v1/authorizations/status/**`, `/pay/ptm/v1/voids/status/**` | Estado de autorizacion y reversa |
| TecApi tokens | POST | `/tsp/ttm/v1/enrollments` (responde 201), `/tsp/ttm/v1/par/search` | Enrolar y buscar PAN |
| TecApi tokens | GET / POST | `/tsp/ttm/v1/tokens/{token}`, `.../acquired`, `.../delete`, `.../cryptograms` | Token |
| TecApi requestors | POST | `/pay/prm/v1/requestors/{id}/logon`, `/tsp/trm/v1/requestors/{id}/logon` | Logon (access_token en header) |
| EDG tarjetas (foods) | ANY | `/api/v1/foods/cards/**` | Consulta y acciones de tarjeta |
| EDG card-api v2 | POST | `/card-api/api/v2/cards/{cardDetail,activate-card,assign-pin,operations}` | Detalle, activacion, PIN y operaciones |
| EDG saldo | GET | `/card-balance/api/v2/beneficiary/{rut}/card/{digits}` | Saldo |
| EDG traspasos | GET / POST | `/api/v1/clients/{client}`, `/api/v1/clients/{client}/beneficiaries/{b}`, `/api/v1/foods/beneficiaries/{b}/cards/{d}/actions/transfers`, `/api/v1/transfer` | Limites, tarjeta, historial y traspaso |
| EDG comercios | GET | `/api/v1/affiliates/{code}`, `/api/v1/affiliates?name=`, `/api/v1/affiliates/{code}/payments` | Afiliados |
| Buscador comercios | POST | `/buscador-comercios-api/api/v1/auth/generate-exchange-token` | Token de busqueda |
| Notificaciones | POST | `/notification/api/v1/Email`, `/commerceapps/sendMail` | **No envia correo**: imprime el contenido en consola |
| MFA | POST | `/identity/api/v1/users/actions/request-authentication` | Genera OTP y lo **imprime en consola** |
| MFA | POST | `/identity/api/v1/users/actions/authenticate` | Valida el OTP impreso (400 si es incorrecto) |
| Softtoken | POST | `/soft-token-mapi/rest/checkValidOtpByUserId`, `/soft-token-mapi/rest/deleteIlcatIdByUserId` | Validacion y borrado de ILCAT |
| Commerce | POST | `/commerceapps/getToken` | Token emulado de aplicacion Commerce |

#### Configuracion del backend EDR (solo cambia el host)

Reemplaza el esquema y host del servicio por `http://TU_SERVIDOR:PUERTO/emulator/edr`, conservando el path original:

| Propiedad | Nuevo valor |
|---|---|
| `apitec.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr` |
| `edg.access-token.url`, `edg.transfer-amount.access-token.url`, `edg.pay-with-commerce-code.access-token.url`, `edg.notification-email.get-token.url`, `edg.mfa-request-authentication.connect-token.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/connect/token` |
| `edg.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/api/v1/foods/cards/` |
| `edg.url-get-base` | `http://TU_SERVIDOR:PUERTO/emulator/edr/card-api/api/v2/cards` |
| `edg.transfer-balance.base-url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/card-balance/api/v2/` |
| `edg.transfer-amount.base-url`, `edg.pay-with-commerce-code.base-url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/api/v1/` |
| `edg.notification-email.base-url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/notification/api/v1/Email` |
| `edg.mfa-request-authentication.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/identity/api/v1/users/actions/request-authentication` |
| `edg.mfa-validate-authentication.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/identity/api/v1/users/actions/authenticate` |
| `edg.authentication.ticket.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/sitefinity/Authenticate/SWT` |
| `edg.authentication.junaeb.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/Sitefinity/Authenticate/SWT` |
| `edg.flex-commerce-search-token.path` | `http://TU_SERVIDOR:PUERTO/emulator/edr/buscador-comercios-api/api/v1/auth/generate-exchange-token` |
| `softtoken.url` | `http://TU_SERVIDOR:PUERTO/emulator/edr/soft-token-mapi` |

No se emulan Firebase (Realtime Database / FCM), Kong ni el acceso directo a base de datos: usan SDKs o protocolos que no dependen solo de una baseurl HTTP.

### Página personal — `/page`

| Método | Path                 | Request                              | Response      | Descripción                          |
|--------|----------------------|--------------------------------------|---------------|--------------------------------------|
| POST   | `/page/users/save`   | `MultiValueMap` (form-urlencoded)    | `IEmulator`   | Registra un usuario nuevo (CORS).    |
| GET    | `/page/users`        | —                                    | `IEmulator`   | Lista los usuarios (CORS).           |

### Operación

| Método | Path               | Request | Response | Descripción                                  |
|--------|--------------------|---------|----------|----------------------------------------------|
| GET    | `/actuator/health` | —       | JSON     | Consulta el estado de salud de la aplicación. |

## Configuración

La aplicación selecciona su perfil activo mediante la variable `ENV` (`local`, `dev`, `prod`).

### Variables de entorno

| Variable     | Descripción                                     | Default       |
|--------------|-------------------------------------------------|---------------|
| `ENV`        | Perfil Spring activo.                           | `local` (`dev` en Docker) |
| `PORT`       | Puerto HTTP interno del servidor.               | `8050`        |
| `CONTEXT`    | Context path de la aplicación.                  | `/emulator`   |
| `BD_ADDR`    | Host MySQL.                                     | —             |
| `BD_PORT`    | Puerto MySQL.                                   | `3306`        |
| `BD_NAME`    | Nombre del esquema.                             | —             |
| `BD_USER`    | Usuario MySQL.                                  | —             |
| `BD_PASS`    | Password MySQL.                                 | —             |
| `LOG_LEVEL`  | Nivel de logging (`DEBUG`, `INFO`, ...).        | `INFO`        |
| `AES_KEY`    | Clave AES para cifrado.                         | —             |
| `MOBILE_AUTH_KEY` | Token compartido para autenticación móvil. | —             |
| `PQC_PRIVATE_KEY` | Llave privada ML-KEM-768 (PKCS#8 Base64). | —             |
| `PQC_KEY_ID` | Identificador de la llave pública publicada a la app. | —             |
| `PQC_AT_REST_KEY` | Llave AES-256 (32 bytes Base64) para cifrar `kem_secret` en reposo. | —             |

Para generar el par de llaves: `java -cp server.services/target/classes cl.jonnattan.emulator.utils.PqcKeyGeneratorTool` (requiere Java 25). Imprime la privada PKCS#8, la pública RAW (1184 bytes, va en `--dart-define=PQC_SERVER_PK`), el key id y una llave at-rest nueva. `/save` exige `kem_ct` y `key_id`; `/door/open` exige las cabeceras `X-Device-Hash`, `X-Timestamp`, `X-Nonce` y `X-Signature`.

### Persistencia

- JDBC URL: `jdbc:mysql://${BD_ADDR}:${BD_PORT}/${BD_NAME}?serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true&autoReconnect=true`
- Pool: HikariCP (`max-pool-size=10`, `connection-timeout=30s`).
- DDL: `hibernate.ddl-auto=update` en ambientes de desarrollo.
- Perfil `local` usa H2 en memoria.

## Ejecución

### Maven

```bash
export ENV=local
export PORT=8089
export CONTEXT=/emulator
export LOG_LEVEL=DEBUG
export AES_KEY=''
export BD_ADDR=localhost
export BD_PORT=3306
export BD_NAME=emulator
export BD_USER=emulator
export BD_PASS=''

mvn clean package
java -Xmx1024m -Xms512m -jar server.app/target/server.app-1.2.0-SNAPSHOT.jar
```

### Docker Compose (API y MySQL)

Requisitos: Docker con el plugin Compose v2. No se necesita Java ni Maven en el host.

```bash
cp .env.example .env
# Reemplaza todas las claves de ejemplo antes de iniciar los servicios.
docker compose up --build -d
docker compose ps
curl --fail http://localhost:8050/emulator/actuator/health
```

La API queda disponible en `http://localhost:8050/emulator` y MySQL solo es accesible desde la red interna de Compose. Los datos y logs usan volúmenes persistentes. El build multi-stage compila y ejecuta las pruebas con Java 25; la imagen final usa Eclipse Temurin 25 JRE sobre Alpine y un usuario sin privilegios.

Variables adicionales de Compose:

| Variable | Descripción | Default |
|----------|-------------|---------|
| `API_PORT` | Puerto publicado en el host. | `8050` |
| `BD_ROOT_PASSWORD` | Password root del MySQL incluido. | — |

Para detener los servicios sin borrar los datos:

```bash
docker compose down
```

Para ejecutar todas las pruebas con Java 25 sin instalar Maven:

```bash
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-25 mvn clean verify
```

## Seguridad

Consulta [SECURITY.md](./SECURITY.md) para la política de reporte de vulnerabilidades.

## Licencia

Ver [LICENSE](./LICENSE).
