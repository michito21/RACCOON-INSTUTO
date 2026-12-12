# RACCOON_INSTITUTO

Plataforma integral de gestión institucional educativa desarrollada con arquitectura modular, autenticación federada mediante OpenID Connect y personalización dinámica de la identidad visual.

## Descripción general

**RACCOON_INSTITUTO** centraliza la configuración institucional, el gobierno de identidad y acceso, y los futuros módulos académicos y administrativos de la institución educativa. El diseño prioriza la seguridad por defecto, el almacenamiento de tokens en el servidor (patrón BFF/sesión HTTP con cookies `HttpOnly`) y la evolución modular sobre una base de datos relacional versionada con Flyway.

## Arquitectura tecnológica

### Backend
- **Java 25**
- **Spring Boot** (4.2.x)
- **Spring Security** (OAuth2 Client / OpenID Connect, PKCE, protección CSRF, sesiones HTTP)
- **Spring Modulith** (organización modular por dominio: `core`, `seguridad`)
- **PostgreSQL** con acceso a datos mediante **Spring `JdbcClient`** y pool **HikariCP**
- **Flyway** con 5 migraciones aplicadas (`V1` a `V5`)

### Frontend
- **React 19** y **TypeScript**
- **Vite** (servidor de desarrollo con proxy hacia el backend y empaquetado)
- **Material UI (MUI)** con tema institucional dinámico
- **TanStack Query** para gestión de estado asíncrono y caché de consultas

### Identidad y acceso
- **Keycloak** como broker de identidad OpenID Connect
- **Microsoft 365 / Microsoft Entra ID** integrado como proveedor de identidad institucional mediante OpenID Connect

## Estructura de directorios

```text
RACCOON_INSTITUTO/
├── backend/                     # Aplicación Spring Boot (Java 25, Maven Wrapper)
│   ├── .mvn/                    # Configuración de Maven Wrapper
│   ├── mvnw / mvnw.cmd          # Scripts Maven Wrapper (Linux/macOS y Windows)
│   ├── pom.xml                  # Descriptor de dependencias y compilación Maven
│   └── src/
│       ├── main/
│       │   ├── java/            # Módulos core y seguridad
│       │   └── resources/
│       │       ├── application.properties
│       │       └── db/migration/ # Migraciones Flyway V1 a V5
│       └── test/                # Pruebas automatizadas del backend
├── frontend/                    # Aplicación SPA React + TypeScript + Vite
│   ├── public/                  # Activos públicos estáticos
│   ├── src/
│   │   ├── app/                 # Configuración de proveedores (QueryClient)
│   │   ├── features/            # Funcionalidades organizadas por dominio (core, seguridad)
│   │   ├── layouts/             # Plantillas administrativas
│   │   └── shared/              # Utilidades API y tema institucional dinámico
│   ├── package.json
│   ├── package-lock.json
│   └── vite.config.ts
├── .env.example                 # Plantilla de variables de entorno sin secretos
├── .gitattributes               # Normalización de finales de línea (Windows/Linux)
├── .gitignore                   # Exclusiones generales de Git
└── README.md
```

## Estado actual del desarrollo

Versión actual: **0.1.0-SNAPSHOT** (operativa en desarrollo).

### Capacidades implementadas
- **Autenticación institucional** mediante OpenID Connect con PKCE a través de Keycloak y Microsoft 365.
- **Acceso de contingencia local con MFA** (`pwd` + `otp`) para operación administrativa en caso de indisponibilidad del proveedor externo.
- **Autorización administrativa** respaldada en PostgreSQL (`seguridad.tb_usuario`, `tb_identidad`, `tb_rol`, `tb_usuario_rol`).
- **Configuración institucional** (estado de instalación y datos generales de la institución).
- **Personalización dinámica de la identidad visual** (nombre de plataforma, título del navegador, paleta de colores, logotipos claro/oscuro y favicon validados y recodificados en el servidor).

## Requisitos de ejecución

- **JDK 25** (para compilar y ejecutar el backend).
- **Node.js** LTS y **npm** (para dependencias y ejecución del frontend).
- **PostgreSQL** accesible con la base de datos configurada y soporte SSL si aplica.
- **Keycloak** con el realm `raccoon-instituto` y el cliente confidencial OIDC configurados.
- **Git** para control de versiones.

## Instrucciones generales de inicio

### 1. Configurar variables de entorno

Tomar como referencia [`.env.example`](.env.example) y definir las variables de entorno necesarias en la sesión o entorno de ejecución (sin almacenar secretos en el repositorio).

### 2. Iniciar el backend

