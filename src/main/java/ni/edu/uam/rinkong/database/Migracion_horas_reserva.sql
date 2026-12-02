-- =====================================================================
--  Rinkong · Agrega la hora de check-in y check-out a las reservas
--  Ejecutar UNA vez en una base que ya existe (pgAdmin -> Query Tool).
--  Se puede correr varias veces sin problema.
--  Las reservas que ya existen quedan con 14:00 (entrada) y 12:00 (salida).
-- =====================================================================

ALTER TABLE hotel.reserva
    ADD COLUMN IF NOT EXISTS hora_entrada TIME NOT NULL DEFAULT '14:00',
    ADD COLUMN IF NOT EXISTS hora_salida  TIME NOT NULL DEFAULT '12:00';

-- Verificación
SELECT id_reserva, fecha_entrada, hora_entrada, fecha_salida, hora_salida, estado
FROM hotel.reserva
ORDER BY fecha_entrada
LIMIT 10;
