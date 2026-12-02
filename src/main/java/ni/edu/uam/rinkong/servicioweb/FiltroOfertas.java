package ni.edu.uam.rinkong.servicioweb;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Filtros para consultar las ofertas en Supabase. Cada filtro es opcional (null = no se aplica).
 *
 * Se traducen a los operadores de la API REST de Supabase (PostgREST):
 *   eq. (igual), gte. (mayor o igual), lte. (menor o igual), ilike. (contiene, sin mayúsculas).
 *
 * @param habitacionNumero  número de habitación exacto (ej. "201")
 * @param texto             parte del título de la oferta
 * @param descuentoMinimo   descuento mínimo en %
 * @param tipoFecha         a qué fecha se aplica el rango (vigencia o creación)
 * @param desde             inicio del rango (para VIGENCIA solo se usa la fecha)
 * @param hasta             fin del rango (para VIGENCIA solo se usa la fecha)
 * @param soloActivas       true = solo ofertas activas
 */
public record FiltroOfertas(String habitacionNumero,
                            String texto,
                            Integer descuentoMinimo,
                            TipoFecha tipoFecha,
                            LocalDateTime desde,
                            LocalDateTime hasta,
                            boolean soloActivas) {

    /** Sobre qué fecha se aplica el rango "desde / hasta". */
    public enum TipoFecha {
        /** Ofertas cuya vigencia se cruza con el rango (fechas). */
        VIGENCIA("Vigencia de la oferta"),
        /** Ofertas creadas dentro del rango (fecha y hora). */
        CREACION("Fecha y hora de creación");

        private final String descripcion;

        TipoFecha(String descripcion) {
            this.descripcion = descripcion;
        }

        @Override
        public String toString() {
            return descripcion;
        }
    }

    /** Verifica que los filtros tengan sentido antes de consultar. */
    public void validar() {
        if (descuentoMinimo != null && (descuentoMinimo < 0 || descuentoMinimo > 90)) {
            throw new IllegalArgumentException("El descuento mínimo debe estar entre 0% y 90%");
        }
        if (desde != null && hasta != null) {
            boolean invertido = tipoFecha == TipoFecha.CREACION
                    ? hasta.isBefore(desde)
                    : hasta.toLocalDate().isBefore(desde.toLocalDate());
            if (invertido) {
                throw new IllegalArgumentException("La fecha \"hasta\" no puede ser anterior a \"desde\"");
            }
        }
    }

    /** Arma la parte de la URL después de /rest/v1/ofertas (?select=...&...). */
    String consulta(String campos) {
        StringBuilder q = new StringBuilder("?select=").append(campos);

        if (soloActivas) {
            q.append("&activa=eq.true");
        }
        if (habitacionNumero != null && !habitacionNumero.isBlank()) {
            q.append("&habitacion_numero=eq.").append(OfertaService.codificar(habitacionNumero.strip()));
        }
        if (texto != null && !texto.isBlank()) {
            // ilike con comodines * = "contiene", sin distinguir mayúsculas
            q.append("&titulo=ilike.").append(OfertaService.codificar("*" + texto.strip() + "*"));
        }
        if (descuentoMinimo != null && descuentoMinimo > 0) {
            q.append("&descuento=gte.").append(descuentoMinimo);
        }

        if (tipoFecha == TipoFecha.CREACION) {
            // creada_en es timestamptz: se envía la fecha y hora con la zona horaria local
            if (desde != null) {
                q.append("&creada_en=gte.").append(OfertaService.codificar(conZona(desde)));
            }
            if (hasta != null) {
                // Incluye todo el minuto elegido (ej. hasta las 18:30:59)
                q.append("&creada_en=lt.").append(OfertaService.codificar(conZona(
                        hasta.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1))));
            }
            q.append("&order=creada_en.desc");
        } else {
            // Vigencia que se cruza con [desde, hasta]
            if (desde != null) {
                q.append("&vigente_hasta=gte.").append(desde.toLocalDate());
            }
            if (hasta != null) {
                q.append("&vigente_desde=lte.").append(hasta.toLocalDate());
            }
            q.append("&order=vigente_desde.asc");
        }
        return q.toString();
    }

    private static String conZona(LocalDateTime fechaHora) {
        return fechaHora.atZone(ZoneId.systemDefault()).toOffsetDateTime().toString();
    }
}
