-- Base de datos: bd_rinkong
BEGIN;

CREATE SCHEMA IF NOT EXISTS hotel;

-- Tabla habitacion
CREATE TABLE IF NOT EXISTS hotel.habitacion (
    id_habitacion BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero VARCHAR(10) NOT NULL UNIQUE,
    tipo VARCHAR(50) NOT NULL,
    precio_noche NUMERIC(10,2) NOT NULL,
    estado VARCHAR(30) NOT NULL DEFAULT 'Disponible',
    estado_limpieza VARCHAR(20) NOT NULL DEFAULT 'Limpia',
    CONSTRAINT chk_precio CHECK (precio_noche > 0),
    CONSTRAINT chk_limpieza CHECK (estado_limpieza IN ('Limpia', 'Sucia', 'En limpieza')),
    CONSTRAINT chk_estado_habitacion CHECK (estado IN ('Disponible', 'Ocupada', 'Mantenimiento'))
);

-- Tabla huesped
CREATE TABLE IF NOT EXISTS hotel.huesped (
    id_huesped BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    telefono VARCHAR(20),
    correo VARCHAR(150) UNIQUE,
    documento VARCHAR(30) NOT NULL UNIQUE
);

-- Tabla reserva
CREATE TABLE IF NOT EXISTS hotel.reserva (
    id_reserva BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_habitacion BIGINT NOT NULL,
    id_huesped BIGINT NOT NULL,
    fecha_entrada DATE NOT NULL,
    fecha_salida DATE NOT NULL,
    hora_entrada TIME NOT NULL DEFAULT '14:00',   -- check-in
    hora_salida TIME NOT NULL DEFAULT '12:00',    -- check-out
    llegada_real TIMESTAMP,                       -- hora real del check-in
    salida_real TIMESTAMP,                        -- hora real del check-out
    fecha_reserva TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(30) NOT NULL DEFAULT 'Confirmada',
    CONSTRAINT fk_reserva_habitacion FOREIGN KEY (id_habitacion) REFERENCES hotel.habitacion(id_habitacion),
    CONSTRAINT fk_reserva_huesped FOREIGN KEY (id_huesped) REFERENCES hotel.huesped(id_huesped),
    CONSTRAINT chk_fechas_reserva CHECK (fecha_salida > fecha_entrada),
    CONSTRAINT chk_estado_reserva CHECK (estado IN ('Confirmada', 'En curso', 'Cancelada', 'Finalizada'))
);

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

-- Bitácora de auditoría: quién hizo qué y cuándo
CREATE TABLE IF NOT EXISTS hotel.bitacora (
    id_bitacora BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario VARCHAR(30) NOT NULL,
    accion VARCHAR(40) NOT NULL,
    entidad VARCHAR(30) NOT NULL,
    id_entidad BIGINT,
    detalle VARCHAR(500)
);

CREATE INDEX IF NOT EXISTS idx_bitacora_fecha ON hotel.bitacora (fecha DESC);

-- 1) Configuración del hotel (una sola fila): datos, moneda, impuestos y horarios.
--    Así el sistema sirve para cualquier hotel sin cambiar el código.
CREATE TABLE IF NOT EXISTS hotel.configuracion (
    id_configuracion INTEGER PRIMARY KEY DEFAULT 1,
    nombre_hotel VARCHAR(100) NOT NULL DEFAULT 'Hotel Rinkong',
    ruc VARCHAR(30),
    direccion VARCHAR(200),
    telefono VARCHAR(30),
    correo VARCHAR(150),
    tipo_cambio NUMERIC(10,4) NOT NULL DEFAULT 36.6243,      -- córdobas (C$) por cada dólar (US$)
    tipo_cambio_fecha TIMESTAMP,
    iva NUMERIC(5,2) NOT NULL DEFAULT 15.00,                   -- % IVA
    impuesto_turismo NUMERIC(5,2) NOT NULL DEFAULT 2.00,       -- % INTUR
    hora_check_in TIME NOT NULL DEFAULT '14:00',
    hora_check_out TIME NOT NULL DEFAULT '12:00',
    mostrar_cordobas BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_config_unica CHECK (id_configuracion = 1),
    CONSTRAINT chk_tipo_cambio CHECK (tipo_cambio > 0),
    CONSTRAINT chk_impuestos CHECK (iva >= 0 AND iva <= 50 AND impuesto_turismo >= 0 AND impuesto_turismo <= 50)
);

