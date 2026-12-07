# Konticket API — Backend REST

API RESTful desarrollada con **Spring Boot** para la gestión integral de eventos, control de aforo, venta de boletos (admisión general y mapa numerado por zonas), generación de reservaciones con código QR y autenticación mediante **JWT**.

## Integrantes del Equipo
* Emily Lara
* Alejandro García Trejo
* Jesús Alfonso Valdez Alarcón

**Materia:** Aplicaciones Web (Plan 2023) — Unidad IV: Avance 4.2 (Entrega Final)

---

## Tecnologías Utilizadas
* **Lenguaje:** Java 17+
* **Framework:** Spring Boot 3 (Spring Web, Spring Data JPA, Spring Security)
* **Autenticación y Seguridad:** JSON Web Tokens (JWT) + BCrypt Password Encoder
* **Base de Datos:** MySQL 8+ (`konticket_db`)
* **Gestión de Dependencias:** Maven
* **Arquitectura:** Cliente-Servidor desacoplada (API REST stateless con CORS habilitado)

---

## Requisitos Previos
1. **Java JDK 17** o superior instalado y configurado en el `PATH`.
2. **Maven 3.8+** (o utilizar el wrapper `./mvnw` incluido en el proyecto).
3. **MySQL Server 8.0+** en ejecución en el puerto `3306`.
4. IDE recomendado: IntelliJ IDEA, Eclipse o VS Code con extensión de Java.

---

## Configuración del Entorno de Desarrollo

1. **Clonar el repositorio:**
   ```bash
   git clone <URL_DEL_REPOSITORIO_BACKEND>
   cd Konticket-Api
   ```

2. **Crear la base de datos en MySQL:**
   ```sql
   CREATE DATABASE IF NOT EXISTS konticket_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

3. **Configurar `src/main/resources/application.properties`:**
   Verifica que las credenciales de conexión coincidan con tu entorno local de MySQL:
   ```properties
   server.port=8080

   spring.datasource.url=jdbc:mysql://localhost:3306/konticket_db?useSSL=false&serverTimezone=America/Hermosillo&allowPublicKeyRetrieval=true
   spring.datasource.username=root
   spring.datasource.password=TU_PASSWORD_MYSQL

   spring.jpa.hibernate.ddl-auto=update
   spring.jpa.show-sql=false
   ```

---

## Ejecución del Backend

Desde la raíz del proyecto `Konticket-Api`:

```bash
./mvnw spring-boot:run
```
*(En Windows PowerShell o CMD puedes usar `mvnw.cmd spring-boot:run` o ejecutar la clase principal `KonticketApiApplication` directamente desde el IDE).*

El servidor quedará disponible en: **`http://localhost:8080`**

---

## Credenciales de Prueba

### Rol: Organizador (Panel de Gestión)
* **Correo:** `organizador@konticket.mx`
* **Contraseña:** `Konticket123`

> **Nota si se inicia con una base de datos vacía:** En caso de levantar `konticket_db` desde cero sin datos precargados, ejecuta la aplicación una vez para que Hibernate genere las tablas y registra el organizador inicial (o utiliza un `CommandLineRunner` de inicialización) antes de probar el panel administrativo.

### Rol: Asistente (Storefront / Comprador)
* **Correo:** `Emy@gmail.com`
* **Contraseña:** `Emy123`
* *También es posible registrar nuevas cuentas de asistente directamente desde la vista `registro.html` del Storefront.*

---

## Estructura General del Proyecto

```text
Konticket-Api/
├── src/main/java/com/example/KonticketApi/
│   ├── config/          # Configuración de Spring Security, CORS y filtros JWT
│   ├── controller/      # Controladores REST (/api/v1/auth, /eventos, /compras, /organizador)
│   ├── dto/             # Objetos de transferencia de datos (Request / Response)
│   ├── EstadosENUM/     # Enumeraciones de estado (EstadoEventoENUM, BoletoEstadoENUM, TipoZonaENUM)
│   ├── exception/       # Manejo global de excepciones HTTP (400, 403, 404, 500)
│   ├── model/           # Entidades JPA (Evento, Boleto, Compra, Asistente, Organizador, Recinto, Zona)
│   ├── repository/      # Repositorios Spring Data JPA
│   ├── security/        # Generación y validación de tokens JWT
│   ├── service/         # Lógica de negocio (CompraService, OrganizadorService, AuthService)
│   └── util/            # Plantilla de zonas y aforos del recinto (MapaRecinto)
├── src/main/resources/
│   └── application.properties
├── pom.xml
└── README.md
```

---

## Principales Endpoints de la API

| Método | Endpoint | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Público | Inicio de sesión y emisión de token JWT |
| `POST` | `/api/v1/auth/register` | Público | Registro de nueva cuenta de asistente |
| `GET` | `/api/v1/eventos` | Público | Catálogo de eventos con filtros (categoría, fecha, precio, estado) |
| `GET` | `/api/v1/eventos/{id}` | Público | Detalle de un evento específico |
| `GET` | `/api/v1/eventos/{id}/opciones-venta` | Público | Zonas, disponibilidad y configuración de mapa del evento |
| `POST` | `/api/v1/cotizaciones` | Autenticado | Cálculo de subtotal, cargos por servicio (12%) e IVA (16%) |
| `POST` | `/api/v1/compras` | Autenticado | Procesamiento de compra y generación de boletos digitales |
| `GET` | `/api/v1/compras` | Autenticado | Historial de compras y boletos QR del asistente |
| `GET` | `/api/v1/organizador/panel` | Organizador | Métricas, curva de ventas e inventario por evento |
| `POST` | `/api/v1/organizador/eventos` | Organizador | Creación y edición de eventos (incluye imágenes y tipos de boleto) |
