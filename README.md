# La CompuTienda – Backend (Spring Boot)

API REST de la tienda online **La CompuTienda**.
Proyecto de la asignatura *Desarrollo Fullstack II* – Evaluación Parcial 3.
Integrantes: Jonathan Canales · Michael Escobar · Elizabeth Cabrera.

Frontend (repositorio aparte): <https://github.com/ProyectoFullStack2/lacomputienda>

## Descripción del proyecto

Este backend entrega la información y aplica las reglas de negocio de la tienda: catálogo de productos y categorías,
usuarios con roles, compras (boletas) con cupones, formulario de contacto y autenticación con **JWT**.
El frontend (HTML + JavaScript) solo consume esta API con `fetch`; **no se conecta directamente a la base de datos**.

| Tecnología | Uso |
|---|---|
| Java 21 + Spring Boot 4.2 | API REST (`/api/v1/...`) |
| Spring Data JPA / Hibernate | Persistencia |
| **Supabase (PostgreSQL)** | Base de datos relacional |
| Spring Security + **JWT (HS256)** | Autenticación y autorización por roles |
| springdoc-openapi | Documentación **Swagger UI** |
| JUnit 5 + Mockito + MockMvc (H2 solo en pruebas) | Pruebas automáticas |
| Maven Wrapper (`mvnw`) | No necesitas instalar Maven |

---

## 1. Requisitos