INSERT INTO hotel.configuracion (id_configuracion, nombre_hotel, direccion, telefono, correo)
VALUES (1, 'Hotel Rinkong', 'Managua, Nicaragua', '2222-0000', 'reservas@rinkong.com')
ON CONFLICT (id_configuracion) DO NOTHING;

-- 2) Cuenta del huésped: consumos extra (restaurante, minibar, lavandería...)
CREATE TABLE IF NOT EXISTS hotel.cargo (
    id_cargo BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_reserva BIGINT NOT NULL REFERENCES hotel.reserva(id_reserva) ON DELETE CASCADE,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    categoria VARCHAR(30) NOT NULL,
    concepto VARCHAR(150) NOT NULL,
    cantidad INTEGER NOT NULL DEFAULT 1,
    precio_unitario NUMERIC(10,2) NOT NULL,                    -- en US$
    usuario VARCHAR(30) NOT NULL,
    CONSTRAINT chk_cargo_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_cargo_precio CHECK (precio_unitario > 0)
);

-- 3) Pagos de la cuenta (en dólares o córdobas)
CREATE TABLE IF NOT EXISTS hotel.pago (
    id_pago BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_reserva BIGINT NOT NULL REFERENCES hotel.reserva(id_reserva) ON DELETE CASCADE,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    moneda VARCHAR(3) NOT NULL,                                -- 'USD' o 'NIO'
    monto NUMERIC(12,2) NOT NULL,                              -- en la moneda en que se pagó
    tipo_cambio NUMERIC(10,4) NOT NULL,                        -- el del momento del pago
    monto_usd NUMERIC(12,2) NOT NULL,                          -- equivalente en US$
    metodo VARCHAR(20) NOT NULL,
    referencia VARCHAR(60),
    usuario VARCHAR(30) NOT NULL,
    CONSTRAINT chk_pago_moneda CHECK (moneda IN ('USD', 'NIO')),
    CONSTRAINT chk_pago_monto CHECK (monto > 0 AND monto_usd > 0),
    CONSTRAINT chk_pago_metodo CHECK (metodo IN ('Efectivo', 'Tarjeta', 'Transferencia'))
);

CREATE INDEX IF NOT EXISTS idx_cargo_reserva ON hotel.cargo (id_reserva);
CREATE INDEX IF NOT EXISTS idx_pago_reserva ON hotel.pago (id_reserva);

-- Insercion de habitaciones
INSERT INTO hotel.habitacion (numero, tipo, precio_noche, estado) VALUES
  ('101', 'Individual', 45.00, 'Disponible'),
  ('102', 'Doble', 70.00, 'Disponible'),
  ('103', 'Suite', 120.00, 'Disponible'),
  ('104', 'Individual', 45.00, 'Disponible'),
  ('105', 'Doble', 70.00, 'Mantenimiento'),
  ('106', 'Individual', 45.00, 'Disponible'),
  ('107', 'Doble', 70.00, 'Disponible'),
  ('108', 'Triple', 90.00, 'Disponible'),
  ('109', 'Doble', 70.00, 'Disponible'),
  ('110', 'Individual', 50.00, 'Disponible'),
  ('201', 'Suite', 130.00, 'Disponible'),
  ('202', 'Doble', 75.00, 'Disponible'),
  ('203', 'Triple', 95.00, 'Disponible'),
  ('204', 'Individual', 50.00, 'Disponible'),
  ('205', 'Doble', 75.00, 'Disponible'),
  ('206', 'Suite', 130.00, 'Disponible'),
  ('207', 'Triple', 95.00, 'Disponible'),
  ('208', 'Doble', 75.00, 'Mantenimiento'),
  ('301', 'Suite Presidencial', 220.00, 'Disponible'),
  ('302', 'Suite Presidencial', 220.00, 'Disponible');

