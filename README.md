# Konticket - API REST para Venta de Boletos de Eventos

API RESTful stateless desarrollada con Spring Boot para soportar las operaciones del storefront de Konticket. El diseño de los endpoints responde directamente a las vistas y acciones del cliente (exploración de catálogo, detalle de evento, selección de zonas/asientos, cotización en tiempo real, checkout y confirmación de compra), implementando transferencia mediante DTOs, validaciones de entrada, manejo centralizado de errores y seguridad basada en JWT.

---

## Tecnologías Utilizadas

* **Lenguaje:** Java 17
* **Framework:** Spring Boot 3.x (Spring Web, Spring Data JPA, Spring Security)
* **Autenticación y Seguridad:** JSON Web Tokens (JJWT) con firma HMAC-SHA256 y cifrado de contraseñas con BCrypt
* **Base de Datos:** MySQL Server 8.0
* **Validación:** Jakarta Bean Validation (`@Valid`)
* **Gestor de Dependencias:** Maven
* **Pruebas de API:** Postman (Collection v2.1 y Environment)

---

## Arquitectura y Consideraciones de Diseño

El backend sigue una arquitectura en capas (`controller`, `service`, `repository`, `model`, `dto`, `exception`, `config`) aplicando las siguientes reglas:

* **Desacoplamiento con DTOs:** Ningún controlador expone entidades JPA directamente; todas las peticiones y respuestas utilizan objetos DTO específicos.
* **Validación de Entrada:** Los DTOs de entrada cuentan con anotaciones de Bean Validation (`@NotBlank`, `@Email`, `@Min`, etc.) y reglas de negocio en la capa de servicio.
* **Manejo Centralizado de Errores:** Mediante `@RestControllerAdvice` (`GlobalExceptionHandler`), todas las excepciones de negocio (`ResourceNotFoundException`, `SinStockException`, `BadRequestException`) y errores de validación devuelven respuestas JSON estructuradas con su código HTTP correspondiente (`404`, `409`, `400`, `401`), evitando la exposición de stacktraces.
* **Seguridad Stateless:** La sesión se maneja sin estado (`SessionCreationPolicy.STATELESS`). Las rutas de consulta pública permanecen abiertas y las operaciones transaccionales requieren el encabezado `Authorization: Bearer <token>`.

---

## Requisitos de Instalación

Antes de ejecutar el proyecto, asegúrate de contar con:

1. **Java Development Kit (JDK) 17** o superior.
2. **MySQL Server 8.0** activo en el puerto `3306`.
3. **Apache Maven 3.8+** (o utilizar el wrapper `./mvnw` incluido en el repositorio).
4. **Postman** para ejecutar la colección de pruebas incluida.

---

## Pasos de Configuración

### 1. Clonar el repositorio
```bash
git clone <URL_DEL_REPOSITORIO>
cd Proyecto_Eventos_Venta_Boletos
```

### 2. Crear la base de datos en MySQL
Ejecuta la siguiente sentencia en tu gestor de MySQL:
```sql
CREATE DATABASE IF NOT EXISTS eventos_boletos_db;
```

### 3. Configurar `application.properties`
Abre el archivo `src/main/resources/application.properties` y ajusta las credenciales de tu instancia local de MySQL y los parámetros de JWT:

```properties
# Configuración de Base de Datos
spring.datasource.url=jdbc:mysql://localhost:3306/eventos_boletos_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=tu_contraseña_mysql

# Configuración JPA / Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Configuración de Seguridad JWT
jwt.secret=ClaveSecretaDeAlMenos32CaracteresParaFirmarTokensJWT2026
jwt.expiration=86400000
```

---

## Instrucciones para Ejecutar

Una vez iniciado, el servidor escuchará peticiones en `http://localhost:8080`.

---

## Documentación de Endpoints (Alineación con el Storefront)

Cada endpoint expuesto corresponde a una vista o interacción específica del usuario dentro de la aplicación cliente:

### Módulo de Autenticación (`/api/v1/auth`)
| Método | Endpoint | Acceso | Pantalla / Acción en el Storefront |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Público | **Vista de Registro:** Procesa el formulario de creación de cuenta de un nuevo asistente. |
| `POST` | `/api/v1/auth/login` | Público | **Vista de Inicio de Sesión:** Valida credenciales y entrega el JWT para habilitar el proceso de compra. |

### Módulo de Catálogo de Eventos (`/api/v1/eventos`)
| Método | Endpoint | Acceso | Pantalla / Acción en el Storefront |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/eventos` | Público | **Página Principal (Catálogo):** Carga la cartelera de eventos vigentes y aplica los filtros de búsqueda (`categoria`, `tiempo`, `precioMax`, `disponibilidad`, `q`). |
| `GET` | `/api/v1/eventos/{id}` | Público | **Vista de Detalle del Evento:** Obtiene descripción, sede, fecha, hora, rango de precios y disponibilidad del evento seleccionado. |
| `GET` | `/api/v1/eventos/{id}/imagen` | Público | **Tarjetas de Catálogo y Banner:** Recupera el recurso gráfico promocional del evento. |
| `GET` | `/api/v1/eventos/{id}/croquis` | Público | **Vista de Selección de Boletos:** Carga el mapa visual de zonas del recinto cuando el evento cuenta con asientos numerados. |

### Módulo de Cotización y Compras (`/api/v1/compras`)
| Método | Endpoint | Acceso | Pantalla / Acción en el Storefront |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/compras/cotizar` | Público / JWT | **Selector de Boletos y Resumen:** Valida disponibilidad y asientos seleccionados en tiempo real, calculando subtotal, cargo por servicio (12%) e IVA (16%). |
| `POST` | `/api/v1/compras` | Protegido (JWT) | **Pantalla de Checkout / Pago:** Registra la orden de compra, descuenta el inventario de boletos y genera el código único de pedido (`KT-YYYY-XXXXXX`). |
| `GET` | `/api/v1/compras/{id}` | Protegido (JWT) | **Pantalla de Confirmación:** Muestra el recibo final de la compra, asientos asignados y código de acceso al evento. |

---

## Manejo de Respuestas de Error

Todas las excepciones son gestionadas por `GlobalExceptionHandler` bajo un formato JSON uniforme:

* **400 Bad Request:** Datos de entrada inválidos, límite de 8 boletos excedido o asiento no válido (`{"error": "Selecciona al menos un asiento en el mapa."}`).
* **401 Unauthorized:** Token JWT ausente, expirado o credenciales incorrectas (`{"error": "Credenciales inválidas"}`).
* **404 Not Found:** Consulta de un evento, tipo de boleto o compra inexistente (`{"error": "El evento con ID 99999 no existe."}`).
* **409 Conflict:** Intento de compra cuando no hay inventario suficiente (`{"error": "No hay suficientes boletos disponibles. Quedan: 2"}`).

---

## Pruebas con Postman

En la carpeta `/postman` de este repositorio se encuentran los archivos exportados listos para importar:

1. Abre **Postman** e importa la colección `Konticket.postman_collection.json` y el archivo de entorno (si aplica).
2. Verifica que la variable `base_url` apunte a `http://localhost:8080`.
3. Ejecuta las carpetas en el siguiente orden:
   * **Catalogo de eventos:** Pruebas de listado general, filtros y detalle por ID.
   * **Venta de Boletos:** Flujo completo de login, cotización, generación de compra y consulta de confirmación.
   * **Pruebas de error:** Verificación de respuestas controladas `404`, `409`, `400` y `401`.
