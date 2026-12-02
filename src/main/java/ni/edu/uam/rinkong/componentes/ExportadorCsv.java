package ni.edu.uam.rinkong.componentes;

import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Exporta lo que muestra una tabla (con sus filtros y orden actuales) a un archivo CSV
 * que se abre directamente en Excel.
 *
 * Usa ";" como separador y UTF-8 con BOM para que Excel en español muestre bien
 * las columnas y las tildes.
 */
public final class ExportadorCsv {

    private static final String SEPARADOR = ";";

    private ExportadorCsv() {
    }

    /** Pide dónde guardar y exporta la tabla. */
    public static void exportar(TableView<?> tabla, String nombreBase) {
        if (tabla.getItems().isEmpty()) {
            Notificacion.error(tabla, "La tabla no tiene filas para exportar");
            return;
        }
        FileChooser selector = new FileChooser();
        selector.setTitle("Exportar a Excel (CSV)");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));
        selector.setInitialFileName(nombreBase + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm")) + ".csv");
        File documentos = new File(System.getProperty("user.home"), "Documents");
        if (documentos.isDirectory()) {
            selector.setInitialDirectory(documentos);
        }

        File archivo = selector.showSaveDialog(tabla.getScene().getWindow());
        if (archivo == null) return;
        if (!archivo.getName().toLowerCase().endsWith(".csv")) {
            archivo = new File(archivo.getParentFile(), archivo.getName() + ".csv");
        }

        try {
            int filas = escribir(tabla, archivo);
            Notificacion.exito(tabla, filas + " fila(s) exportadas a " + archivo.getName());
        } catch (IOException e) {
            Alert alerta = new Alert(Alert.AlertType.ERROR, "No se pudo guardar el archivo: " + e.getMessage());
            alerta.setHeaderText(null);
            alerta.initOwner(tabla.getScene().getWindow());
            alerta.showAndWait();
        }
    }

    /** Escribe el CSV y devuelve la cantidad de filas exportadas. */
    static int escribir(TableView<?> tabla, File archivo) throws IOException {
        List<? extends TableColumn<?, ?>> columnas = tabla.getVisibleLeafColumns();
        try (Writer w = Files.newBufferedWriter(archivo.toPath(), StandardCharsets.UTF_8)) {
            w.write('﻿'); // BOM: Excel reconoce el archivo como UTF-8
            w.write(linea(columnas.stream().map(TableColumn::getText).toList()));
            for (int i = 0; i < tabla.getItems().size(); i++) {
                final int fila = i;
                w.write(linea(columnas.stream().map(c -> {
                    Object valor = c.getCellData(fila);
                    return valor == null ? "" : valor.toString();
                }).toList()));
            }
        }
        return tabla.getItems().size();
    }

    private static String linea(List<String> valores) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.size(); i++) {
            if (i > 0) sb.append(SEPARADOR);
            sb.append(escapar(valores.get(i)));
        }
        return sb.append("\r\n").toString();
    }

    /** Pone entre comillas los valores que tienen separador, comillas o saltos de línea. */
    static String escapar(String valor) {
        if (valor.contains(SEPARADOR) || valor.contains("\"") || valor.contains("\n") || valor.contains("\r")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }
}
