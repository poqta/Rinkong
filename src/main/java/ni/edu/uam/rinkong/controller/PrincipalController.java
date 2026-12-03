package ni.edu.uam.rinkong.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import ni.edu.uam.rinkong.PrincipalApplication;
import ni.edu.uam.rinkong.componentes.Animaciones;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.componentes.CambioContrasena;
import ni.edu.uam.rinkong.componentes.Dialogos;
import ni.edu.uam.rinkong.componentes.ExportadorCsv;
import ni.edu.uam.rinkong.componentes.Inactividad;
import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.componentes.Tema;
import ni.edu.uam.rinkong.model.Configuracion;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.service.ConfiguracionService;
import ni.edu.uam.rinkong.service.CuentaService;
import ni.edu.uam.rinkong.service.Moneda;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.model.Usuario;
import ni.edu.uam.rinkong.seguridad.Sesion;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.HuespedService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Ventana principal de Rinkong.
 *
 * - Menú lateral: cada módulo se abre DENTRO de la misma ventana (sin ventanas sueltas).
 * - Panel de inicio: ocupación del día, llegadas y salidas, mapa de habitaciones
 *   y próximas llegadas, con accesos rápidos a las tareas de recepción.
 */
public class PrincipalController {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter DIA_CORTO = DateTimeFormatter.ofPattern("EEE d MMM", ES);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final int MAX_LLEGADAS = 6;

    // Estados del mapa de habitaciones
    private static final String DISPONIBLE = "Disponible";
    private static final String OCUPADA = "Ocupada";
    private static final String MANTENIMIENTO = "Mantenimiento";

    @FXML
    private Button btnInicio;
    @FXML
    private Button btnHabitaciones;
    @FXML
    private Button btnHuespedes;
    @FXML
    private Button btnReservas;
    @FXML
    private Button btnReportes;
    @FXML
    private Button btnOfertas;
    @FXML
    private Button btnEstadisticas;
    @FXML
    private Button btnUsuarios;
    @FXML
    private Label lblAtajos;
    @FXML
    private Button btnCalendario;
    @FXML
    private Button btnLimpieza;
    @FXML
    private Button btnConfiguracion;
    @FXML
    private Label lblMarca;
    @FXML
    private Label lblPendientesConteo;
    @FXML
    private VBox listaPendientes;
    @FXML
    private Label lblTipoCambio;
    @FXML
    private Label lblTipoCambioFecha;
    @FXML
    private javafx.scene.control.TextField txtConvertir;
    @FXML
    private Label lblConvertido;
    @FXML
    private Button btnBitacora;
    @FXML
    private Label lblSeccionAdmin;
    @FXML
    private Label lblAvatarMenu;
    @FXML
    private Label lblUsuarioMenu;
    @FXML
    private Label lblRolMenu;
    @FXML
    private Label lblAvatar;
    @FXML
    private Label lblPerfilNombre;
    @FXML
    private Label lblPerfilRol;
    @FXML
    private GridPane gridAccesos;
    @FXML
    private Button btnAccesoHabitaciones;
    @FXML
    private Button btnAccesoEstadisticas;
    @FXML
    private ToggleButton tglModoOscuro;
    @FXML
    private Region icoTema;

    @FXML
    private StackPane contenedor;
    @FXML
    private ScrollPane panelInicio;

    @FXML
    private Label lblFecha;
    @FXML
    private Label lblSaludo;
    @FXML
    private Label lblOcupacion;
    @FXML
    private Label lblOcupacionNota;
    @FXML
    private ProgressBar pbOcupacion;
    @FXML
    private Label lblLlegadas;
    @FXML
    private Label lblLlegadasNota;
    @FXML
    private Label lblSalidas;
    @FXML
    private Label lblSalidasNota;
    @FXML
    private Label lblReservas;
    @FXML
    private Label lblHuespedes;
    @FXML
    private Label lblEstadoSistema;

    @FXML
    private ToggleGroup grupoFiltro;
    @FXML
    private ToggleButton tglTodas;
    @FXML
    private ToggleButton tglDisponibles;
    @FXML
    private ToggleButton tglOcupadas;
    @FXML
    private ToggleButton tglMantenimiento;
    @FXML
    private Label lblLeyendaDisponibles;
    @FXML
    private Label lblLeyendaOcupadas;
    @FXML
    private Label lblLeyendaMantenimiento;
    @FXML
    private FlowPane flowHabitaciones;
    @FXML
    private VBox listaLlegadas;

    // Permiten utilizar los métodos de los Service para consultar la información
    private final HabitacionService habitacionService = new HabitacionService();
    private final HuespedService huespedService = new HuespedService();
    private final ReservaService reservaService = new ReservaService();

