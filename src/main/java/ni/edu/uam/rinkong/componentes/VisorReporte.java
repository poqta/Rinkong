package ni.edu.uam.rinkong.componentes;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;

import java.awt.Desktop;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Visor de reportes de JasperReports hecho en JavaFX.
 *
 * Muestra las páginas del reporte ya lleno (JasperPrint) ANTES de generar el PDF:
 * el usuario revisa los datos, navega entre páginas, cambia el zoom y, si está
 * conforme, pulsa "Guardar PDF" para elegir dónde guardarlo.
 */
public final class VisorReporte {

    // Las páginas se dibujan a 2x para que se vean nítidas al hacer zoom
    private static final float ESCALA_DIBUJO = 2f;
    private static final double ZOOM_MIN = 0.5;
    private static final double ZOOM_MAX = 2.0;

    private final JasperPrint impresion;
    private final String nombreArchivo;
    private final Stage ventana = new Stage();

    private final ImageView vistaPagina = new ImageView();
    private final ProgressIndicator cargando = new ProgressIndicator();
    private final Label lblPagina = new Label();
    private final Label lblZoom = new Label();
    private final Label lblEstado = new Label();
    private final Button btnAnterior = new Button("‹ Anterior");
    private final Button btnSiguiente = new Button("Siguiente ›");
    private final Button btnGuardar = new Button("Guardar PDF");
    private final ScrollPane desplazamiento = new ScrollPane();

    // Páginas ya dibujadas (para no volver a dibujarlas)
    private final Map<Integer, Image> paginas = new HashMap<>();

    private int paginaActual = 0;
    private double zoom = 1.0;

    private VisorReporte(Window duenio, JasperPrint impresion, String titulo, String nombreArchivo) {
        this.impresion = impresion;
        this.nombreArchivo = nombreArchivo;

        ventana.setTitle("Vista previa · " + titulo);
        if (duenio != null) {
            ventana.initOwner(duenio);
            ventana.initModality(Modality.WINDOW_MODAL);
        }
        ventana.setScene(new Scene(construir(titulo), 1040, 780));
        ventana.setMinWidth(640);
        ventana.setMinHeight(480);
    }

    /**
     * Abre el visor con el reporte ya lleno.
     *
     * @param duenio        ventana desde la que se abre
     * @param impresion     reporte lleno con los datos (JasperFillManager)
     * @param titulo        título que se muestra en la ventana
     * @param nombreArchivo nombre sugerido para el PDF (sin extensión)
     */
    public static void mostrar(Window duenio, JasperPrint impresion, String titulo, String nombreArchivo) {
        if (impresion == null || impresion.getPages().isEmpty()) {
            throw new IllegalArgumentException("El reporte no tiene páginas para mostrar");
        }
        VisorReporte visor = new VisorReporte(duenio, impresion, titulo, nombreArchivo);
        visor.ventana.show();
        visor.mostrarPagina(0);
    }

    // ================================================================ INTERFAZ

    private BorderPane construir(String titulo) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("tarjeta-titulo");
        Label lblDescripcion = new Label("Revise los datos antes de generar el PDF");
        lblDescripcion.getStyleClass().add("tarjeta-subtitulo");
        VBox textos = new VBox(2, lblTitulo, lblDescripcion);

        Button btnMenos = new Button("−");
        Button btnMas = new Button("+");
        Button btnAjustar = new Button("Ajustar al ancho");
        Button btnCerrar = new Button("Cerrar");
        for (Button b : new Button[]{btnAnterior, btnSiguiente, btnMenos, btnMas, btnAjustar, btnCerrar}) {
            b.getStyleClass().add("boton-secundario");
            // Los botones no se recortan: si falta espacio, se encoge el título
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        btnGuardar.setMinWidth(Region.USE_PREF_SIZE);
        textos.setMinWidth(0);
        btnGuardar.getStyleClass().addAll("boton", "boton-primario");
        btnGuardar.setPrefWidth(130);
        btnMenos.setPrefWidth(34);
        btnMas.setPrefWidth(34);

        lblPagina.getStyleClass().add("texto-leyenda");
        lblPagina.setMinWidth(Region.USE_PREF_SIZE);
        lblPagina.setAlignment(Pos.CENTER);
        lblZoom.getStyleClass().add("texto-leyenda");
        lblZoom.setMinWidth(45);
        lblZoom.setAlignment(Pos.CENTER);

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);

