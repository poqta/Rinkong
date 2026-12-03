package ni.edu.uam.rinkong.controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import ni.edu.uam.rinkong.componentes.ComboBuscable;
import ni.edu.uam.rinkong.componentes.Dialogos;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.componentes.SelectorHora;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.servicioweb.FiltroOfertas;
import ni.edu.uam.rinkong.servicioweb.FiltroOfertas.TipoFecha;
import ni.edu.uam.rinkong.servicioweb.Oferta;
import ni.edu.uam.rinkong.servicioweb.OfertaService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Ventana de ofertas.
 * - Las habitaciones se leen de PostgreSQL (Hibernate).
 * - Las ofertas se crean (POST) y se listan (GET) en Supabase, por el servicio web.
 * - Los filtros (habitación, título, descuento y rango de fechas/horas) se envían a Supabase,
 *   que devuelve solo las ofertas que los cumplen.
 */
public class OfertaController {

    // Formatos utilizados para mostrar las fechas en la tabla
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String TODAS = "Todas las habitaciones";

    @FXML
    private ComboBox<Habitacion> cmbHabitacion;
    @FXML
    private TextField txtTitulo;
    @FXML
    private TextField txtDescuento;
    @FXML
    private DatePicker dpDesde;
    @FXML
    private DatePicker dpHasta;
    @FXML
    private Label lblPrecio;
    @FXML
    private Button btnGuardar;
    @FXML
    private TableView<Oferta> tablaOfertas;
    @FXML
    private TableColumn<Oferta, String> colHabitacion;
    @FXML
    private TableColumn<Oferta, String> colTitulo;
    @FXML
    private TableColumn<Oferta, String> colDescuento;
    @FXML
    private TableColumn<Oferta, String> colDesde;
    @FXML
    private TableColumn<Oferta, String> colHasta;
    @FXML
    private TableColumn<Oferta, String> colCreada;
    @FXML
    private TableColumn<Oferta, String> colEstado;
    @FXML
    private Button btnModificar;
    @FXML
    private Button btnActivar;
    @FXML
    private Label lblModo;

    // Oferta elegida en la tabla para editarla
    private Oferta seleccionada;
    @FXML
    private Button btnRecargar;
    @FXML
    private Label lblMensaje;

    // Filtros de la consulta a Supabase
    @FXML
    private ComboBox<Object> cmbFiltroHabitacion;
    @FXML
    private TextField txtFiltroTitulo;
    @FXML
    private TextField txtFiltroDescuento;
    @FXML
    private ComboBox<TipoFecha> cmbTipoFecha;
    @FXML
    private DatePicker dpFiltroDesde;
    @FXML
    private SelectorHora hrFiltroDesde;
    @FXML
    private DatePicker dpFiltroHasta;
    @FXML
    private SelectorHora hrFiltroHasta;
    @FXML
    private CheckBox chkSoloActivas;
    @FXML
    private Button btnAplicarFiltros;
    @FXML
    private Button btnQuitarFiltros;

    // Permiten utilizar los métodos de habitaciones y del servicio web de ofertas
    private final HabitacionService habitacionService = new HabitacionService();
    private OfertaService ofertaService;

    private final ObservableList<Oferta> ofertas = FXCollections.observableArrayList();

    private ComboBuscable<Habitacion> buscadorHabitacion;
    private ComboBuscable<Object> buscadorFiltroHabitacion;

