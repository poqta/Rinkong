package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cálculos de las estadísticas del hotel (no consulta la base: recibe las listas).
 *
 * Criterios:
 * - Una reserva genera ingreso si está Confirmada, En curso o Finalizada (las Canceladas no).
 * - Ingreso de una reserva = noches × precio por noche de la habitación.
 * - Una reserva pertenece al período según su fecha de entrada.
 */
public class EstadisticaService {

    public static final String CONFIRMADA = "Confirmada";
    public static final String EN_CURSO = "En curso";
    public static final String FINALIZADA = "Finalizada";
    public static final String CANCELADA = "Cancelada";

    /** Indicadores del período. */
    public record Resumen(BigDecimal ingresos, long noches, BigDecimal tarifaPromedio,
                          long reservas, double tasaCancelacion) {
    }

    /** Reservas cuya fecha de entrada está dentro de [desde, hasta]. */
    public List<Reserva> enPeriodo(List<Reserva> reservas, LocalDate desde, LocalDate hasta) {
        return reservas.stream()
                .filter(r -> !r.getFechaEntrada().isBefore(desde) && !r.getFechaEntrada().isAfter(hasta))
                .toList();
    }

    public static boolean generaIngreso(Reserva r) {
        return CONFIRMADA.equals(r.getEstado()) || EN_CURSO.equals(r.getEstado()) || FINALIZADA.equals(r.getEstado());
    }

    public static long noches(Reserva r) {
        return ChronoUnit.DAYS.between(r.getFechaEntrada(), r.getFechaSalida());
    }

    public static BigDecimal total(Reserva r) {
        return r.getHabitacion().getPrecioNoche().multiply(BigDecimal.valueOf(noches(r)));
    }

    public Resumen resumen(List<Reserva> enPeriodo) {
        List<Reserva> validas = enPeriodo.stream().filter(EstadisticaService::generaIngreso).toList();
        BigDecimal ingresos = validas.stream().map(EstadisticaService::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long noches = validas.stream().mapToLong(EstadisticaService::noches).sum();
        BigDecimal tarifa = noches == 0 ? BigDecimal.ZERO
                : ingresos.divide(BigDecimal.valueOf(noches), 2, RoundingMode.HALF_UP);
        long canceladas = enPeriodo.stream().filter(r -> CANCELADA.equals(r.getEstado())).count();
        double tasa = enPeriodo.isEmpty() ? 0 : (double) canceladas / enPeriodo.size();
        return new Resumen(ingresos.setScale(2, RoundingMode.HALF_UP), noches, tarifa, enPeriodo.size(), tasa);
    }

    /** Ingresos de cada mes entre desde y hasta (los meses sin ingresos aparecen en 0). */
    public Map<YearMonth, BigDecimal> ingresosPorMes(List<Reserva> reservas, YearMonth desde, YearMonth hasta) {
        Map<YearMonth, BigDecimal> meses = new LinkedHashMap<>();
        for (YearMonth m = desde; !m.isAfter(hasta); m = m.plusMonths(1)) {
            meses.put(m, BigDecimal.ZERO);
        }
        for (Reserva r : reservas) {
            YearMonth mes = YearMonth.from(r.getFechaEntrada());
            if (generaIngreso(r) && meses.containsKey(mes)) {
                meses.merge(mes, total(r), BigDecimal::add);
            }
        }
        return meses;
    }

    /**
     * Porcentaje (0 a 1) de habitaciones operativas ocupadas cada día.
     * Un día cuenta como ocupado si hay una reserva Confirmada o Finalizada con entrada ≤ día < salida.
     */
    public Map<LocalDate, Double> ocupacionDiaria(List<Reserva> reservas, List<Habitacion> habitaciones,
                                                  LocalDate desde, LocalDate hasta) {
        long operativas = habitaciones.stream().filter(h -> !"Mantenimiento".equals(h.getEstado())).count();
        List<Reserva> validas = reservas.stream().filter(EstadisticaService::generaIngreso).toList();

        Map<LocalDate, Double> dias = new LinkedHashMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            final LocalDate dia = d;
            Set<Long> ocupadas = new HashSet<>();
            for (Reserva r : validas) {
                if (!r.getFechaEntrada().isAfter(dia) && r.getFechaSalida().isAfter(dia)) {
                    ocupadas.add(r.getHabitacion().getIdHabitacion());
                }
            }
            dias.put(dia, operativas == 0 ? 0 : Math.min(1.0, (double) ocupadas.size() / operativas));
        }
        return dias;
    }

    /** Cantidad de reservas por estado, en orden fijo: Confirmada, En curso, Finalizada, Cancelada. */
    public Map<String, Long> reservasPorEstado(List<Reserva> enPeriodo) {
        Map<String, Long> estados = new LinkedHashMap<>();
        for (String e : List.of(CONFIRMADA, EN_CURSO, FINALIZADA, CANCELADA)) {
            estados.put(e, enPeriodo.stream().filter(r -> e.equals(r.getEstado())).count());
        }
        return estados;
    }

    /** Ingresos por tipo de habitación, de mayor a menor. */
    public Map<String, BigDecimal> ingresosPorTipo(List<Reserva> enPeriodo) {
        Map<String, BigDecimal> porTipo = enPeriodo.stream()
                .filter(EstadisticaService::generaIngreso)
                .collect(Collectors.groupingBy(r -> r.getHabitacion().getTipo(),
                        Collectors.reducing(BigDecimal.ZERO, EstadisticaService::total, BigDecimal::add)));
        return porTipo.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }
}
