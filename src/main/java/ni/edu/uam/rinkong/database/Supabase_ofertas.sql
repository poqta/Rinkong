-- =====================================================================
--  Rinkong · Tabla de OFERTAS en Supabase (servicio web)
--  Dónde: Supabase -> SQL Editor -> New query -> pegar -> Run
--  Se puede correr varias veces sin problema.
-- =====================================================================

-- 1) Tabla de ofertas
CREATE TABLE IF NOT EXISTS public.ofertas (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    habitacion_numero  VARCHAR(10)  NOT NULL,   -- número de habitación de Rinkong (ej. '201')
    titulo             VARCHAR(100) NOT NULL,
    descuento          INTEGER      NOT NULL,   -- porcentaje (1 a 90)
    vigente_desde      DATE         NOT NULL,
    vigente_hasta      DATE         NOT NULL,
    activa             BOOLEAN      NOT NULL DEFAULT TRUE,
    creada_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT chk_ofertas_descuento CHECK (descuento BETWEEN 1 AND 90),
    CONSTRAINT chk_ofertas_fechas    CHECK (vigente_hasta >= vigente_desde),
    CONSTRAINT chk_ofertas_titulo    CHECK (length(trim(titulo)) >= 3)
);

-- 2) Seguridad: con la clave pública (anon) se puede LEER, CREAR y MODIFICAR ofertas
--    (editar o activar/desactivar). No se puede BORRAR: las ofertas se desactivan.
ALTER TABLE public.ofertas ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Rinkong puede leer ofertas"  ON public.ofertas;
DROP POLICY IF EXISTS "Rinkong puede crear ofertas" ON public.ofertas;
DROP POLICY IF EXISTS "Rinkong puede modificar ofertas" ON public.ofertas;

CREATE POLICY "Rinkong puede leer ofertas"
    ON public.ofertas FOR SELECT
    TO anon, authenticated
    USING (true);

CREATE POLICY "Rinkong puede crear ofertas"
    ON public.ofertas FOR INSERT
    TO anon, authenticated
    WITH CHECK (true);

CREATE POLICY "Rinkong puede modificar ofertas"
    ON public.ofertas FOR UPDATE
    TO anon, authenticated
    USING (true)
    WITH CHECK (true);

GRANT SELECT, INSERT, UPDATE ON public.ofertas TO anon, authenticated;

-- 3) Ofertas de ejemplo (solo se insertan si la tabla está vacía).
--    Fechas relativas a hoy; usan habitaciones de Datos_prueba_Rinkong.sql
INSERT INTO public.ofertas (habitacion_numero, titulo, descuento, vigente_desde, vigente_hasta)
SELECT * FROM (VALUES
    ('201', 'Fin de semana en Suite',        20, CURRENT_DATE,      CURRENT_DATE + 15),
    ('103', 'Suite con desayuno incluido',   10, CURRENT_DATE - 2,  CURRENT_DATE + 10),
    ('108', 'Triple familiar de diciembre',  25, CURRENT_DATE + 10, CURRENT_DATE + 40),
    ('301', 'Presidencial fin de año',       15, CURRENT_DATE + 5,  CURRENT_DATE + 45)
) AS v(habitacion_numero, titulo, descuento, vigente_desde, vigente_hasta)
WHERE NOT EXISTS (SELECT 1 FROM public.ofertas);

-- 4) Verificación
SELECT habitacion_numero, titulo, descuento, vigente_desde, vigente_hasta, activa
FROM public.ofertas
ORDER BY habitacion_numero;
