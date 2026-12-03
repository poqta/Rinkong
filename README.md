# Rinkong

Sistema de reservas para hotel desarrollado en Java.

## Descripcion
Rinkong permite gestionar reservas de habitaciones utilizando Hibernate para la persistencia de datos y synchronized para controlar las reservas simultaneas y evitar el overbooking.

## Tecnologias
- Java 21
- JavaFX
- Hibernate
- PostgreSQL
- Maven

## Base de datos
1. Cree la base `bd_rinkong` en PostgreSQL.
2. Ejecute `src/main/java/ni/edu/uam/rinkong/database/Script bdrinkong.sql` (tablas, datos de prueba y usuarios).
3. Si su base ya existía, ejecute solo las migraciones que le falten:
   - `Migracion_horas_reserva.sql` (hora de check-in y check-out)
   - `Migracion_usuarios.sql` (tabla de usuarios para el inicio de sesión)
   - `Migracion_bitacora_checkin.sql` (bitácora de auditoría y estado "En curso")
   - `Migracion_hotel_profesional.sql` (configuración del hotel, córdobas, cuenta del huésped y limpieza)
4. Si su PostgreSQL pide contraseña, defina la variable de entorno `DB_PASSWORD`.

## Inicio de sesión
Usuarios de prueba (cambie las contraseñas desde el módulo **Usuarios**):

| Usuario     | Contraseña     | Rol           |
|-------------|----------------|---------------|
| `admin`     | `admin123`     | Administrador |
| `recepcion` | `recepcion123` | Recepcionista |

- **Administrador:** acceso completo (habitaciones, reportes, estadísticas y usuarios).
- **Recepcionista:** panel de inicio, reservas, huéspedes y ofertas; no puede eliminar huéspedes.

Las contraseñas se guardan cifradas con PBKDF2. Tras 5 intentos fallidos el inicio de sesión se bloquea 30 segundos.

## Integrantes
- Andres Eduardo Mejia Castro
- Eddy Alfonso Almendarez Ruiz
- Joshua Evenor Saenz Lopez
- Patricia del Carmen Oquist Talavera