-- Insercion de huéspedes 
INSERT INTO hotel.huesped (nombre, apellido, telefono, correo, documento) VALUES
  ('Carlos', 'Martinez', '88881111', 'carlos@example.com', 'DOC001'),
  ('Maria', 'Lopez', '88882222', 'maria@example.com', 'DOC002'),
  ('Andrea', 'Gomez', '88883333', 'andrea@example.com', 'DOC003'),
  ('José Luis', 'Pérez Castillo', '8427-9233', 'jose.perez@gmail.com', '241-081004-9381R'),
  ('Ana Gabriela', 'Rodríguez Mendoza', '5895-9042', 'ana.rodriguez@outlook.com', '281-080199-1815J'),
  ('Luis Fernando', 'Hernández Ruiz', '8560-1188', 'luis.hernandez@outlook.com', '241-220673-4121L'),
  ('Karla Vanessa', 'Aguilar Torres', '7924-7166', 'karla.aguilar@gmail.com', '121-240600-4713O'),
  ('Juan Carlos', 'Sánchez Rivera', '8997-6062', 'juan.sanchez@gmail.com', '441-281283-7555N'),
  ('Sofía Alejandra', 'Morales Chavarría', '8508-9166', 'sofia.morales@gmail.com', '561-140998-6524Q'),
  ('Miguel Ángel', 'Castro López', '7964-7880', NULL, '001-190804-9430H'),
  ('Daniela', 'Espinoza Rocha', '8937-1800', 'daniela.espinoza@gmail.com', '561-231087-2334P'),
  ('Roberto', 'Gutiérrez Zeledón', '8970-2999', 'roberto.gutierrez@outlook.com', '121-220894-9172M'),
  ('Valeria', 'Martínez Obando', '5415-9980', 'valeria.martinez@outlook.com', '161-260703-4824I'),
  ('Francisco Javier', 'Ortega Blandón', '8133-3455', 'francisco.ortega@outlook.com', '441-260991-3275I'),
  ('Gabriela', 'Vargas Solórzano', '5597-8645', 'gabriela.vargas@outlook.com', '001-260795-4753K'),
  ('Kevin Antonio', 'Reyes Dávila', '7931-2611', 'kevin.reyes@outlook.com', '121-231204-7421F'),
  ('Fernanda', 'Jarquín Mejía', '7962-8850', NULL, '561-031177-6065D'),
  ('Ernesto', 'Cruz Palacios', '8865-7738', 'ernesto.cruz@yahoo.com', '001-150165-7393S'),
  ('Lucía', 'Téllez Gaitán', '5956-2360', 'lucia.tellez@yahoo.com', '001-080204-8954I'),
  ('Marvin José', 'López Arana', '5875-6853', 'marvin.lopez@yahoo.com', '561-010697-2210R'),
  ('Paola', 'Centeno Lacayo', '8584-3149', 'paola.centeno@hotmail.com', '401-030770-9602J'),
  ('Diego', 'Amador Chamorro', '5521-7396', 'diego.amador@yahoo.com', '001-170403-1739M'),
  ('Camila', 'Bermúdez Sequeira', '8152-6685', 'camila.bermudez@hotmail.com', '561-250161-5371V'),
  ('Óscar Danilo', 'Montenegro Rivas', '7560-6341', NULL, '401-040889-2522S'),
  ('Elena', 'Úbeda Salinas', '5311-8104', 'elena.ubeda@hotmail.com', '281-151001-8968M');

