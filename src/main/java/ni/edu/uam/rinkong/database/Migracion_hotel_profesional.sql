-- =====================================================================
--  Rinkong · Hotel profesional: configuración, moneda (US$ / C$), cuenta del
--  huésped (cargos y pagos) y limpieza de habitaciones.
--  Ejecutar UNA vez en una base que ya existe (pgAdmin -> Query Tool).
--  Se puede correr varias veces sin problema.
-- =====================================================================

BEGIN;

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

-- 4) Limpieza de habitaciones (housekeeping)
ALTER TABLE hotel.habitacion
    ADD COLUMN IF NOT EXISTS estado_limpieza VARCHAR(20) NOT NULL DEFAULT 'Limpia';
ALTER TABLE hotel.habitacion DROP CONSTRAINT IF EXISTS chk_limpieza;
ALTER TABLE hotel.habitacion ADD CONSTRAINT chk_limpieza
    CHECK (estado_limpieza IN ('Limpia', 'Sucia', 'En limpieza'));

COMMIT;

-- Verificación
SELECT nombre_hotel, tipo_cambio, iva, impuesto_turismo, hora_check_in, hora_check_out FROM hotel.configuracion;