- **JDK 21** (debe ser un **JDK**, no un JRE). Comprueba con `java -version`: debe decir `21`.
  Con **Java 8 o 17 el proyecto no arranca** (ver [Solución de problemas](#7-solución-de-problemas)).
- Un proyecto **Supabase** y su **contraseña de base de datos**
  (Supabase → *Project Settings → Database*; si la olvidaste, puedes resetearla ahí).
- Conexión a internet (el backend se conecta a Supabase).

Instalar el JDK 21 en Windows:

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
```

Luego deja `JAVA_HOME` apuntando al JDK 21 (se hace una sola vez; después cierra y abre de nuevo VS Code / la terminal):

```powershell
$jdk = (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory | Where-Object Name -like "jdk-21*" | Select-Object -First 1).FullName
[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk, "User")
$env:JAVA_HOME = $jdk
$env:Path = "$jdk\bin;$env:Path"
java -version
```

## 2. Configurar la conexión a Supabase

La clave de la base de datos **nunca se sube a GitHub**. Hay dos formas de entregarla:

### Opción A (recomendada): archivo local

1. Copia `src/main/resources/application-local.properties.example` como
   `src/main/resources/application-local.properties` (este archivo está en `.gitignore`).
2. Completa los valores:

| Propiedad | Qué poner |
|---|---|
| `spring.datasource.url` | `jdbc:postgresql://<HOST-DEL-POOLER>:5432/postgres` |
| `spring.datasource.username` | `postgres.<PROJECT-REF>` |
| `spring.datasource.password` | La clave de la base de datos |
| `app.jwt.secret` | Cadena propia de 32 o más caracteres |

El host y el usuario se copian desde Supabase → botón **Connect** → **Session pooler**.
Usa el *Session pooler* (funciona en redes IPv4, que es lo más común); la conexión *directa*
(`db.<ref>.supabase.co`) solo funciona con IPv6. Copia el host **exactamente como aparece**
(algunos proyectos usan `aws-0-...` y otros `aws-1-...`).

### Opción B: variables de entorno

| Variable | Descripción |
|---|---|
| `SUPABASE_DB_URL` | URL JDBC |
| `SUPABASE_DB_USER` | Usuario (`postgres.<PROJECT-REF>`) |
| `SUPABASE_DB_PASSWORD` | Clave de la base de datos |
| `JWT_SECRET` | Secreto para firmar JWT (≥ 32 caracteres) |
| `CORS_ALLOWED_ORIGINS` | Orígenes del frontend (opcional; por defecto cualquiera) |
| `PORT` | Puerto del servidor (opcional; por defecto `8080`) |

## 3. Ejecutar el backend

```powershell
# Windows (PowerShell) – las comillas son obligatorias
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

```bash
# Linux / macOS
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

> Si usas variables de entorno (opción B) no necesitas el perfil `local`.
> **No uses el botón ▷ del IDE** a menos que le agregues el perfil `local`: sin él intenta la conexión directa con la clave vacía.

**¿Cómo sé que funcionó?** La consola muestra `Started BackendApplication ...` y el proceso **queda corriendo**
(no cierres la terminal; para detenerlo usa `Ctrl + C`). Luego prueba:

- API: <http://localhost:8080/api/v1/productos>
- **Swagger UI:** <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

## 4. Conectar con el frontend

1. Deja el backend corriendo (puerto `8080`).
2. Abre el frontend con un servidor estático, por ejemplo **Live Server** de VS Code (puerto `5500`).
3. El frontend apunta a `http://localhost:8080/api/v1` (se cambia en un solo lugar: `API_BASE_URL` en `js/api.js`).
4. Inicia sesión con una cuenta de demostración.

CORS permite cualquier origen por defecto. Para restringirlo, define `CORS_ALLOWED_ORIGINS`
(ej: `http://127.0.0.1:5500,http://localhost:5500`).

### Usuarios iniciales (DataLoader)

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@gmail.com` | `ADMIN12D` |
| Vendedor (demo) | `vendedor@computienda.cl` | `VENDE123` |
| Cliente (demo) | `cliente@gmail.com` | `CLIENTE12` |

Las cuentas que ya existían en Supabase con la contraseña en **texto plano** siguen funcionando:
en su primer inicio de sesión el backend las convierte automáticamente a hash **BCrypt**.

> ⚠️ Son credenciales de demostración. Para producción cambia `app.seed.admin-password`,
> pon `app.seed.demo-users=false` y define un `JWT_SECRET` propio.

### Cupones disponibles

`TECH10` (10 %) · `COMPU20` (20 %) · `BIENVENIDO` (5 %). El backend valida el cupón y calcula el descuento.

## 5. Seguridad: roles y permisos

Autenticación stateless: `POST /api/v1/auth/login` devuelve un **JWT** que el frontend envía en
`Authorization: Bearer <token>`. Spring Security valida firma y expiración (120 minutos por defecto) en cada petición
y asigna el rol (`ROLE_ADMINISTRADOR`, `ROLE_VENDEDOR`, `ROLE_CLIENTE`).

| Recurso | Público | Cliente | Vendedor | Administrador |
|---|:-:|:-:|:-:|:-:|
| `POST /auth/login`, `POST /auth/registro` | ✅ | | | |
| `GET /productos`, `GET /productos/{id}`, `GET /categorias`, `GET /cupones/{codigo}` | ✅ | ✅ | ✅ | ✅ |
| `POST /contactos` (enviar mensaje) | ✅ | ✅ | ✅ | ✅ |
| `POST /boletas` (comprar) | | ✅ | ❌ | ✅ |
| `GET /boletas/mis-compras` | | ✅ | ✅ | ✅ |
| `GET /boletas/{id}` | | solo las suyas | ✅ | ✅ |
| `GET /boletas` (lista de órdenes) | | ❌ | ✅ | ✅ |
| `PUT /boletas/{id}/anular` | | ❌ | ❌ | ✅ |
| `POST/PUT/DELETE /productos` y `/categorias` | | ❌ | ❌ | ✅ |
| `/usuarios/**`, `GET /contactos` | | ❌ | ❌ | ✅ |

Sin token la API responde **401**; con un rol sin permiso responde **403**.

**Probar en Swagger:** ejecuta `POST /api/v1/auth/login`, copia el `token` de la respuesta,
pulsa **Authorize** y pégalo (sin la palabra `Bearer`).

**Validaciones del registro público:** correo `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`;
contraseña de 4 a 10 caracteres; RUN sin puntos ni guion (ej: `19011022K`). El registro **siempre** crea clientes.

## 6. Lógica de negocio y base de datos

### Reglas destacadas
- **Compra** (`BoletaService.crear`): transacción única; valida stock (con bloqueo de fila `SELECT … FOR UPDATE`),
  descuenta stock, congela el precio unitario, aplica el cupón y calcula subtotal, descuento y total **en el servidor**.
- **Anular boleta:** devuelve el stock de cada producto y no se puede anular dos veces.
- Un **cliente solo ve sus propias boletas**; el personal ve todas.
- No se puede eliminar un producto con ventas, una categoría con productos, un usuario con compras ni la propia cuenta;
  tampoco quitar el rol al último administrador.
- Contraseñas con **BCrypt**; nunca se devuelven en la API.
- Los errores devuelven un JSON uniforme (`message` y, en validaciones, `errores` por campo).

### Base de datos
- Hibernate (`ddl-auto=update`) **crea las tablas y columnas que falten**, sin borrar datos:
  `usuarios`, `categorias`, `productos`, `boletas`, `detalle_boletas`, `contactos`.
- El `DataLoader` inserta datos iniciales **solo si no existen**: categorías y productos de ejemplo únicamente
  cuando esas tablas están vacías, y los tres usuarios de demostración si faltan.
- Si la base ya existía con otro esquema, el catálogo que verás es el que ya está guardado.

**Si la base trae columnas extra obligatorias** (por ejemplo `activo` en usuarios y categorías, o `categoria` en productos)
que este backend no escribe, crear datos puede fallar con `null value in column ... violates not-null constraint`
(el backend responde 409). Se corrige en el *SQL Editor* de Supabase; las sentencias son seguras y se pueden repetir:

```sql
alter table usuarios   alter column activo set default true;
alter table categorias alter column activo set default true;
alter table categorias alter column created_at set default now();
alter table productos  alter column created_at set default now();
alter table productos  alter column categoria drop not null;
alter table boletas    alter column fecha_emision set default now();
```

Ajusta los nombres si el error que aparece menciona otra columna.

## 7. Solución de problemas

| Lo que ves | Causa | Solución |
|---|---|---|
| `UnsupportedClassVersionError ... up to 52.0` o `No compiler is provided ... JRE rather than a JDK` | La terminal usa Java 8 o un JRE | Instalar JDK 21 y fijar `JAVA_HOME` (ver [Requisitos](#1-requisitos)); verificar con `java -version` |
| `Unknown lifecycle phase ".run.profiles=local"` | PowerShell separó el argumento | Escribir `"-Dspring-boot.run.profiles=local"` entre comillas |
| `UnknownHostException` o `Network is unreachable` | No se activó el perfil `local`: usa la conexión directa (solo IPv6) | Arrancar con el perfil `local` |
| `FATAL: Tenant or user not found` | Host o usuario del pooler incorrectos, o proyecto pausado | Copiar host y usuario desde *Connect → Session pooler* |
| `password authentication failed` | La clave del archivo no es la actual | Resetearla en *Project Settings → Database* y actualizar el archivo |
| `Connection timed out` / `HikariPool ... Failed to initialize` | Proyecto pausado (plan gratis) o red que bloquea el puerto 5432 | Pulsar **Restore project** en Supabase; probar con otra red o el hotspot del celular |
| `null value in column ... violates not-null constraint` / error 409 al crear datos | Columnas obligatorias extra en la base | Ver sección *Base de datos* |
| `Port 8080 was already in use` | Otro programa usa el puerto | Cerrarlo, o arrancar con `$env:PORT=8081` y cambiar `API_BASE_URL` en el frontend |
| El frontend dice *"No se pudo conectar con el servidor"* | Backend apagado o URL distinta | Verificar que la terminal del backend siga corriendo y `API_BASE_URL` |

## 8. Pruebas

```powershell
.\mvnw.cmd test        # Linux / macOS: ./mvnw test
```

- `CuponServiceTest`, `ProductoServiceTest`, `BoletaServiceTest`, `AuthServiceTest`: lógica de negocio (Mockito).
- `SeguridadApiIntegrationTest`: API completa (Spring Security + JWT + BD H2 en memoria) verificando 401/403/200 por rol
  y el flujo de compra completo.
- Las pruebas usan el perfil `test` (H2): **no tocan Supabase**.

## 9. Estructura

```text
src/main/java/com/computienda/backend
├── config/        SecurityConfig, OpenApiConfig, DataLoader
├── controller/    Auth, Producto, Categoria, Usuario, Boleta, Cupon, Contacto
├── dto/           Requests / Responses (records con validaciones)
├── exception/     Excepciones de negocio + GlobalExceptionHandler (JSON uniforme)
├── model/         Usuario, Categoria, Producto, Boleta, DetalleBoleta, Contacto, Rol
├── repository/    Spring Data JPA
├── security/      JwtService
└── service/       Lógica de negocio
src/main/resources
├── application.properties                  # configuración general (sin claves)
└── application-local.properties.example    # plantilla de configuración local
```

Versionado de la API: todas las rutas cuelgan de **`/api/v1`**.
