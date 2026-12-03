package ni.edu.uam.rinkong.reporte;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import ni.edu.uam.rinkong.model.Reserva;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Genera el reporte de reservas en PDF con JasperReports.
 *
 * Flujo: plantilla .jrxml -> se compila (JasperReport) -> se llena con las filas (JasperPrint)
 *        -> se muestra en el visor (vista previa) -> se exporta a PDF donde elija el usuario.
 */
public class ReporteReservaService {

    private static final String PLANTILLA = "/ni/edu/uam/rinkong/reportes/reporte-reservas.jrxml";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** La plantilla se compila una sola vez y se reutiliza. */
    private JasperReport plantillaCompilada;

    /**
     * Llena la plantilla con los datos y devuelve el reporte listo para mostrarse
     * en el visor (vista previa) o exportarse a PDF.
     *
     * @param reservas     reservas ya filtradas
     * @param descripcion  texto con los filtros aplicados (se imprime en el encabezado)
     */
    public JasperPrint llenar(List<Reserva> reservas, String descripcion) {
        if (reservas == null || reservas.isEmpty()) {
            throw new IllegalArgumentException("No hay reservas con los filtros seleccionados");
        }

        // Convierte cada reserva en una fila con los datos necesarios para el PDF
        List<FilaReporteReserva> filas = reservas.stream()
                .map(FilaReporteReserva::new)
                .toList();

        // Calcula el ingreso total sin incluir las reservas canceladas
        BigDecimal ingresoTotal = filas.stream()
                .filter(f -> !"Cancelada".equals(f.getEstado()))
                .map(FilaReporteReserva::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Prepara los parámetros que se mostrarán en el encabezado y resumen
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("FILTROS", descripcion == null || descripcion.isBlank() ? "Todas las reservas" : descripcion);
        parametros.put("GENERADO", FECHA_HORA.format(LocalDateTime.now()));
        parametros.put("HOTEL_NOMBRE", ni.edu.uam.rinkong.service.ConfiguracionService.actual().getNombreHotel());
        parametros.put("TIPO_CAMBIO", ni.edu.uam.rinkong.service.ConfiguracionService.actual().getTipoCambio());
        parametros.put("INGRESO_TOTAL", ingresoTotal);

        try {
            // Llena la plantilla con los parámetros y las filas de reservas
            return JasperFillManager.fillReport(
                    plantilla(), parametros, new JRBeanCollectionDataSource(filas));
        } catch (JRException e) {
            throw new IllegalStateException("No se pudo generar el reporte: " + e.getMessage(), e);
        }
    }

    /**
     * Genera el PDF directamente, sin vista previa.
     *
     * @param reservas     reservas ya filtradas
     * @param descripcion  texto con los filtros aplicados (se imprime en el encabezado)
     * @param destino      archivo PDF donde se guarda el reporte
     */
    public Path generarPdf(List<Reserva> reservas, String descripcion, Path destino) {
        if (destino == null) {
            throw new IllegalArgumentException("Seleccione dónde guardar el reporte");
        }
        JasperPrint impresion = llenar(reservas, descripcion);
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

    // Carga y compila la plantilla JRXML solamente cuando sea necesario
    private JasperReport plantilla() throws JRException {
        if (plantillaCompilada == null) {
            try (InputStream jrxml = ReporteReservaService.class.getResourceAsStream(PLANTILLA)) {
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