    // Configura la tabla, los controles y carga los datos al abrir la ventana
    @FXML
    public void initialize() {
        colHabitacion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().habitacionNumero()));
        colTitulo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().titulo()));
        colDescuento.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().descuento() + " %"));
        colDesde.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().vigenteDesde().format(FECHA)));
        colHasta.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().vigenteHasta().format(FECHA)));
        colCreada.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().creadaEn() == null ? "" : d.getValue().creadaEn().format(FECHA_HORA)));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().activa() ? "Activa" : "Inactiva"));
        Insignias.aplicar(colEstado);
        tablaOfertas.setItems(ofertas);
        tablaOfertas.getSelectionModel().selectedItemProperty().addListener((obs, a, oferta) -> seleccionar(oferta));

        // ComboBox de habitación en el que se puede escribir para buscar
        buscadorHabitacion = ComboBuscable.aplicar(cmbHabitacion,
                h -> h.getNumero() + " - " + h.getTipo() + "  ($" + h.getPrecioNoche() + ")");

        // Vista previa del precio con descuento
        cmbHabitacion.valueProperty().addListener((obs, a, b) -> actualizarPrecio());
        txtDescuento.textProperty().addListener((obs, a, b) -> actualizarPrecio());

        dpDesde.setValue(LocalDate.now());
        dpHasta.setValue(LocalDate.now().plusDays(7));

        configurarFiltros();
        actualizarBotones();

        // Habitaciones: vienen de PostgreSQL
        try {
            List<Habitacion> habitaciones = habitacionService.listar();
            buscadorHabitacion.setDatos(habitaciones);

            List<Object> opciones = new ArrayList<>();
            opciones.add(TODAS);
            opciones.addAll(habitaciones);
            buscadorFiltroHabitacion.setDatos(opciones);
            buscadorFiltroHabitacion.seleccionar(TODAS);
        } catch (RuntimeException e) {
            mostrarError("No se pudieron cargar las habitaciones: " + e.getMessage());
        }

        // Ofertas: vienen de Supabase
        try {
            ofertaService = new OfertaService();
            actualizarBotones();
            Recargar();
        } catch (RuntimeException e) {
            btnGuardar.setDisable(true);
            btnRecargar.setDisable(true);
            btnAplicarFiltros.setDisable(true);
            btnModificar.setDisable(true);
            btnActivar.setDisable(true);
            mostrarError(e.getMessage());
        }
    }

    // Prepara los controles de filtro (habitación, tipo de fecha y horas)
    private void configurarFiltros() {
        buscadorFiltroHabitacion = ComboBuscable.aplicar(cmbFiltroHabitacion, valor ->
                valor instanceof Habitacion h ? h.getNumero() + " - " + h.getTipo() : String.valueOf(valor));

        cmbTipoFecha.setItems(FXCollections.observableArrayList(TipoFecha.values()));
        cmbTipoFecha.setValue(TipoFecha.VIGENCIA);

        hrFiltroDesde.setHora(LocalTime.MIDNIGHT);
        hrFiltroHasta.setHora(LocalTime.of(23, 45));

        // Las horas solo tienen sentido al filtrar por fecha de creación
        cmbTipoFecha.valueProperty().addListener((obs, a, tipo) -> actualizarHoras());
        actualizarHoras();

        // Enter en los campos de texto aplica los filtros
        txtFiltroTitulo.setOnAction(e -> AplicarFiltros());
        txtFiltroDescuento.setOnAction(e -> AplicarFiltros());
    }

    private void actualizarHoras() {
        boolean conHora = cmbTipoFecha.getValue() == TipoFecha.CREACION;
        hrFiltroDesde.setDisable(!conHora);
        hrFiltroHasta.setDisable(!conHora);
    }

    /** GET a Supabase con los filtros elegidos. */
    @FXML
    public void Recargar() {
        FiltroOfertas filtro;
        try {
            filtro = leerFiltros();
            filtro.validar();
        } catch (RuntimeException e) {
            mostrarError(e.getMessage());
            return;
        }

        // Task permite consultar el servicio web sin detener la interfaz
        Task<List<Oferta>> tarea = new Task<>() {
            @Override
            protected List<Oferta> call() {
                return ofertaService.listar(filtro);
            }
        };

        tarea.setOnRunning(e -> {
            btnAplicarFiltros.setDisable(true);
            lblMensaje.setText("Consultando ofertas en Supabase...");
        });

        // Actualiza la tabla cuando termina la consulta
        tarea.setOnSucceeded(e -> {
            btnAplicarFiltros.setDisable(false);
            ofertas.setAll(tarea.getValue());
            lblMensaje.setText(ofertas.size() + " oferta(s) encontradas en Supabase" + describir(filtro));
        });

        tarea.setOnFailed(e -> {
            btnAplicarFiltros.setDisable(false);
            lblMensaje.setText(mensaje(tarea.getException()));
        });
        ejecutar(tarea);
    }

    /** Aplica los filtros (consulta de nuevo a Supabase). */
    @FXML
    public void AplicarFiltros() {
        if (ofertaService != null) {
            Recargar();
        }
    }

    /** Quita los filtros y trae todas las ofertas activas. */
    @FXML
    public void QuitarFiltros() {
        buscadorFiltroHabitacion.seleccionar(TODAS);
        txtFiltroTitulo.clear();
        txtFiltroDescuento.clear();
        cmbTipoFecha.setValue(TipoFecha.VIGENCIA);
        dpFiltroDesde.setValue(null);
        dpFiltroHasta.setValue(null);
        hrFiltroDesde.setHora(LocalTime.MIDNIGHT);
        hrFiltroHasta.setHora(LocalTime.of(23, 45));
        chkSoloActivas.setSelected(true);
        AplicarFiltros();
    }

    /** POST a Supabase: envía la oferta nueva. */
    @FXML
    public void Guardar() {
        Oferta nueva;
        try {
            nueva = leerFormulario();
        } catch (RuntimeException e) {
            mostrarError(e.getMessage());
            return;
        }

        // Envía la oferta al servicio web mediante una tarea
        Task<Oferta> tarea = new Task<>() {
            @Override
            protected Oferta call() {
                return ofertaService.crear(nueva);
            }
        };

        tarea.setOnRunning(e -> {
            btnGuardar.setDisable(true);
            lblMensaje.setText("Enviando oferta a Supabase...");
        });

        // Si se guarda correctamente, limpia los campos y recarga las ofertas
        tarea.setOnSucceeded(e -> {
            btnGuardar.setDisable(false);
            Limpiar();
            lblMensaje.setText("Oferta \"" + tarea.getValue().titulo() + "\" guardada en Supabase");
            Auditoria.registrar(Auditoria.CREACION, Auditoria.OFERTA, tarea.getValue().id(), describir(tarea.getValue()));
            Notificacion.exito(tablaOfertas, "Oferta \"" + tarea.getValue().titulo() + "\" guardada en Supabase");
            Recargar();
        });

        tarea.setOnFailed(e -> {
            btnGuardar.setDisable(false);
            mostrarError(mensaje(tarea.getException()));
        });
        ejecutar(tarea);
    }

    /** PATCH a Supabase: guarda los cambios de la oferta seleccionada. */
    @FXML
    public void Modificar() {
        if (seleccionada == null) {
            mostrarError("Seleccione en la tabla la oferta que desea modificar");
            return;
        }
        Oferta cambios;
        try {
            Oferta leida = leerFormulario();
            cambios = new Oferta(seleccionada.id(), leida.habitacionNumero(), leida.titulo(), leida.descuento(),
                    leida.vigenteDesde(), leida.vigenteHasta(), seleccionada.activa(), seleccionada.creadaEn());
        } catch (RuntimeException e) {
            mostrarError(e.getMessage());
            return;
        }
        ejecutarCambio(() -> ofertaService.actualizar(cambios), Auditoria.ACTUALIZACION, "Oferta modificada");
    }

    /** PATCH a Supabase: activa o desactiva la oferta seleccionada. */
    @FXML
    public void CambiarActiva() {
        if (seleccionada == null) {
            mostrarError("Seleccione una oferta en la tabla");
            return;
        }
        boolean activar = !seleccionada.activa();
        if (!activar && !Dialogos.confirmar(tablaOfertas, "¿Desactivar la oferta \"" + seleccionada.titulo() + "\"?",
                "Dejará de aplicarse a la cuenta de los huéspedes. Puede volver a activarla cuando quiera.",
                "Desactivar", true)) {
            return;
        }
        Long id = seleccionada.id();
        ejecutarCambio(() -> ofertaService.cambiarActiva(id, activar),
                activar ? Auditoria.ACTUALIZACION : Auditoria.DESACTIVACION,
                activar ? "Oferta activada" : "Oferta desactivada");
    }

    // Envía el cambio a Supabase en segundo plano y recarga la tabla
    private void ejecutarCambio(java.util.function.Supplier<Oferta> cambio, String accion, String mensaje) {
        Task<Oferta> tarea = new Task<>() {
            @Override
            protected Oferta call() {
                return cambio.get();
            }
        };
        tarea.setOnRunning(e -> {
            btnModificar.setDisable(true);
            btnActivar.setDisable(true);
            lblMensaje.setText("Enviando cambios a Supabase...");
        });
        tarea.setOnSucceeded(e -> {
            Oferta o = tarea.getValue();
            Auditoria.registrar(accion, Auditoria.OFERTA, o.id(), describir(o) + (o.activa() ? "" : " · inactiva"));
            Limpiar();
            lblMensaje.setText(mensaje + ": \"" + o.titulo() + "\"");
            Notificacion.exito(tablaOfertas, mensaje + ": \"" + o.titulo() + "\"");
            Recargar();
        });
        tarea.setOnFailed(e -> {
            actualizarBotones();
            mostrarError(mensaje(tarea.getException()));
        });
        ejecutar(tarea);
    }

    // Coloca en el formulario la oferta elegida en la tabla
    private void seleccionar(Oferta oferta) {
        seleccionada = oferta;
        actualizarBotones();
        if (oferta == null) return;
        Habitacion habitacion = buscadorHabitacion.getDatos().stream()
                .filter(h -> h.getNumero().equals(oferta.habitacionNumero()))
                .findFirst().orElse(null);
        buscadorHabitacion.seleccionar(habitacion);
        txtTitulo.setText(oferta.titulo());
        txtDescuento.setText(String.valueOf(oferta.descuento()));
        dpDesde.setValue(oferta.vigenteDesde());
        dpHasta.setValue(oferta.vigenteHasta());
        lblModo.setText("Editando: " + oferta.titulo());
    }

    // Habilita "Guardar oferta" para crear y "Guardar cambios / Desactivar" para editar
    private void actualizarBotones() {
        boolean editando = seleccionada != null;
        boolean conServicio = ofertaService != null;
        btnGuardar.setDisable(!conServicio || editando);
        btnModificar.setDisable(!conServicio || !editando);
        btnActivar.setDisable(!conServicio || !editando);
        boolean activa = !editando || seleccionada.activa();
        btnActivar.setText(activa ? "Desactivar" : "Activar");
        btnActivar.getStyleClass().removeAll("boton-peligro", "boton-exito");
        btnActivar.getStyleClass().add(activa ? "boton-peligro" : "boton-exito");
    }

    private static String describir(Oferta o) {
        return "\"" + o.titulo() + "\" · Hab. " + o.habitacionNumero() + " · -" + o.descuento() + "% · "
                + o.vigenteDesde().format(FECHA) + " → " + o.vigenteHasta().format(FECHA);
    }

    // Limpia los campos y restablece las fechas del formulario
    @FXML
    public void Limpiar() {
        tablaOfertas.getSelectionModel().clearSelection();
        seleccionada = null;
        lblModo.setText("Se enviará a Supabase al guardar");
        buscadorHabitacion.limpiar();
        txtTitulo.clear();
        txtDescuento.clear();
        dpDesde.setValue(LocalDate.now());
        dpHasta.setValue(LocalDate.now().plusDays(7));
        lblPrecio.setText("");
    }

    // Lee los filtros de la pantalla
    private FiltroOfertas leerFiltros() {
        String habitacion = cmbFiltroHabitacion.getValue() instanceof Habitacion h ? h.getNumero() : null;

        Integer descuentoMinimo = null;
        String textoDescuento = txtFiltroDescuento.getText() == null ? "" : txtFiltroDescuento.getText().trim();
        if (!textoDescuento.isEmpty()) {
            try {
                descuentoMinimo = Integer.parseInt(textoDescuento.replace("%", "").trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("El descuento mínimo debe ser un número entero (ej. 15)");
            }
        }

        TipoFecha tipo = cmbTipoFecha.getValue() == null ? TipoFecha.VIGENCIA : cmbTipoFecha.getValue();
        LocalDateTime desde = dpFiltroDesde.getValue() == null ? null
                : dpFiltroDesde.getValue().atTime(tipo == TipoFecha.CREACION ? hrFiltroDesde.getHora() : LocalTime.MIN);
        LocalDateTime hasta = dpFiltroHasta.getValue() == null ? null
                : dpFiltroHasta.getValue().atTime(tipo == TipoFecha.CREACION ? hrFiltroHasta.getHora() : LocalTime.MAX);

        return new FiltroOfertas(habitacion, txtFiltroTitulo.getText(), descuentoMinimo,
                tipo, desde, hasta, chkSoloActivas.isSelected());
    }

    // Texto corto con los filtros aplicados, para el mensaje inferior
    private String describir(FiltroOfertas filtro) {
        List<String> partes = new ArrayList<>();
        if (filtro.habitacionNumero() != null) partes.add("hab. " + filtro.habitacionNumero());
        if (filtro.texto() != null && !filtro.texto().isBlank()) partes.add("título \"" + filtro.texto().strip() + "\"");
        if (filtro.descuentoMinimo() != null) partes.add("desc. ≥ " + filtro.descuentoMinimo() + "%");
        DateTimeFormatter formato = filtro.tipoFecha() == TipoFecha.CREACION ? FECHA_HORA : FECHA;
        String sobre = filtro.tipoFecha() == TipoFecha.CREACION ? "creadas" : "vigentes";
        if (filtro.desde() != null) partes.add(sobre + " desde " + filtro.desde().format(formato));
        if (filtro.hasta() != null) partes.add(sobre + " hasta " + filtro.hasta().format(formato));
        if (!filtro.soloActivas()) partes.add("incluye inactivas");
        return partes.isEmpty() ? "" : " · Filtros: " + String.join(", ", partes);
    }

    // Obtiene los datos del formulario para crear una nueva oferta
    private Oferta leerFormulario() {
        Habitacion habitacion = cmbHabitacion.getValue();
        if (habitacion == null) {
            throw new IllegalArgumentException("Seleccione una habitación");
        }

        int descuento;
        try {
            descuento = Integer.parseInt(txtDescuento.getText().trim().replace("%", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El descuento debe ser un número entero (ej. 20)");
        }

        // La validación completa (título, rango 1-90, fechas) la hace OfertaService
        return new Oferta(habitacion.getNumero(), txtTitulo.getText(), descuento,
                dpDesde.getValue(), dpHasta.getValue());
    }

    // Calcula el precio por noche después de aplicar el descuento
    private void actualizarPrecio() {
        Habitacion habitacion = cmbHabitacion.getValue();
        if (habitacion == null) {
            lblPrecio.setText("");
            return;
        }

        try {
            int descuento = Integer.parseInt(txtDescuento.getText().trim().replace("%", ""));
            if (descuento < 1 || descuento > 90) {
                lblPrecio.setText("El descuento debe estar entre 1% y 90%");
                return;
            }

            // Utiliza BigDecimal para calcular el descuento con dos decimales
            BigDecimal precio = habitacion.getPrecioNoche();
            BigDecimal conOferta = precio
                    .multiply(BigDecimal.valueOf(100 - descuento))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            lblPrecio.setText("Precio con oferta: " + ni.edu.uam.rinkong.service.Moneda.ambos(conOferta)
                    + " por noche (antes " + ni.edu.uam.rinkong.service.Moneda.usd(precio) + ")");
        } catch (NumberFormatException e) {
            lblPrecio.setText("Precio normal: " + ni.edu.uam.rinkong.service.Moneda.ambos(habitacion.getPrecioNoche()) + " por noche");
        }
    }

    // Ejecuta las consultas en otro hilo para evitar que la ventana se congele
    private void ejecutar(Task<?> tarea) {
        Thread hilo = new Thread(tarea, "supabase-ofertas");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Obtiene el mensaje del error ocurrido durante la operación
    private String mensaje(Throwable error) {
        return error == null || error.getMessage() == null ? "Ocurrió un error inesperado" : error.getMessage();
    }

    // Muestra los errores en una alerta y en la ventana
    private void mostrarError(String mensaje) {
        lblMensaje.setText(mensaje);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
