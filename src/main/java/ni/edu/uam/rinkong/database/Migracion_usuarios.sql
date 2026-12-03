-- =====================================================================
--  Rinkong · Inicio de sesión: tabla de usuarios
--  Ejecutar UNA vez en una base que ya existe (pgAdmin -> Query Tool).
--  Se puede correr varias veces sin problema.
-- =====================================================================

-- Tabla usuario (personal del hotel que inicia sesión)
-- La contraseña se guarda cifrada con PBKDF2 (nunca en texto plano).
CREATE TABLE IF NOT EXISTS hotel.usuario (
    id_usuario BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    contrasena_hash VARCHAR(200) NOT NULL,
    rol VARCHAR(20) NOT NULL DEFAULT 'Recepcionista',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    ultimo_acceso TIMESTAMP,
    CONSTRAINT chk_rol_usuario CHECK (rol IN ('Administrador', 'Recepcionista'))
);

-- Usuarios de prueba (cambie las contraseñas desde el módulo Usuarios):
--   admin      / admin123      -> Administrador
--   recepcion  / recepcion123  -> Recepcionista
INSERT INTO hotel.usuario (usuario, nombre, contrasena_hash, rol) VALUES
  ('admin', 'Administrador General', 'pbkdf2$120000$MthxqYJmZgtRMeLHEx/cEw==$Anx2qcs9+dEkU4XXoZoZoRbStR2rx+xaIfmet/wHO3U=', 'Administrador'),
  ('recepcion', 'Recepción · Turno día', 'pbkdf2$120000$6rZicjVmD7uhr4KLLcPr/g==$CJ6+OtSTR5w6XdeTGmOqsFC3zQjZyLAWhLiHwAh/15c=', 'Recepcionista')
ON CONFLICT (usuario) DO NOTHING;

-- Verificación
SELECT usuario, nombre, rol, activo FROM hotel.usuario ORDER BY usuario;