        HBox barra = new HBox(8, textos, espacio,
                btnAnterior, lblPagina, btnSiguiente,
                separadorVertical(),
                btnMenos, lblZoom, btnMas, btnAjustar,
                separadorVertical(),
                btnCerrar, btnGuardar);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("visor-barra");

        vistaPagina.setPreserveRatio(true);
        vistaPagina.setSmooth(true);
        vistaPagina.getStyleClass().add("visor-pagina");
        cargando.setMaxSize(48, 48);

        StackPane lienzo = new StackPane(vistaPagina, cargando);
        lienzo.setPadding(new Insets(24));
        lienzo.setAlignment(Pos.TOP_CENTER);
        lienzo.getStyleClass().add("visor-fondo");

        desplazamiento.setContent(lienzo);
        desplazamiento.setFitToWidth(true);
        desplazamiento.setPannable(true);
        desplazamiento.getStyleClass().add("visor-fondo");
        // El lienzo ocupa al menos el área visible, para centrar la página
        lienzo.minWidthProperty().bind(desplazamiento.widthProperty().subtract(2));
        lienzo.minHeightProperty().bind(desplazamiento.heightProperty().subtract(2));

        lblEstado.getStyleClass().add("mensaje");
        lblEstado.setText(impresion.getPages().size() + " página(s) · Los datos mostrados son los que se guardarán en el PDF");
        HBox pie = new HBox(lblEstado);
        pie.setPadding(new Insets(8, 16, 8, 16));
        pie.getStyleClass().add("visor-barra");

        BorderPane raiz = new BorderPane(desplazamiento, barra, null, pie, null);
        raiz.getStyleClass().add("principal");

        // Acciones
        btnAnterior.setOnAction(e -> mostrarPagina(paginaActual - 1));
        btnSiguiente.setOnAction(e -> mostrarPagina(paginaActual + 1));
        btnMenos.setOnAction(e -> cambiarZoom(zoom - 0.25));
        btnMas.setOnAction(e -> cambiarZoom(zoom + 0.25));
        btnAjustar.setOnAction(e -> ajustarAlAncho());
        btnCerrar.setOnAction(e -> ventana.close());
        btnGuardar.setOnAction(e -> guardarPdf());

