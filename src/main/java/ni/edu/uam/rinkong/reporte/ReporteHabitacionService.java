
package ni.edu.uam.rinkong.reporte;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reporte de TODAS las habitaciones del hotel, estén ocupadas o no, con el huésped y las
 * fechas de su reserva activa, y un resumen final con los totales de habitaciones y huéspedes.
 *
 * Estado de cada habitación (calculado con las reservas confirmadas):
 *  - Mantenimiento: la habitación está marcada así.
 *  - Ocupada: tiene una reserva confirmada que incluye el día de hoy (o fue marcada Ocupada).
 *  - Reservada: tiene una reserva confirmada que empieza más adelante.
 *  - Disponible: no tiene reservas activas.
 */
public class ReporteHabitacionService {

    private static final String PLANTILLA = "/ni/edu/uam/rinkong/reportes/reporte-habitaciones.jrxml";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Guarda la plantilla compilada para reutilizarla
    private JasperReport plantillaCompilada;

    /**
     * Genera el PDF directamente, sin vista previa.
     *
     * @param habitaciones        todas las habitaciones
     * @param reservasConfirmadas todas las reservas con estado "Confirmada"
     * @param totalHuespedes      cantidad de huéspedes registrados
     * @param destino             archivo PDF donde se guarda el reporte
     */
    public Path generarPdf(List<Habitacion> habitaciones, List<Reserva> reservasConfirmadas,
                           int totalHuespedes, Path destino) {
        if (destino == null) {
            throw new IllegalArgumentException("Seleccione dónde guardar el reporte");
        }
        JasperPrint impresion = llenar(habitaciones, reservasConfirmadas, totalHuespedes);
        try {
            Path carpeta = destino.toAbsolutePath().getParent();
            if (carpeta != null) {
                Files.createDirectories(carpeta);
            }

            // Exporta el reporte generado a un archivo PDF
            JasperExportManager.exportReportToPdfFile(impresion, destino.toString());
            return destino;

        } catch (JRException | IOException e) {
            throw new IllegalStateException("No se pudo generar el reporte: " + e.getMessage(), e);
        }
    }

    /**
     * Llena la plantilla con los datos y devuelve el reporte listo para mostrarse
     * en el visor (vista previa) o exportarse a PDF.
     *
     * @param habitaciones        todas las habitaciones
     * @param reservasConfirmadas todas las reservas con estado "Confirmada"
     * @param totalHuespedes      cantidad de huéspedes registrados
     */
    public JasperPrint llenar(List<Habitacion> habitaciones, List<Reserva> reservasConfirmadas,
                              int totalHuespedes) {
        if (habitaciones == null || habitaciones.isEmpty()) {
            throw new IllegalArgumentException("No hay habitaciones registradas");
        }

        LocalDate hoy = LocalDate.now();
        List<FilaReporteHabitacion> filas = new ArrayList<>();
        int ocupadas = 0;
        int reservadas = 0;
        int disponibles = 0;
        int mantenimiento = 0;
        int reservasActivas = 0;

        // Ordena las habitaciones por número antes de generar el reporte
        List<Habitacion> ordenadas = new ArrayList<>(habitaciones);
        ordenadas.sort(Comparator.comparing(Habitacion::getNumero));

        for (Habitacion habitacion : ordenadas) {
            // Reservas confirmadas de esta habitación que todavía no han terminado
            List<Reserva> activas = reservasConfirmadas.stream()
                    .filter(r -> r.getHabitacion().getIdHabitacion().equals(habitacion.getIdHabitacion()))
                    .filter(r -> r.getFechaSalida().isAfter(hoy))
                    .sorted(Comparator.comparing(Reserva::getFechaEntrada))
                    .toList();
            reservasActivas += activas.size();

            // Comprueba si la habitación está ocupada actualmente
            boolean ocupadaHoy = "Ocupada".equals(habitacion.getEstado())
                    || activas.stream().anyMatch(r -> !r.getFechaEntrada().isAfter(hoy));

            // Estado general de la habitación (para el resumen)
            String estadoHabitacion;
            if ("Mantenimiento".equals(habitacion.getEstado())) {
                estadoHabitacion = "Mantenimiento";
                mantenimiento++;
            } else if (ocupadaHoy) {
                estadoHabitacion = "Ocupada";
                ocupadas++;
            } else if (!activas.isEmpty()) {
                estadoHabitacion = "Reservada";
                reservadas++;
            } else {
                estadoHabitacion = "Disponible";
                disponibles++;
            }

            // Agrega una fila por habitación o por cada reserva activa
            if (activas.isEmpty()) {
                filas.add(new FilaReporteHabitacion(habitacion, null, estadoHabitacion));
            } else {
                for (Reserva reserva : activas) {
                    // Cada fila dice si esa estadía es la de hoy (Ocupada) o una futura (Reservada)
                    String estadoFila;
                    if ("Mantenimiento".equals(estadoHabitacion)) {
                        estadoFila = "Mantenimiento";
                    } else if (!reserva.getFechaEntrada().isAfter(hoy)) {
                        estadoFila = "Ocupada";
                    } else {
                        estadoFila = "Reservada";
                    }
                    filas.add(new FilaReporteHabitacion(habitacion, reserva, estadoFila));
                }
            }
        }

        // Envía a JasperReports los datos que aparecen en el resumen del PDF
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("GENERADO", FECHA_HORA.format(LocalDateTime.now()));
        parametros.put("HOTEL_NOMBRE", ni.edu.uam.rinkong.service.ConfiguracionService.actual().getNombreHotel());
        parametros.put("TIPO_CAMBIO", ni.edu.uam.rinkong.service.ConfiguracionService.actual().getTipoCambio());
        parametros.put("TOTAL_HABITACIONES", ordenadas.size());
        parametros.put("OCUPADAS", ocupadas);
        parametros.put("RESERVADAS", reservadas);
        parametros.put("DISPONIBLES", disponibles);
        parametros.put("MANTENIMIENTO", mantenimiento);
        parametros.put("TOTAL_HUESPEDES", totalHuespedes);
        parametros.put("RESERVAS_ACTIVAS", reservasActivas);

        try {
            // Llena la plantilla con los parámetros y la lista de habitaciones
            return JasperFillManager.fillReport(
                    plantilla(), parametros, new JRBeanCollectionDataSource(filas));
        } catch (JRException e) {
            throw new IllegalStateException("No se pudo generar el reporte: " + e.getMessage(), e);
        }
    }

    // Carga y compila el archivo JRXML solamente cuando sea necesario
    private JasperReport plantilla() throws JRException {
        if (plantillaCompilada == null) {
            try (InputStream jrxml = ReporteHabitacionService.class.getResourceAsStream(PLANTILLA)) {
                if (jrxml == null) {
                    throw new IllegalStateException("No se encontró la plantilla " + PLANTILLA);
                }
                plantillaCompilada = JasperCompileManager.compileReport(jrxml);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la plantilla del reporte", e);
            }
        }
        return plantillaCompilada;
    }
}