-- Insercion de reservas
-- Se enlazan por número de habitación y documento del huésped (no por ID).
-- hora_entrada / hora_salida toman los valores por defecto (14:00 y 12:00).
INSERT INTO hotel.reserva (id_habitacion, id_huesped, fecha_entrada, fecha_salida, fecha_reserva, estado)
SELECT h.id_habitacion, g.id_huesped, v.entrada, v.salida, v.reservada, v.estado
FROM (VALUES
  ('203', '001-170403-1739M', CURRENT_DATE - 116, CURRENT_DATE - 114, (CURRENT_DATE - 120)::timestamp + time '13:45', 'Finalizada'),
  ('103', '401-030770-9602J', CURRENT_DATE - 115, CURRENT_DATE - 113, (CURRENT_DATE - 145)::timestamp + time '15:00', 'Finalizada'),
  ('110', '441-281283-7555N', CURRENT_DATE - 112, CURRENT_DATE - 111, (CURRENT_DATE - 130)::timestamp + time '16:15', 'Cancelada'),
  ('301', '001-150165-7393S', CURRENT_DATE - 112, CURRENT_DATE - 109, (CURRENT_DATE - 139)::timestamp + time '13:45', 'Finalizada'),
  ('302', 'DOC001', CURRENT_DATE - 108, CURRENT_DATE - 102, (CURRENT_DATE - 138)::timestamp + time '17:30', 'Finalizada'),
  ('109', 'DOC002', CURRENT_DATE - 107, CURRENT_DATE - 105, (CURRENT_DATE - 110)::timestamp + time '09:00', 'Finalizada'),
  ('102', 'DOC001', CURRENT_DATE - 102, CURRENT_DATE - 96, (CURRENT_DATE - 128)::timestamp + time '15:30', 'Finalizada'),
  ('201', '281-151001-8968M', CURRENT_DATE - 96, CURRENT_DATE - 93, (CURRENT_DATE - 105)::timestamp + time '20:15', 'Finalizada'),
  ('302', '561-140998-6524Q', CURRENT_DATE - 95, CURRENT_DATE - 90, (CURRENT_DATE - 101)::timestamp + time '13:45', 'Finalizada'),
  ('107', '441-260991-3275I', CURRENT_DATE - 92, CURRENT_DATE - 90, (CURRENT_DATE - 109)::timestamp + time '16:30', 'Finalizada'),
  ('107', '561-231087-2334P', CURRENT_DATE - 90, CURRENT_DATE - 84, (CURRENT_DATE - 101)::timestamp + time '19:45', 'Finalizada'),
  ('110', '561-231087-2334P', CURRENT_DATE - 83, CURRENT_DATE - 82, (CURRENT_DATE - 96)::timestamp + time '13:15', 'Finalizada'),
  ('108', '001-170403-1739M', CURRENT_DATE - 80, CURRENT_DATE - 77, (CURRENT_DATE - 87)::timestamp + time '20:45', 'Finalizada'),
  ('106', '401-030770-9602J', CURRENT_DATE - 74, CURRENT_DATE - 71, (CURRENT_DATE - 82)::timestamp + time '19:30', 'Finalizada'),
  ('109', '001-170403-1739M', CURRENT_DATE - 68, CURRENT_DATE - 67, (CURRENT_DATE - 93)::timestamp + time '20:30', 'Cancelada'),
  ('207', '561-031177-6065D', CURRENT_DATE - 64, CURRENT_DATE - 63, (CURRENT_DATE - 78)::timestamp + time '20:45', 'Finalizada'),
  ('206', '281-151001-8968M', CURRENT_DATE - 62, CURRENT_DATE - 56, (CURRENT_DATE - 69)::timestamp + time '10:45', 'Cancelada'),
  ('110', '561-140998-6524Q', CURRENT_DATE - 61, CURRENT_DATE - 60, (CURRENT_DATE - 85)::timestamp + time '17:15', 'Finalizada'),
  ('207', '281-080199-1815J', CURRENT_DATE - 61, CURRENT_DATE - 58, (CURRENT_DATE - 75)::timestamp + time '12:30', 'Cancelada'),
  ('302', '241-220673-4121L', CURRENT_DATE - 61, CURRENT_DATE - 60, (CURRENT_DATE - 88)::timestamp + time '09:30', 'Finalizada'),
  ('102', '561-010697-2210R', CURRENT_DATE - 59, CURRENT_DATE - 56, (CURRENT_DATE - 68)::timestamp + time '15:30', 'Finalizada'),
  ('110', '121-220894-9172M', CURRENT_DATE - 57, CURRENT_DATE - 54, (CURRENT_DATE - 62)::timestamp + time '16:30', 'Cancelada'),
  ('205', '001-260795-4753K', CURRENT_DATE - 57, CURRENT_DATE - 53, (CURRENT_DATE - 65)::timestamp + time '13:15', 'Finalizada'),
  ('302', '401-040889-2522S', CURRENT_DATE - 51, CURRENT_DATE - 49, (CURRENT_DATE - 69)::timestamp + time '20:00', 'Finalizada'),
  ('203', '001-170403-1739M', CURRENT_DATE - 48, CURRENT_DATE - 44, (CURRENT_DATE - 57)::timestamp + time '12:45', 'Finalizada'),
  ('101', '001-150165-7393S', CURRENT_DATE - 47, CURRENT_DATE - 46, (CURRENT_DATE - 68)::timestamp + time '14:45', 'Finalizada'),
  ('104', 'DOC001', CURRENT_DATE - 46, CURRENT_DATE - 42, (CURRENT_DATE - 47)::timestamp + time '16:30', 'Finalizada'),
  ('205', '561-031177-6065D', CURRENT_DATE - 44, CURRENT_DATE - 40, (CURRENT_DATE - 66)::timestamp + time '14:30', 'Finalizada'),
  ('107', '441-260991-3275I', CURRENT_DATE - 41, CURRENT_DATE - 38, (CURRENT_DATE - 45)::timestamp + time '18:45', 'Finalizada'),
  ('106', '001-150165-7393S', CURRENT_DATE - 37, CURRENT_DATE - 36, (CURRENT_DATE - 67)::timestamp + time '18:15', 'Finalizada'),
  ('302', '561-140998-6524Q', CURRENT_DATE - 35, CURRENT_DATE - 34, (CURRENT_DATE - 49)::timestamp + time '13:30', 'Finalizada'),
  ('203', '281-151001-8968M', CURRENT_DATE - 30, CURRENT_DATE - 27, (CURRENT_DATE - 32)::timestamp + time '14:15', 'Finalizada'),
  ('205', '121-220894-9172M', CURRENT_DATE - 29, CURRENT_DATE - 28, (CURRENT_DATE - 30)::timestamp + time '12:30', 'Finalizada'),
  ('104', 'DOC002', CURRENT_DATE - 28, CURRENT_DATE - 23, (CURRENT_DATE - 33)::timestamp + time '13:45', 'Finalizada'),
  ('302', '241-081004-9381R', CURRENT_DATE - 24, CURRENT_DATE - 23, (CURRENT_DATE - 51)::timestamp + time '20:45', 'Finalizada'),
  ('101', '441-260991-3275I', CURRENT_DATE - 19, CURRENT_DATE - 15, (CURRENT_DATE - 47)::timestamp + time '15:30', 'Finalizada'),
  ('202', '001-170403-1739M', CURRENT_DATE - 15, CURRENT_DATE - 9, (CURRENT_DATE - 16)::timestamp + time '08:15', 'Cancelada'),
  ('201', '121-220894-9172M', CURRENT_DATE - 11, CURRENT_DATE - 7, (CURRENT_DATE - 32)::timestamp + time '09:30', 'Finalizada'),
  ('103', '001-170403-1739M', CURRENT_DATE - 2, CURRENT_DATE + 1, (CURRENT_DATE - 13)::timestamp + time '08:15', 'Confirmada'),
  ('201', '281-151001-8968M', CURRENT_DATE - 2, CURRENT_DATE + 4, (CURRENT_DATE - 28)::timestamp + time '15:30', 'Confirmada'),
  ('301', '281-080199-1815J', CURRENT_DATE - 2, CURRENT_DATE + 5, (CURRENT_DATE - 22)::timestamp + time '18:30', 'Confirmada'),
  ('101', '401-030770-9602J', CURRENT_DATE - 1, CURRENT_DATE + 2, (CURRENT_DATE - 4)::timestamp + time '16:15', 'Confirmada'),
  ('107', '561-250161-5371V', CURRENT_DATE - 1, CURRENT_DATE + 4, (CURRENT_DATE - 19)::timestamp + time '20:00', 'Confirmada'),
  ('203', '401-040889-2522S', CURRENT_DATE - 1, CURRENT_DATE + 2, (CURRENT_DATE - 5)::timestamp + time '10:30', 'Confirmada'),
  ('104', '401-030770-9602J', CURRENT_DATE + 3, CURRENT_DATE + 8, (CURRENT_DATE - 5)::timestamp + time '15:15', 'Confirmada'),
  ('205', '561-231087-2334P', CURRENT_DATE + 4, CURRENT_DATE + 10, (CURRENT_DATE - 16)::timestamp + time '18:15', 'Confirmada'),
  ('203', '001-080204-8954I', CURRENT_DATE + 6, CURRENT_DATE + 9, (CURRENT_DATE - 17)::timestamp + time '12:00', 'Confirmada'),
  ('203', '561-250161-5371V', CURRENT_DATE + 10, CURRENT_DATE + 14, (CURRENT_DATE - 9)::timestamp + time '14:15', 'Confirmada'),
  ('301', '161-260703-4824I', CURRENT_DATE + 11, CURRENT_DATE + 17, (CURRENT_DATE + 7)::timestamp + time '08:30', 'Cancelada'),
  ('108', '001-150165-7393S', CURRENT_DATE + 12, CURRENT_DATE + 18, (CURRENT_DATE - 2)::timestamp + time '08:15', 'Confirmada'),
  ('203', '561-231087-2334P', CURRENT_DATE + 16, CURRENT_DATE + 21, (CURRENT_DATE - 2)::timestamp + time '19:15', 'Confirmada'),
  ('204', 'DOC002', CURRENT_DATE + 23, CURRENT_DATE + 28, (CURRENT_DATE - 7)::timestamp + time '15:30', 'Confirmada'),
  ('101', '001-150165-7393S', CURRENT_DATE + 24, CURRENT_DATE + 31, (CURRENT_DATE + 13)::timestamp + time '13:30', 'Cancelada'),
  ('108', '001-260795-4753K', CURRENT_DATE + 25, CURRENT_DATE + 28, (CURRENT_DATE + 5)::timestamp + time '15:30', 'Confirmada'),
  ('103', '401-040889-2522S', CURRENT_DATE + 26, CURRENT_DATE + 29, (CURRENT_DATE + 10)::timestamp + time '13:30', 'Confirmada'),
  ('302', '001-190804-9430H', CURRENT_DATE + 32, CURRENT_DATE + 39, (CURRENT_DATE + 30)::timestamp + time '18:45', 'Confirmada'),
  ('202', '281-151001-8968M', CURRENT_DATE + 33, CURRENT_DATE + 34, (CURRENT_DATE + 28)::timestamp + time '08:45', 'Cancelada'),
  ('107', '281-151001-8968M', CURRENT_DATE + 34, CURRENT_DATE + 35, (CURRENT_DATE + 8)::timestamp + time '13:30', 'Confirmada'),
  ('202', '241-081004-9381R', CURRENT_DATE + 36, CURRENT_DATE + 38, (CURRENT_DATE + 9)::timestamp + time '20:45', 'Confirmada'),
  ('203', '401-040889-2522S', CURRENT_DATE + 36, CURRENT_DATE + 42, (CURRENT_DATE + 29)::timestamp + time '13:30', 'Confirmada'),
  ('201', '441-260991-3275I', CURRENT_DATE + 38, CURRENT_DATE + 39, (CURRENT_DATE + 21)::timestamp + time '19:45', 'Cancelada'),
  ('101', '441-260991-3275I', CURRENT_DATE + 40, CURRENT_DATE + 46, (CURRENT_DATE + 30)::timestamp + time '11:00', 'Confirmada'),
  ('106', '281-080199-1815J', CURRENT_DATE + 40, CURRENT_DATE + 45, (CURRENT_DATE + 13)::timestamp + time '14:00', 'Confirmada'),
  ('301', 'DOC001', CURRENT_DATE + 44, CURRENT_DATE + 50, (CURRENT_DATE + 20)::timestamp + time '19:30', 'Confirmada')
     ) AS v(numero, documento, entrada, salida, reservada, estado)
