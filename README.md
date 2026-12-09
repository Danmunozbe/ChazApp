# ChazApp 🌯

**Plataforma para gestionar pedidos de comida en las chazas de la Universidad Nacional de Colombia.**

Proyecto desarrollado para el curso **Ingeniería de Software I — Universidad Nacional de Colombia (UNAL)**.

ChazApp busca facilitar la consulta de menús y la gestión de pedidos en las chazas universitarias, permitiendo a los estudiantes realizar pedidos y a los vendedores administrarlos.

---

## Contenido

- [Estado del proyecto](#-estado-del-proyecto)
- [Funcionalidades](#-funcionalidades)
- [Estructura del proyecto](#-estructura-del-proyecto)
- [Arquitectura](#-arquitectura)
- [Tecnologías](#️-tecnologías)
- [Requisitos](#-requisitos)
- [Cómo ejecutar la aplicación web](#️-cómo-ejecutar-la-aplicación-web)
- [Cómo ejecutar las pruebas](#-cómo-ejecutar-las-pruebas)
- [Configuración y cuentas de demostración](#️-configuración-y-cuentas-de-demostración)
- [API REST](#-api-rest)
- [Solución de problemas](#-solución-de-problemas)
- [Equipo de desarrollo](#-equipo-de-desarrollo)

---

## Estado del proyecto

Actualmente, el repositorio contiene dos versiones:

- **Aplicación web:** versión principal construida con Spring Boot, Java, Thymeleaf, HTML, CSS y JavaScript.
- **Prototipo de escritorio:** versión anterior desarrollada en Java Swing, conservada en `oldFiles/` como referencia del desarrollo inicial.

---

## Funcionalidades

### Para los estudiantes

- Consultar las chazas disponibles en el campus.
- Visualizar los menús y productos organizados por categorías.
- Consultar la disponibilidad en tiempo real (el menú se refresca automáticamente) y los precios de los productos.
- Realizar pedidos con cantidades específicas desde la interfaz web.
- Recibir un PIN para identificar y reclamar el pedido.
- Hacer seguimiento del estado del pedido.

### Para los vendedores

- Iniciar sesión en su chaza, con bloqueo temporal de la cuenta tras varios intentos fallidos.
- Gestionar la cola de pedidos: avanzar su estado, marcarlos como listos y entregarlos.
- Validar el PIN del cliente al momento de la entrega.
- Administrar el menú: crear, editar y eliminar categorías y productos.
- Subir la imagen de cada producto.
- Actualizar la disponibilidad de los productos.

---

## Estructura del proyecto

```text
ChazApp/
├── .devcontainer/                  # Configuración de GitHub Codespaces
│
├── oldFiles/                       # Prototipo anterior de escritorio
│
├── Spring/                         # Nueva aplicación web
│   ├── .mvn/wrapper/               # Configuración del Maven Wrapper
│   ├── data/
│   │   └── chazapp.mv.db           # Base de datos H2 (desarrollo)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/ChazApp/ChazApp/
│   │   │   │   ├── negocio/        # Servicios, DTOs y excepciones
│   │   │   │   ├── persistencia/   # Entidades, repositorios y carga inicial
│   │   │   │   └── presentacion/   # Controladores web, API REST y seguridad
│   │   │   └── resources/
│   │   │       ├── db/             # Scripts SQL de datos iniciales
│   │   │       ├── static/         # CSS, JavaScript e imágenes
│   │   │       │   ├── css/        # Hojas de estilo (estilos.css)
│   │   │       │   ├── img/        # Logos, banners y fotos de productos
│   │   │       │   └── js/         # Lógica del cliente (app.js)
│   │   │       ├── templates/      # Plantillas HTML con Thymeleaf
│   │   │       │   ├── app.html
│   │   │       │   └── fragmentos.html
│   │   │       └── application.properties
│   │   └── test/
│   │       ├── java/               # Pruebas unitarias y de integración
│   │       └── resources/          # application-test.properties
│   ├── pom.xml                     # Dependencias y configuración Maven
│   ├── mvnw                        # Maven Wrapper para Linux / macOS
│   └── mvnw.cmd                    # Maven Wrapper para Windows
│
├── .gitignore
└── README.md
```

---

## Arquitectura

El backend sigue una **arquitectura en tres capas**, reflejada en los paquetes de `com.ChazApp.ChazApp`:

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Presentación | `presentacion` | Controladores web (`web`), API REST (`api`) y seguridad (`seguridad`) |
| Negocio | `negocio` | Reglas de negocio (`servicio`), objetos de transferencia (`dto`) y errores del dominio (`excepcion`) |
| Persistencia | `persistencia` | Entidades JPA, repositorios Spring Data y carga de datos iniciales |

El navegador carga una única página (`app.html`) y toda la interacción se hace con JavaScript (`app.js`) consumiendo la API REST.

---

## Tecnologías

### Aplicación web (Spring Boot)

| Tecnología | Uso |
|---|---|
| Java 21 | Lenguaje de programación |
| Spring Boot 4.1 | Framework principal |
| Maven | Gestión de dependencias y construcción |
| Spring MVC | Manejo de solicitudes web y endpoints REST |
| Spring Security | Autenticación de vendedores, roles y protección CSRF |
| Bean Validation | Validación de las solicitudes |
| Thymeleaf | Renderizado de vistas HTML |
| HTML5 / CSS3 | Estructura y estilos de la interfaz web |
| JavaScript | Interactividad en el cliente y consumo de la API |
| Spring Data JPA | Persistencia y acceso a datos |
| Hibernate | Mapeo objeto-relacional |
| H2 | Base de datos durante el desarrollo y las pruebas |
| Lombok | Reducción de código repetitivo |
| JUnit 5 / Mockito | Pruebas automatizadas |
| JaCoCo | Reporte de cobertura de las pruebas |

---

## Requisitos

Para ejecutar la aplicación web y las pruebas:

- Java JDK 21 o superior (con `JAVA_HOME` configurado o `java` disponible en el `PATH`).
- Git (para clonar el repositorio).
- Conexión a internet la primera vez, para que el Maven Wrapper descargue Maven y las dependencias.

> No necesitas instalar Maven: el proyecto incluye el Maven Wrapper (`mvnw` / `mvnw.cmd`).

---

## Cómo ejecutar la aplicación web

La versión actual se encuentra dentro de la carpeta `Spring/`.

### Windows

```powershell
# 1. Clonar el repositorio
git clone https://github.com/Danmunozbe/ChazApp.git

# 2. Entrar al proyecto Spring
cd ChazApp\Spring

# 3. Ejecutar la aplicación
.\mvnw.cmd spring-boot:run
```

### Linux / macOS 🍎

```bash
# 1. Clonar el repositorio
git clone https://github.com/Danmunozbe/ChazApp.git

# 2. Entrar al proyecto Spring
cd ChazApp/Spring

# 3. Dar permisos de ejecución al Maven Wrapper
chmod +x mvnw

# 4. Ejecutar la aplicación
./mvnw spring-boot:run
```

Una vez iniciada, acceder desde el navegador a:

**http://localhost:8080/**

### Consola de base de datos H2

Durante el desarrollo se utiliza H2 como base de datos, precargada con datos iniciales desde `Spring/src/main/resources/db/datos-iniciales.sql`.

La consola está disponible en:

**http://localhost:8080/h2-console**

Los datos de conexión se encuentran en `Spring/src/main/resources/application.properties` y los archivos de datos en `Spring/data`.

### Reiniciar la base de datos

Para volver al estado inicial, detén la aplicación y borra el contenido de la carpeta `Spring/data/`. Al iniciar de nuevo, la base se recrea y se cargan los datos iniciales. Ten en cuenta que esto también elimina las imágenes de productos subidas por los vendedores (`Spring/data/imagenes`).

---

## Cómo ejecutar las pruebas

Las pruebas automatizadas están en `Spring/src/test/` y usan JUnit y Mockito. Se ejecutan con el Maven Wrapper, **desde la carpeta `Spring/`**.

### Windows

```powershell
cd ChazApp\Spring
.\mvnw.cmd test
```

> En CMD (en lugar de PowerShell) usa `mvnw.cmd test`, sin el `.\`.

### Linux / macOS 🐧

```bash
cd ChazApp/Spring
./mvnw test
```

### Ejecutar una sola clase o un solo método

```powershell
.\mvnw.cmd test -Dtest=PedidoServiceTest
.\mvnw.cmd test -Dtest=PedidoServiceTest#nombreDelMetodo
```

### ¿Qué se prueba?

| Tipo | Clases | Qué verifican |
|---|---|---|
| Unitarias | `PedidoServiceTest`, `PedidoFlujoTest`, `ImagenServiceTest`, `VendedorBloqueoTest` | Lógica de negocio: pedidos, imágenes y bloqueo de cuenta del vendedor |
| Capa web | `ChazaApiControllerTest` | Endpoints REST (`@WebMvcTest`) |
| Integración | `PinUnicidadIntegrationTest`, `PedidoPersistenciaIntegrationTest`, `IncrementoNegocioIntegrationTests`, `ChazAppApplicationTests` | Persistencia y flujos completos con el contexto de Spring |

> Las pruebas de integración usan el perfil `test` (`Spring/src/test/resources/application-test.properties`) con una base H2 **en memoria**, por lo que **no modifican** la base de datos de desarrollo (`Spring/data/chazapp.mv.db`).

### Resultados y cobertura

- Reportes de las pruebas: `Spring/target/surefire-reports/`
- Reporte de cobertura (JaCoCo): `Spring/target/site/jacoco/index.html`, que se genera automáticamente al ejecutar `test`.

---

##  Configuración y cuentas de demostración

La configuración está en `Spring/src/main/resources/application.properties`.

| Propiedad | Descripción | Valor por defecto |
|---|---|---|
| `server.port` | Puerto HTTP | `8080` |
| `chazapp.menu.intervalo-refresco-ms` | Cada cuánto el menú consulta la disponibilidad | `5000` ms |
| `chazapp.datos-iniciales.enabled` | Carga los datos de demostración si la base está vacía | `true` |
| `chazapp.seguridad.max-intentos` | Intentos de login fallidos antes del bloqueo | `5` |
| `chazapp.seguridad.bloqueo-segundos` | Duración del bloqueo de la cuenta | `67` s |
| `chazapp.imagenes.directorio` | Carpeta donde se guardan las imágenes subidas | `./data/imagenes` |
| `spring.servlet.multipart.max-file-size` | Tamaño máximo por imagen | `2MB` |

### Cuentas de vendedor de demostración

| Chaza | Usuario | Contraseña (variable de entorno) |
|---|---|---|
| Burritos | `Chaza_burritos` | `CHAZAPP_PASSWORD_BURRITOS` | 'UNAL6767'
| Bowls | `Chaza_bowls` | `CHAZAPP_PASSWORD_BOWLS` | 'UNAL6769'
| Salchipapas | `Chaza_salchipapa` | `CHAZAPP_PASSWORD_SALCHIPAPAS` | 'UNAL0911 '

Las contraseñas por defecto están definidas en `application.properties` y solo deben usarse para desarrollo. Para cambiarlas, define las variables de entorno antes de iniciar la aplicación:

```powershell
# Windows (PowerShell)
$env:CHAZAPP_PASSWORD_BURRITOS = "mi-clave-segura"
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
export CHAZAPP_PASSWORD_BURRITOS="mi-clave-segura"
./mvnw spring-boot:run
```

---

##  API REST

Resumen de los endpoints principales. Los endpoints de `/api/vendedor/**` requieren haber iniciado sesión como vendedor (rol `VENDEDOR`); las peticiones que modifican datos usan protección CSRF (el token se obtiene en `/api/auth/csrf`).

### Públicos (estudiantes)

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/chazas` | Lista las chazas |
| `GET` | `/api/chazas/{id}/menu` | Menú de una chaza |
| `GET` | `/api/chazas/{id}/disponibilidad` | Disponibilidad actual de los productos |
| `POST` | `/api/compras` | Registra un pedido |
| `GET` | `/api/pedidos/seguimiento/{token}` | Consulta el estado de un pedido |

### Autenticación

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/auth/csrf` | Obtiene el token CSRF |
| `GET` | `/api/auth/sesion` | Consulta la sesión actual |
| `POST` | `/api/auth/login` | Inicia sesión como vendedor |
| `POST` | `/api/auth/logout` | Cierra sesión |

### Vendedor (requiere sesión)

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/vendedor/menu` | Menú de la chaza del vendedor |
| `POST` | `/api/vendedor/categorias` | Crea una categoría |
| `PUT` / `DELETE` | `/api/vendedor/categorias/{categoriaId}` | Edita / elimina una categoría |
| `POST` | `/api/vendedor/productos` | Crea un producto |
| `PUT` / `DELETE` | `/api/vendedor/productos/{productoId}` | Edita / elimina un producto |
| `PUT` | `/api/vendedor/productos/{productoId}/disponibilidad` | Cambia la disponibilidad |
| `POST` | `/api/vendedor/productos/{productoId}/imagen` | Sube la imagen del producto |
| `GET` | `/api/vendedor/cola` | Cola de pedidos |
| `POST` | `/api/vendedor/pedidos/{pedidoId}/avanzar` | Avanza el estado del pedido |
| `POST` | `/api/vendedor/pedidos/{pedidoId}/listo` | Marca el pedido como listo |
| `POST` | `/api/vendedor/entregas/validar` | Valida el PIN del cliente |
| `POST` | `/api/vendedor/pedidos/{pedidoId}/entregar` | Registra la entrega |

---

##  Solución de problemas

| Problema | Posible solución |
|---|---|
| `JAVA_HOME is not defined correctly` | Instala un JDK 21 y configura `JAVA_HOME`, o asegúrate de que `java -version` funcione en la terminal. |
| `Permission denied` al ejecutar `./mvnw` (Linux / macOS) | Ejecuta `chmod +x mvnw`. |
| `Port 8080 was already in use` | Cierra el proceso que usa el puerto o cambia `server.port` en `application.properties`. |
| `mvnw.cmd` no se reconoce en PowerShell | Asegúrate de estar en `Spring/` y de escribir `.\mvnw.cmd` (con `.\`). |
| Error al descargar Maven o dependencias | Verifica tu conexión a internet o la configuración de proxy. |
| La base de datos está bloqueada o corrupta | Detén la aplicación y borra `Spring/data/` (ver [Reiniciar la base de datos](#reiniciar-la-base-de-datos)). |

---

## Equipo de desarrollo

| Usuario |
|---|
| Danmunozbe |
| santiagomoralesmanrique |
| diego251307 |
| asanchezrob |

---

**Ingeniería de Software I — Universidad Nacional de Colombia**
