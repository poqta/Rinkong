package ni.edu.uam.rinkong.servicioweb;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una oferta del hotel guardada en Supabase (tabla public.ofertas).
 * Se enlaza con la habitación por su NÚMERO (ej. "201"), que es igual en la base de todo el grupo.
 */
public record Oferta(Long id,
                     String habitacionNumero,
                     String titulo,
                     int descuento,
                     LocalDate vigenteDesde,
                     LocalDate vigenteHasta,
                     boolean activa,
                     LocalDateTime creadaEn) {

    /** Constructor para una oferta nueva (todavía sin id). */
    public Oferta(String habitacionNumero, String titulo, int descuento,
                  LocalDate vigenteDesde, LocalDate vigenteHasta) {
        this(null, habitacionNumero, titulo, descuento, vigenteDesde, vigenteHasta, true, null);
    }

    /** ¿La oferta cubre algún día de la estadía [entrada, salida)? */
    public boolean aplicaEntre(LocalDate entrada, LocalDate salida) {
        return activa
                && !vigenteDesde.isAfter(salida.minusDays(1))
                && !vigenteHasta.isBefore(entrada);
    }
}