JOIN hotel.habitacion h ON h.numero = v.numero
JOIN hotel.huesped g ON g.documento = v.documento;


-- Usuarios de prueba (cambie las contraseñas desde el módulo Usuarios):
--   admin      / admin123      -> Administrador
--   recepcion  / recepcion123  -> Recepcionista
INSERT INTO hotel.usuario (usuario, nombre, contrasena_hash, rol) VALUES
  ('admin', 'Administrador General', 'pbkdf2$120000$MthxqYJmZgtRMeLHEx/cEw==$Anx2qcs9+dEkU4XXoZoZoRbStR2rx+xaIfmet/wHO3U=', 'Administrador'),
  ('recepcion', 'Recepción · Turno día', 'pbkdf2$120000$6rZicjVmD7uhr4KLLcPr/g==$CJ6+OtSTR5w6XdeTGmOqsFC3zQjZyLAWhLiHwAh/15c=', 'Recepcionista')
ON CONFLICT (usuario) DO NOTHING;

COMMIT;

--VERIFICACIÓN
SELECT 'Habitaciones' AS tabla, count(*) AS registros FROM hotel.habitacion
UNION ALL SELECT 'Huéspedes', count(*) FROM hotel.huesped
UNION ALL SELECT 'Reservas', count(*) FROM hotel.reserva
UNION ALL SELECT 'Usuarios', count(*) FROM hotel.usuario
UNION ALL SELECT 'Reservas confirmadas', count(*) FROM hotel.reserva WHERE estado = 'Confirmada'
UNION ALL SELECT 'Ocupadas hoy', count(DISTINCT id_habitacion) FROM hotel.reserva
          WHERE estado = 'Confirmada' AND fecha_entrada <= CURRENT_DATE AND fecha_salida > CURRENT_DATE;




