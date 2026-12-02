-- =====================================================================
--  Rinkong · Bitácora de auditoría y check-in real
--  Ejecutar UNA vez en una base que ya existe (pgAdmin -> Query Tool).
--  Se puede correr varias veces sin problema.
-- =====================================================================

BEGIN;

-- 1) Check-in real: nuevo estado "En curso" y horas reales de llegada y salida
ALTER TABLE hotel.reserva
    ADD COLUMN IF NOT EXISTS llegada_real TIMESTAMP,
    ADD COLUMN IF NOT EXISTS salida_real  TIMESTAMP;

ALTER TABLE hotel.reserva DROP CONSTRAINT IF EXISTS chk_estado_reserva;
ALTER TABLE hotel.reserva ADD CONSTRAINT chk_estado_reserva
    CHECK (estado IN ('Confirmada', 'En curso', 'Cancelada', 'Finalizada'));

-- 2) Bitácora de auditoría: quién hizo qué y cuándo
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

COMMIT;

-- Verificación
SELECT column_name FROM information_schema.columns
WHERE table_schema = 'hotel' AND table_name = 'reserva' AND column_name IN ('llegada_real', 'salida_real');
SELECT count(*) AS registros_bitacora FROM hotel.bitacora;