        raiz.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.PAGE_DOWN || e.getCode() == KeyCode.RIGHT) mostrarPagina(paginaActual + 1);
            if (e.getCode() == KeyCode.PAGE_UP || e.getCode() == KeyCode.LEFT) mostrarPagina(paginaActual - 1);
            if (e.getCode() == KeyCode.ESCAPE) ventana.close();
        });

        actualizarZoom();
        return raiz;
    }

    private Region separadorVertical() {
        Region r = new Region();
        r.setPrefWidth(8);
        return r;
    }

    // ================================================================ PÁGINAS

    private void mostrarPagina(int indice) {
        int total = impresion.getPages().size();
        if (indice < 0 || indice >= total) return;
        paginaActual = indice;

        lblPagina.setText("Página " + (indice + 1) + " de " + total);
        btnAnterior.setDisable(indice == 0);
        btnSiguiente.setDisable(indice == total - 1);

        Image guardada = paginas.get(indice);
        if (guardada != null) {
            vistaPagina.setImage(guardada);
            cargando.setVisible(false);
            desplazamiento.setVvalue(0);
            return;
        }

        // Dibuja la página en segundo plano para no congelar la ventana
        cargando.setVisible(true);
        Task<Image> tarea = new Task<>() {
            @Override
            protected Image call() throws JRException {
                java.awt.Image awt = JasperPrintManager.printPageToImage(impresion, indice, ESCALA_DIBUJO);
                return convertir(awt);
            }
        };
        tarea.setOnSucceeded(e -> {
            paginas.put(indice, tarea.getValue());
            if (paginaActual == indice) {
                vistaPagina.setImage(tarea.getValue());
                cargando.setVisible(false);
                desplazamiento.setVvalue(0);
            }
        });
        tarea.setOnFailed(e -> {
            cargando.setVisible(false);
            lblEstado.setText("No se pudo mostrar la página: " + mensaje(tarea.getException()));
        });
        Thread hilo = new Thread(tarea, "visor-reporte");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Convierte la imagen de AWT que devuelve JasperReports en una imagen de JavaFX
    private static Image convertir(java.awt.Image awt) {
        int ancho = awt.getWidth(null);
        int alto = awt.getHeight(null);
        BufferedImage buffer;
        if (awt instanceof BufferedImage b && b.getType() == BufferedImage.TYPE_INT_ARGB) {
            buffer = b;
        } else {
            buffer = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = buffer.createGraphics();
            g.drawImage(awt, 0, 0, null);
            g.dispose();
        }
        int[] pixeles = buffer.getRGB(0, 0, ancho, alto, null, 0, ancho);
        WritableImage imagen = new WritableImage(ancho, alto);
        imagen.getPixelWriter().setPixels(0, 0, ancho, alto, PixelFormat.getIntArgbInstance(), pixeles, 0, ancho);
        return imagen;
    }

    // ================================================================ ZOOM

    private void cambiarZoom(double nuevo) {
        zoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, nuevo));
        actualizarZoom();
    }

    private void ajustarAlAncho() {
        double disponible = desplazamiento.getViewportBounds().getWidth() - 48;
        if (disponible > 0) {
            cambiarZoom(disponible / impresion.getPageWidth());
        }
    }

    private void actualizarZoom() {
        // A 100 % la página se ve de su tamaño real (1 punto = 1 píxel)
        vistaPagina.setFitWidth(impresion.getPageWidth() * zoom);
        lblZoom.setText(Math.round(zoom * 100) + " %");
    }

    // ================================================================ PDF

    private void guardarPdf() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar reporte en PDF");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        selector.setInitialFileName(nombreArchivo + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".pdf");
        File documentos = new File(System.getProperty("user.home"), "Documents");
        if (documentos.isDirectory()) {
            selector.setInitialDirectory(documentos);
        }

        File archivo = selector.showSaveDialog(ventana);
        if (archivo == null) {
            lblEstado.setText("Guardado cancelado");
            return;
        }
        if (!archivo.getName().toLowerCase().endsWith(".pdf")) {
            archivo = new File(archivo.getParentFile(), archivo.getName() + ".pdf");
        }
        final Path destino = archivo.toPath();

        // Exporta el PDF en segundo plano
        Task<Path> tarea = new Task<>() {
            @Override
            protected Path call() throws JRException, IOException {
                Path carpeta = destino.toAbsolutePath().getParent();
                if (carpeta != null) {
                    Files.createDirectories(carpeta);
                }
                JasperExportManager.exportReportToPdfFile(impresion, destino.toString());
                return destino;
            }
        };
        tarea.setOnRunning(e -> {
            btnGuardar.setDisable(true);
            lblEstado.setText("Generando PDF...");
        });
        tarea.setOnSucceeded(e -> {
            btnGuardar.setDisable(false);
            lblEstado.setText("PDF guardado en: " + destino);
            preguntarAbrir(destino);
        });
        tarea.setOnFailed(e -> {
            btnGuardar.setDisable(false);
            String error = "No se pudo generar el PDF: " + mensaje(tarea.getException());
            lblEstado.setText(error);
            Alert alerta = new Alert(Alert.AlertType.ERROR, error);
            alerta.setHeaderText(null);
            alerta.initOwner(ventana);
            alerta.showAndWait();
        });
        Thread hilo = new Thread(tarea, "exportar-pdf");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Pregunta si se desea abrir el PDF después de guardarlo
    private void preguntarAbrir(Path archivo) {
        ButtonType abrir = new ButtonType("Abrir PDF", ButtonBar.ButtonData.OK_DONE);
        ButtonType cerrar = new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = new Alert(Alert.AlertType.INFORMATION,
                "El reporte se guardó en:\n" + archivo, abrir, cerrar);
        alerta.setTitle("Reporte generado");
        alerta.setHeaderText("Reporte generado correctamente");
        alerta.initOwner(ventana);

        Optional<ButtonType> respuesta = alerta.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == abrir) {
            // Desktop (AWT) se usa en otro hilo para no bloquear JavaFX
            Thread hilo = new Thread(() -> {
                try {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(archivo.toFile());
                    }
                } catch (Exception ex) {
                    javafx.application.Platform.runLater(() -> lblEstado.setText(
                            "No se pudo abrir el PDF automáticamente. Búsquelo en: " + archivo));
                }
            }, "abrir-pdf");
            hilo.setDaemon(true);
            hilo.start();
        }
    }

    private static String mensaje(Throwable error) {
        return error == null || error.getMessage() == null ? "error inesperado" : error.getMessage();
    }
}