Desde la carpeta `backend`:

**Windows (PowerShell):**
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**
```bash
cd backend
./mvnw spring-boot:run
```

El backend escucha por defecto en `http://127.0.0.1:8080` y aplica/valida automáticamente las migraciones Flyway al arrancar.

Para ejecutar las pruebas automatizadas del backend:
```powershell
cd backend
.\mvnw.cmd test
```

### 3. Iniciar el frontend

Desde la carpeta `frontend`:

```bash
cd frontend
npm install
npm run dev
```

El servidor de desarrollo de Vite escucha en `http://127.0.0.1:5173` y redirige las rutas `/api`, `/actuator`, `/oauth2`, `/login` y `/logout` hacia el backend local.

## Variables de entorno

Todas las credenciales y parámetros sensibles deben inyectarse mediante variables de entorno (ver [`.env.example`](.env.example)):

| Variable | Descripción | Valor por defecto en `application.properties` |
| --- | --- | --- |
| `SERVER_ADDRESS` | Dirección de enlace del servidor HTTP | `127.0.0.1` |
| `SERVER_PORT` | Puerto HTTP del backend | `8080` |
| `RACCOON_DB_HOST` | Host del servidor PostgreSQL | Definido en entorno de desarrollo |
| `RACCOON_DB_PORT` | Puerto de PostgreSQL | `5432` |
| `RACCOON_DB_USER` | Usuario de conexión a PostgreSQL | Definido en entorno de desarrollo |
| `RACCOON_DB_PASSWORD` | Contraseña de PostgreSQL (**obligatoria**) | Ninguno (requerida) |
| `RACCOON_PUBLIC_URL` | URL pública base de la aplicación | `http://127.0.0.1:5173` |
| `RACCOON_OIDC_CLIENT_ID` | Client ID registrado en Keycloak | `raccoon-web` |
| `RACCOON_OIDC_CLIENT_SECRET` | Client Secret OIDC (**obligatorio**) | Ninguno (requerida) |
| `RACCOON_OIDC_ISSUER_URI` | URI del emisor (issuer) del realm de Keycloak | `http://127.0.0.1:8180/realms/raccoon-instituto` |
| `RACCOON_COOKIE_SECURE` | Atributo `Secure` de la cookie `RACCOON_SESSION` | `false` (`true` en HTTPS/producción) |

## Integración con Keycloak y Microsoft 365

- El backend actúa como cliente confidencial **OpenID Connect** (`authorization_code` con **PKCE**) contra Keycloak.
- Keycloak federará la autenticación institucional con **Microsoft 365 / Microsoft Entra ID** mediante OpenID Connect.
- Existe un flujo de **acceso de contingencia** (`?modo=emergencia`) que omite el proveedor externo (`kc_idp_hint=""`) y exige autenticación local en Keycloak con **MFA** (`amr` conteniendo `pwd` y `otp`).
- Los tokens OIDC permanecen exclusivamente en el servidor asociados a la sesión HTTP (`RACCOON_SESSION`, `HttpOnly`, `SameSite=Lax`), y las operaciones de escritura exigen token **CSRF** (`X-CSRF-TOKEN`).
- El cierre de sesión ejecuta **OIDC RP-Initiated Logout**, invalidando la sesión local y eliminando la cookie de sesión.

## Estrategia de ramas

El repositorio utiliza dos ramas permanentes:

- **`main`**: contiene versiones estables de desarrollo listas para validación o liberación controlada.
- **`develop`**: rama principal de trabajo e integración continua para las siguientes funcionalidades.

## Consideraciones de seguridad

- Ninguna contraseña, `Client Secret`, token, certificado, clave privada, archivo `.env` real, volcado de base de datos ni dato personal real debe versionarse en el repositorio.
- Las rutas de API siguen el principio de denegación por defecto (`anyRequest().denyAll()`), habilitando únicamente endpoints explícitamente autorizados.
- Los recursos visuales públicos se validan, decodifican y recodifican en el servidor (solo PNG/JPEG, eliminando metadatos originales) y se entregan con `X-Content-Type-Options: nosniff`.
- El repositorio debe mantenerse **privado**.

## Pendientes técnicos conocidos

Los siguientes elementos se encuentran registrados para iteraciones posteriores (no modificados en esta publicación):

- Verificación de respuesta **HTTP 413** para imágenes demasiado grandes.
- Pruebas completas de **logotipo oscuro** y **favicon**.
- Pruebas adicionales de **autorización**.
- Separación futura de **credenciales PostgreSQL** para producción.
- Optimización futura del tamaño de los **paquetes JavaScript**.