    // Minutos sin uso tras los que se cierra la sesión (se puede cambiar con -Drinkong.inactividad.minutos=5)
    private static final double MINUTOS_INACTIVIDAD =
            Double.parseDouble(System.getProperty("rinkong.inactividad.minutos", "15"));

    private Inactividad inactividad;

    // Módulo abierto (para F5 = volver a cargarlo)
    private String moduloActual;
    private Button botonActual;

    // Mosaicos del mapa con el estado calculado de cada uno (para filtrar sin consultar de nuevo)
    private final Map<Node, String> estadoPorMosaico = new HashMap<>();

    @FXML
    public void initialize() {
        // El botón queda enlazado con el tema: al pulsarlo cambian todas las ventanas abiertas
        tglModoOscuro.selectedProperty().bindBidirectional(Tema.modoOscuroProperty());
        tglModoOscuro.selectedProperty().addListener((obs, a, oscuro) -> actualizarBotonTema(oscuro));
        actualizarBotonTema(tglModoOscuro.isSelected());

        // Siempre queda un filtro elegido en el mapa
        grupoFiltro.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true);
            } else {
                aplicarFiltroMapa();
            }
        });

        actual = this;
        mostrarMarca();
        txtConvertir.textProperty().addListener((o, a, b) -> convertir());
        mostrarUsuario();
        aplicarPermisos();

        boolean mac = System.getProperty("os.name", "").toLowerCase().contains("mac");
        String tecla = mac ? "⌘" : "Ctrl+";
        lblAtajos.setText("Atajos: " + tecla + "N nueva reserva · " + tecla + "F buscar · "
                + tecla + "E exportar a Excel · F5 actualizar");

        // Atajos de teclado e inactividad: se configuran cuando la ventana ya tiene escena
        contenedor.sceneProperty().addListener((obs, antes, escena) -> {
            if (escena != null && antes == null) {
                configurarAtajos(escena);
                inactividad = Inactividad.vigilar(contenedor, Duration.minutes(MINUTOS_INACTIVIDAD), this::expirarSesion);
            }
        });

        marcarActivo(btnInicio);
        Platform.runLater(this::cargarEstadisticas);
    }

    // ================================================================ SESIÓN Y PERMISOS

    // Muestra el nombre, rol e iniciales del usuario que inició sesión
    private void mostrarUsuario() {
        Usuario u = Sesion.getUsuario();
        String nombre = u == null ? "Invitado" : u.getNombre();
        String rol = u == null ? "Sin sesión" : u.getRol();
        String iniciales = inicialesDe(nombre);
        lblUsuarioMenu.setText(nombre);
        lblRolMenu.setText(rol);
        lblAvatarMenu.setText(iniciales);
        lblPerfilNombre.setText(nombre);
        lblPerfilRol.setText(rol);
        lblAvatar.setText(iniciales);
    }

    /**
     * Recepcionista: Panel, Reservas, Huéspedes y Ofertas.
     * Administrador: además Habitaciones, Reportes, Estadísticas y Usuarios.
     */
    private void aplicarPermisos() {
        boolean admin = Sesion.esAdministrador();
        for (javafx.scene.Node n : List.of(btnHabitaciones, btnReportes, btnEstadisticas,
                lblSeccionAdmin, btnUsuarios, btnBitacora, btnConfiguracion, btnAccesoHabitaciones, btnAccesoEstadisticas)) {
            n.setVisible(admin);
            n.setManaged(admin);
        }

        // Reacomoda los accesos rápidos visibles en dos columnas, sin huecos
        List<javafx.scene.Node> visibles = gridAccesos.getChildren().stream()
                .filter(javafx.scene.Node::isVisible).toList();
        gridAccesos.getChildren().setAll(visibles);
        for (int i = 0; i < visibles.size(); i++) {
            GridPane.setColumnIndex(visibles.get(i), i % 2);
            GridPane.setRowIndex(visibles.get(i), i / 2);
        }
    }

    /** Cierra la sesión y vuelve a la pantalla de inicio de sesión. */
    @FXML
    public void CerrarSesion() {
        if (!Dialogos.confirmar(contenedor, "¿Cerrar sesión?",
                "Volverá a la pantalla de inicio de sesión.", "Cerrar sesión", false)) {
            return;
        }
        Auditoria.registrar(Auditoria.CIERRE_SESION, Auditoria.SESION,
                Sesion.getUsuario() == null ? null : Sesion.getUsuario().getIdUsuario(), "Cierre manual");
        salir();
    }

    @FXML
    public void CambiarContrasena() {
        CambioContrasena.mostrar(contenedor.getScene().getWindow());
    }

    // La sesión se cierra sola tras varios minutos sin uso
    private void expirarSesion() {
        Auditoria.registrar(Auditoria.SESION_EXPIRADA, Auditoria.SESION,
                Sesion.getUsuario() == null ? null : Sesion.getUsuario().getIdUsuario(),
                "Sin actividad durante " + formatearMinutos(MINUTOS_INACTIVIDAD));
        Stage principal = salir();
        Alert aviso = new Alert(Alert.AlertType.INFORMATION,
                "La sesión se cerró porque no hubo actividad durante " + formatearMinutos(MINUTOS_INACTIVIDAD)
                        + ". Inicie sesión de nuevo para continuar.");
        aviso.setTitle("Sesión cerrada");
        aviso.setHeaderText("Sesión cerrada por inactividad");
        aviso.initOwner(principal);
        aviso.show();
    }

    // Cierra las ventanas secundarias (visor, historial...) y vuelve a la pantalla de inicio de sesión
    private Stage salir() {
        if (inactividad != null) inactividad.detener();
        Stage principal = (Stage) contenedor.getScene().getWindow();
        new java.util.ArrayList<>(javafx.stage.Window.getWindows()).stream()
                .filter(w -> w != principal && w instanceof Stage)
                .forEach(w -> ((Stage) w).close());
        PrincipalApplication.mostrarLogin(principal);
        return principal;
    }

    private static String formatearMinutos(double minutos) {
        return minutos >= 1 ? Math.round(minutos) + " minuto(s)" : Math.round(minutos * 60) + " segundos";
    }

    // ================================================================ ATAJOS DE TECLADO

    private void configurarAtajos(javafx.scene.Scene escena) {
        var atajos = escena.getAccelerators();
        // SHORTCUT = Ctrl en Windows/Linux y Cmd en Mac
        atajos.put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.N,
                javafx.scene.input.KeyCombination.SHORTCUT_DOWN), this::Reservas);
        atajos.put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F,
                javafx.scene.input.KeyCombination.SHORTCUT_DOWN), this::enfocarBuscador);
        atajos.put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.E,
                javafx.scene.input.KeyCombination.SHORTCUT_DOWN), this::exportarTabla);
        atajos.put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F5), this::recargar);
    }

    // Ctrl+F: pone el cursor en el buscador del módulo abierto
    private void enfocarBuscador() {
        Node actualNodo = contenedor.getChildren().isEmpty() ? null : contenedor.getChildren().get(0);
        if (actualNodo == null) return;
        Node buscador = actualNodo.lookup("#txtBuscar");
        if (buscador == null) buscador = actualNodo.lookup(".buscador");
        if (buscador != null) {
            buscador.requestFocus();
        } else {
            Notificacion.error(contenedor, "Este módulo no tiene buscador");
        }
    }

    // Ctrl+E: exporta a CSV la tabla del módulo abierto
    private void exportarTabla() {
        Node actualNodo = contenedor.getChildren().isEmpty() ? null : contenedor.getChildren().get(0);
        Node tabla = actualNodo == null ? null : actualNodo.lookup(".tabla");
        if (tabla instanceof javafx.scene.control.TableView<?> t) {
            ExportadorCsv.exportar(t, botonActual == null ? "Tabla" : botonActual.getText().replace(' ', '_'));
        } else {
            Notificacion.error(contenedor, "Este módulo no tiene una tabla para exportar");
        }
    }

    // F5: vuelve a cargar el módulo abierto (o el panel de inicio)
    private void recargar() {
        if (moduloActual == null) {
            Inicio();
        } else {
            mostrarModulo(moduloActual, botonActual, null);
        }
    }

    private static String inicialesDe(String nombre) {
        // Toma la primera letra de las dos primeras palabras (ignora símbolos como "·")
        StringBuilder ini = new StringBuilder();
        for (String parte : nombre.trim().split("\\s+")) {
            if (!parte.isEmpty() && Character.isLetter(parte.charAt(0))) {
                ini.append(parte.charAt(0));
                if (ini.length() == 2) break;
            }
        }
        return ini.length() == 0 ? "?" : ini.toString().toUpperCase(ES);
    }

    // ================================================================ NAVEGACIÓN

    @FXML
    public void Inicio() {
        moduloActual = null;
        botonActual = btnInicio;
        contenedor.getChildren().setAll(panelInicio);
        marcarActivo(btnInicio);
        Animaciones.aparecer(panelInicio);
        cargarEstadisticas();
    }

    @FXML
    public void Habitaciones() {
        if (!soloAdministrador()) return;
        mostrarModulo("habitacion-view.fxml", btnHabitaciones, null);
    }

    @FXML
    public void Huespedes() {
        mostrarModulo("huesped-view.fxml", btnHuespedes, null);
    }

    @FXML
    public void Reservas() {
        mostrarModulo("reserva-view.fxml", btnReservas, null);
    }

    @FXML
    public void Reportes() {
        if (!soloAdministrador()) return;
        mostrarModulo("reporte-view.fxml", btnReportes, null);
    }

    @FXML
    public void Ofertas() {
        mostrarModulo("oferta-view.fxml", btnOfertas, null);
    }

    @FXML
    public void Estadisticas() {
        if (soloAdministrador()) {
            mostrarModulo("estadistica-view.fxml", btnEstadisticas, null);
        }
    }

    @FXML
    public void Usuarios() {
        if (soloAdministrador()) {
            mostrarModulo("usuario-view.fxml", btnUsuarios, null);
        }
    }

    @FXML
    public void Limpieza() {
        mostrarModulo("limpieza-view.fxml", btnLimpieza, null);
    }

    @FXML
    public void Configuracion() {
        if (soloAdministrador()) {
            mostrarModulo("configuracion-view.fxml", btnConfiguracion, null);
        }
    }

    /** Vuelve a mostrar el nombre del hotel y el tipo de cambio (después de cambiar la configuración). */
    public static void actualizarMarca() {
        if (actual != null) actual.mostrarMarca();
    }

    private void mostrarMarca() {
        Configuracion c = ConfiguracionService.actual();
        lblMarca.setText(c.getNombreHotel());
        // Nombres largos: letra más chica y hasta dos líneas
        lblMarca.setMinHeight(Region.USE_PREF_SIZE);
        lblMarca.setStyle(c.getNombreHotel().length() > 14 ? "-fx-font-size: 16px;" : "");
        lblMarca.setTooltip(new Tooltip(c.getNombreHotel()));
        lblTipoCambio.setText("US$ 1 = C$ " + c.getTipoCambio().setScale(2, java.math.RoundingMode.HALF_UP));
        lblTipoCambioFecha.setText(c.getTipoCambioFecha() == null ? "Actualícelo en Configuración"
                : "Actualizado el " + c.getTipoCambioFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        if (contenedor.getScene() != null && contenedor.getScene().getWindow() instanceof Stage st) {
            st.setTitle(c.getNombreHotel() + " · Rinkong");
        }
        convertir();
    }

    // Convertidor rápido US$ -> C$ del panel de inicio
    private void convertir() {
        try {
            String t = txtConvertir.getText() == null ? "" : txtConvertir.getText().strip().replace(",", "");
            java.math.BigDecimal usd = t.isEmpty() ? java.math.BigDecimal.ONE : new java.math.BigDecimal(t);
            lblConvertido.setText(Moneda.enCordobas(usd));
        } catch (NumberFormatException e) {
            lblConvertido.setText("—");
        }
    }

    @FXML
    public void Calendario() {
        mostrarModulo("calendario-view.fxml", btnCalendario, null);
    }

    @FXML
    public void Bitacora() {
        if (soloAdministrador()) {
            mostrarModulo("bitacora-view.fxml", btnBitacora, null);
        }
    }

    // ---- Navegación desde el calendario (los módulos no conocen la ventana principal)

    private static PrincipalController actual;

    /** Abre Reservas con una habitación y una fecha de entrada ya elegidas. */
    public static void nuevaReservaDesdeCalendario(Habitacion habitacion, LocalDate entrada) {
        if (actual != null) {
            actual.mostrarModulo("reserva-view.fxml", actual.btnReservas,
                    (ReservaController c) -> c.preseleccionar(habitacion, entrada));
        }
    }

    /** Abre Reservas con la reserva indicada seleccionada. */
    public static void abrirReservaDesdeCalendario(Long idReserva) {
        if (actual != null) {
            actual.mostrarModulo("reserva-view.fxml", actual.btnReservas,
                    (ReservaController c) -> c.seleccionarReserva(idReserva));
        }
    }

    // Evita abrir módulos de administración con el rol Recepcionista
    private boolean soloAdministrador() {
        if (Sesion.esAdministrador()) return true;
        mostrarError("Esta sección solo está disponible para el rol Administrador.");
        return false;
    }

    /**
     * Carga el FXML del módulo y lo muestra en el área de contenido.
     * Se vuelve a cargar cada vez para que siempre muestre los datos actuales.
     */
    private <C> void mostrarModulo(String archivoFXML, Button boton, Consumer<C> alAbrir) {
        try {
            FXMLLoader loader = new FXMLLoader(PrincipalApplication.class.getResource(archivoFXML));
            Parent modulo = loader.load();
            moduloActual = archivoFXML;
            botonActual = boton;
            contenedor.getChildren().setAll(modulo);
            marcarActivo(boton);
            Animaciones.aparecer(modulo);

            if (alAbrir != null) {
                C controlador = loader.getController();
                alAbrir.accept(controlador);
            }
        } catch (IOException e) {
            mostrarError("No se pudo abrir el módulo: " + e.getMessage());
        } catch (RuntimeException e) {
            mostrarError("Error al cargar el módulo: " + e.getMessage());
        }
    }

    // Resalta en el menú el módulo que está abierto
    private void marcarActivo(Button activo) {
        for (Button b : List.of(btnInicio, btnHabitaciones, btnHuespedes, btnReservas, btnReportes, btnOfertas,
                btnEstadisticas, btnUsuarios, btnCalendario, btnBitacora, btnLimpieza, btnConfiguracion)) {
            b.getStyleClass().remove("activo");
        }
        activo.getStyleClass().add("activo");
    }

    private void actualizarBotonTema(boolean oscuro) {
        tglModoOscuro.setText(oscuro ? "Modo claro" : "Modo oscuro");
        icoTema.getStyleClass().removeAll("icono-luna", "icono-sol");
        icoTema.getStyleClass().add(oscuro ? "icono-sol" : "icono-luna");
    }

    // ================================================================ PANEL DE INICIO

    // Consulta PostgreSQL y actualiza los indicadores, el mapa y las llegadas
    private void cargarEstadisticas() {
        LocalDate hoy = LocalDate.now();
        lblFecha.setText(capitalizar(hoy.format(FECHA_LARGA)).toUpperCase(ES));
        lblSaludo.setText(saludo());

        try {
            List<Habitacion> habitaciones = habitacionService.listar();
            List<Reserva> reservas = reservaService.listar();
            int totalHuespedes = huespedService.listar().size();

            // Activas = confirmadas + en curso (el huésped ya hizo check-in)
            List<Reserva> confirmadas = reservas.stream()
                    .filter(Reserva::esActiva)
                    .toList();

            // Habitaciones con un huésped alojado hoy (entró y todavía no sale)
            Set<Long> ocupadasHoy = confirmadas.stream()
                    .filter(r -> !r.getFechaEntrada().isAfter(hoy) && r.getFechaSalida().isAfter(hoy))
                    .map(r -> r.getHabitacion().getIdHabitacion())
                    .collect(Collectors.toSet());

            long llegadasHoy = confirmadas.stream().filter(r -> r.getFechaEntrada().equals(hoy)).count();
            long pendientesCheckIn = confirmadas.stream()
                    .filter(r -> r.getFechaEntrada().equals(hoy) && Reserva.CONFIRMADA.equals(r.getEstado())).count();
            long salidasHoy = confirmadas.stream().filter(r -> r.getFechaSalida().equals(hoy)).count();

            // Calcula el estado de cada habitación para el mapa
            Map<Long, String> estados = new HashMap<>();
            for (Habitacion h : habitaciones) {
                String estado;
                if (MANTENIMIENTO.equals(h.getEstado())) {
                    estado = MANTENIMIENTO;
                } else if (ocupadasHoy.contains(h.getIdHabitacion()) || OCUPADA.equals(h.getEstado())) {
                    estado = OCUPADA;
                } else {
                    estado = DISPONIBLE;
                }
                estados.put(h.getIdHabitacion(), estado);
            }
            long ocupadas = estados.values().stream().filter(OCUPADA::equals).count();
            long mantenimiento = estados.values().stream().filter(MANTENIMIENTO::equals).count();
            long operativas = habitaciones.size() - mantenimiento;

            // Indicadores
            double porcentaje = operativas == 0 ? 0 : (double) ocupadas / operativas;
            lblOcupacion.setText(Math.round(porcentaje * 100) + " %");
            pbOcupacion.setProgress(porcentaje);
            lblOcupacionNota.setText(ocupadas + " de " + operativas + " habitaciones operativas");
            lblLlegadas.setText(String.valueOf(llegadasHoy));
            lblLlegadasNota.setText(pendientesCheckIn == 0
                    ? (llegadasHoy == 0 ? "Sin llegadas programadas" : "Todos ya hicieron check-in")
                    : pendientesCheckIn + " pendiente(s) de check-in");
            lblSalidas.setText(String.valueOf(salidasHoy));
            lblSalidasNota.setText(salidasHoy == 1 ? "Check-out programado" : "Check-out programados");
            lblReservas.setText(String.valueOf(confirmadas.size()));
            lblHuespedes.setText(totalHuespedes + " huéspedes registrados");
            lblEstadoSistema.setText("Base de datos conectada");

            construirMapa(habitaciones, estados, confirmadas, hoy);
            construirLlegadas(confirmadas, hoy);
            construirPendientes(habitaciones, confirmadas, hoy);
            mostrarMarca();

        } catch (RuntimeException e) {
            lblEstadoSistema.setText("Sin conexión a la base de datos");
            mostrarError("No se pudieron cargar los datos: " + e.getMessage());
        }
    }

    // Dibuja un mosaico por habitación, coloreado según su estado de hoy
    private void construirMapa(List<Habitacion> habitaciones, Map<Long, String> estados,
                               List<Reserva> confirmadas, LocalDate hoy) {
        flowHabitaciones.getChildren().clear();
        estadoPorMosaico.clear();

        List<Habitacion> ordenadas = new ArrayList<>(habitaciones);
        ordenadas.sort(Comparator.comparing(Habitacion::getNumero));

        for (Habitacion h : ordenadas) {
            String estado = estados.get(h.getIdHabitacion());

            Label numero = new Label(h.getNumero());
            numero.getStyleClass().add("tile-numero");
            Label tipo = new Label(h.getTipo());
            tipo.getStyleClass().add("tile-tipo");
            Label lblEstado = new Label(estado);
            lblEstado.getStyleClass().add("tile-estado");

            VBox mosaico = new VBox(1, numero, tipo, lblEstado);
            if (!Habitacion.LIMPIA.equals(h.getEstadoLimpieza())) {
                Label limpieza = new Label("● " + h.getEstadoLimpieza());
                limpieza.getStyleClass().add("tile-limpieza");
                mosaico.getChildren().add(limpieza);
            }
            mosaico.getStyleClass().addAll("habitacion-tile", "tile-" + estado.toLowerCase());
            Tooltip.install(mosaico, crearTooltip(h, estado, confirmadas, hoy));
            Animaciones.crecerAlPasar(mosaico);

            // Clic: abre Reservas con la habitación ya elegida
            mosaico.setOnMouseClicked(e -> mostrarModulo("reserva-view.fxml", btnReservas,
                    (ReservaController c) -> c.preseleccionarHabitacion(h)));

            estadoPorMosaico.put(mosaico, estado);
            flowHabitaciones.getChildren().add(mosaico);
        }

        long disp = estadoPorMosaico.values().stream().filter(DISPONIBLE::equals).count();
        long ocup = estadoPorMosaico.values().stream().filter(OCUPADA::equals).count();
        long mant = estadoPorMosaico.values().stream().filter(MANTENIMIENTO::equals).count();
        lblLeyendaDisponibles.setText("Disponibles (" + disp + ")");
        lblLeyendaOcupadas.setText("Ocupadas (" + ocup + ")");
        lblLeyendaMantenimiento.setText("Mantenimiento (" + mant + ")");

        aplicarFiltroMapa();
    }

    // Texto que aparece al pasar el mouse sobre una habitación
    private Tooltip crearTooltip(Habitacion h, String estado, List<Reserva> confirmadas, LocalDate hoy) {
        StringBuilder texto = new StringBuilder("Habitación " + h.getNumero() + " · " + h.getTipo()
                + "\n$" + h.getPrecioNoche() + " por noche · " + estado);

        List<Reserva> deLaHabitacion = confirmadas.stream()
                .filter(r -> r.getHabitacion().getIdHabitacion().equals(h.getIdHabitacion()))
                .filter(r -> r.getFechaSalida().isAfter(hoy) || r.getFechaSalida().equals(hoy))
                .sorted(Comparator.comparing(Reserva::getEntrada))
                .toList();

        deLaHabitacion.stream()
                .filter(r -> !r.getFechaEntrada().isAfter(hoy))
                .findFirst()
                .ifPresent(r -> texto.append("\nHuésped: ").append(nombre(r))
                        .append(" (sale ").append(r.getSalida().format(FECHA_HORA)).append(")"));
        deLaHabitacion.stream()
                .filter(r -> r.getFechaEntrada().isAfter(hoy))
                .findFirst()
                .ifPresent(r -> texto.append("\nPróxima llegada: ").append(r.getEntrada().format(FECHA_HORA)));

        texto.append("\n\nClic para reservar");
        Tooltip tooltip = new Tooltip(texto.toString());
        tooltip.setShowDelay(Duration.millis(250));
        return tooltip;
    }

    private void aplicarFiltroMapa() {
        String filtro = null;
        if (tglDisponibles.isSelected()) filtro = DISPONIBLE;
        if (tglOcupadas.isSelected()) filtro = OCUPADA;
        if (tglMantenimiento.isSelected()) filtro = MANTENIMIENTO;

        for (Map.Entry<Node, String> e : estadoPorMosaico.entrySet()) {
            boolean visible = filtro == null || filtro.equals(e.getValue());
            e.getKey().setVisible(visible);
            e.getKey().setManaged(visible);
        }
    }

    // Lista de las próximas reservas confirmadas que llegan (de hoy en adelante)
    private void construirLlegadas(List<Reserva> confirmadas, LocalDate hoy) {
        listaLlegadas.getChildren().clear();

        List<Reserva> proximas = confirmadas.stream()
                .filter(r -> Reserva.CONFIRMADA.equals(r.getEstado()))
                .filter(r -> !r.getFechaEntrada().isBefore(hoy))
                .sorted(Comparator.comparing(Reserva::getEntrada))
                .limit(MAX_LLEGADAS)
                .toList();

        if (proximas.isEmpty()) {
            Label vacio = new Label("No hay llegadas programadas");
            vacio.getStyleClass().add("vacio");
            listaLlegadas.getChildren().add(vacio);
            return;
        }

        for (Reserva r : proximas) {
            Label avatar = new Label(iniciales(r));
            avatar.getStyleClass().add("avatar");

            Label lblNombre = new Label(nombre(r));
            lblNombre.getStyleClass().add("llegada-nombre");
            long noches = ChronoUnit.DAYS.between(r.getFechaEntrada(), r.getFechaSalida());
            Label detalle = new Label("Hab. " + r.getHabitacion().getNumero() + " · "
                    + r.getHabitacion().getTipo() + " · " + noches + (noches == 1 ? " noche" : " noches"));
            detalle.getStyleClass().add("llegada-detalle");
            VBox textos = new VBox(1, lblNombre, detalle);
            HBox.setHgrow(textos, Priority.ALWAYS);

            Label cuando = new Label(diaRelativo(r.getFechaEntrada(), hoy));
            cuando.getStyleClass().add("llegada-cuando");
            Label hora = new Label(r.getHoraEntrada().format(HORA));
            hora.getStyleClass().add("llegada-hora");
            VBox derecha = new VBox(1, cuando, hora);
            derecha.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

            HBox fila = new HBox(10, avatar, textos, derecha);
            fila.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            fila.getStyleClass().add("llegada-fila");
            Tooltip.install(fila, new Tooltip("Abrir la reserva #" + r.getIdReserva()));

            // Clic: abre Reservas con esa reserva seleccionada
            Long id = r.getIdReserva();
            fila.setOnMouseClicked(e -> mostrarModulo("reserva-view.fxml", btnReservas,
                    (ReservaController c) -> c.seleccionarReserva(id)));

            listaLlegadas.getChildren().add(fila);
        }
    }

    /**
     * Pendientes de recepción: llegadas atrasadas, salidas vencidas, cuentas con saldo
     * y habitaciones sucias que reciben huéspedes hoy. Cada fila lleva a donde se resuelve.
     */
    private void construirPendientes(List<Habitacion> habitaciones, List<Reserva> activas, LocalDate hoy) {
        listaPendientes.getChildren().clear();
        java.time.LocalDateTime ahora = java.time.LocalDateTime.now();
        int total = 0;

        for (Reserva r : activas) {
            if (Reserva.CONFIRMADA.equals(r.getEstado()) && r.getFechaEntrada().isBefore(hoy) && r.getFechaSalida().isAfter(hoy)) {
                agregarPendiente("pendiente-alerta", "Llegada atrasada", nombre(r) + " · Hab. " + r.getHabitacion().getNumero()
                        + " · debía llegar el " + r.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM")),
                        () -> abrirReservaDesdeCalendario(r.getIdReserva()));
                total++;
            }
        }
        for (Reserva r : activas) {
            if (!r.getSalida().isAfter(ahora)) {
                agregarPendiente("pendiente-alerta", "Check-out vencido", nombre(r) + " · Hab. " + r.getHabitacion().getNumero()
                        + " · debía salir " + r.getSalida().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")),
                        () -> abrirReservaDesdeCalendario(r.getIdReserva()));
                total++;
            } else if (r.getFechaSalida().equals(hoy)) {
                agregarPendiente("pendiente-aviso", "Sale hoy", nombre(r) + " · Hab. " + r.getHabitacion().getNumero()
                        + " · check-out hasta las " + r.getSalida().format(HORA),
                        () -> abrirReservaDesdeCalendario(r.getIdReserva()));
                total++;
            }
        }
        try {
            List<Reserva> enCurso = activas.stream().filter(r -> Reserva.EN_CURSO.equals(r.getEstado())).toList();
            Map<Long, java.math.BigDecimal> saldos = new CuentaService().saldos(enCurso);
            for (Reserva r : enCurso) {
                java.math.BigDecimal saldo = saldos.getOrDefault(r.getIdReserva(), java.math.BigDecimal.ZERO);
                if (saldo.compareTo(new java.math.BigDecimal("0.01")) >= 0) {
                    agregarPendiente("pendiente-dinero", "Saldo pendiente", nombre(r) + " · Hab. " + r.getHabitacion().getNumero()
                            + " · " + Moneda.ambos(saldo),
                            () -> CuentaController.abrir(contenedor.getScene().getWindow(), r.getIdReserva(), this::cargarEstadisticas));
                    total++;
                }
            }
        } catch (RuntimeException e) {
            // Si las tablas de cuenta no existen todavía (migración pendiente), no se muestran saldos
        }
        for (Habitacion h : habitaciones) {
            boolean llegaHoy = activas.stream().anyMatch(r -> Reserva.CONFIRMADA.equals(r.getEstado())
                    && r.getHabitacion().getIdHabitacion().equals(h.getIdHabitacion()) && r.getFechaEntrada().equals(hoy));
            if (llegaHoy && !Habitacion.LIMPIA.equals(h.getEstadoLimpieza())) {
                agregarPendiente("pendiente-aviso", "Limpiar antes de la llegada", "Hab. " + h.getNumero()
                        + " está " + h.getEstadoLimpieza().toLowerCase() + " y hoy llega un huésped", this::Limpieza);
                total++;
            }
        }

        lblPendientesConteo.setText(total == 0 ? "Todo en orden" : total + " pendiente(s)");
        if (total > MAX_PENDIENTES) {
            Label mas = new Label("y " + (total - MAX_PENDIENTES) + " más · revise Reservas o el Calendario");
            mas.getStyleClass().add("vacio");
            listaPendientes.getChildren().add(mas);
        }
        if (total == 0) {
            Label vacio = new Label("No hay llegadas atrasadas, salidas vencidas, saldos ni habitaciones por limpiar.");
            vacio.getStyleClass().add("vacio");
            listaPendientes.getChildren().add(vacio);
        }
    }

    private static final int MAX_PENDIENTES = 8;

    private void agregarPendiente(String estilo, String titulo, String detalle, Runnable accion) {
        if (listaPendientes.getChildren().size() >= MAX_PENDIENTES) return;
        Label t = new Label(titulo);
        t.getStyleClass().add("pendiente-titulo");
        Label d = new Label(detalle);
        d.getStyleClass().add("llegada-detalle");
        Region marca = new Region();
        marca.getStyleClass().addAll("pendiente-marca", estilo);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        Label ir = new Label("Resolver ›");
        ir.getStyleClass().add("pendiente-ir");
        HBox fila = new HBox(10, marca, new VBox(1, t, d), espacio, ir);
        fila.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        fila.getStyleClass().add("llegada-fila");
        fila.setOnMouseClicked(e -> accion.run());
        listaPendientes.getChildren().add(fila);
    }

    // ================================================================ AUXILIARES

    private static String saludo() {
        int hora = LocalTime.now().getHour();
        if (hora < 12) return "Buenos días";
        if (hora < 19) return "Buenas tardes";
        return "Buenas noches";
    }

    private static String diaRelativo(LocalDate fecha, LocalDate hoy) {
        if (fecha.equals(hoy)) return "Hoy";
        if (fecha.equals(hoy.plusDays(1))) return "Mañana";
        return capitalizar(fecha.format(DIA_CORTO).replace(".", ""));
    }

    private static String nombre(Reserva r) {
        return r.getHuesped().getNombre() + " " + r.getHuesped().getApellido();
    }

    private static String iniciales(Reserva r) {
        String n = r.getHuesped().getNombre();
        String a = r.getHuesped().getApellido();
        return ((n == null || n.isBlank() ? "" : n.substring(0, 1))
                + (a == null || a.isBlank() ? "" : a.substring(0, 1))).toUpperCase(ES);
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    // Muestra una alerta cuando ocurre un error al cargar datos o un módulo
    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        Platform.runLater(alert::showAndWait);
    }
}
