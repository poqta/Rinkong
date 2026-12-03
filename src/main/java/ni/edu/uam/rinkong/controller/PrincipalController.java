package ni.edu.uam.rinkong.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import ni.edu.uam.rinkong.PrincipalApplication;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.HuespedService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.io.IOException;

public class PrincipalController {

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
    private Label lblHabitaciones;
    @FXML
    private Label lblHuespedes;
    @FXML
    private Label lblReservas;

    // Permiten utilizar los métodos de los Service para consultar la información
    private final HabitacionService habitacionService = new HabitacionService();
    private final HuespedService huespedService = new HuespedService();
    private final ReservaService reservaService = new ReservaService();

    // Carga las estadísticas al abrir el panel principal
    @FXML
    public void initialize() {
        cargarEstadisticas();
    }

    // Carga las cantidades desde PostgreSQL
    private void cargarEstadisticas() {
        try {
            int totalHabitaciones = habitacionService.listar().size();
            int totalHuespedes = huespedService.listar().size();

            // Cuenta únicamente las reservas que tienen estado Confirmada
            long totalReservas = reservaService.listar().stream()
                    .filter(r -> "Confirmada".equals(r.getEstado()))
                    .count();

            // Actualiza los contadores que aparecen en el panel principal
            lblHabitaciones.setText(String.valueOf(totalHabitaciones));
            lblHuespedes.setText(String.valueOf(totalHuespedes));
            lblReservas.setText(String.valueOf(totalReservas));

        } catch (RuntimeException e) {
            mostrarError("No se pudieron cargar los datos: " + e.getMessage());
        }
    }

    // Actualiza las estadísticas al presionar Inicio
    @FXML
    public void Inicio() {
        cargarEstadisticas();
    }

    // Abre las diferentes ventanas desde el menú principal
    @FXML
    public void Habitaciones() {
        abrirVentana(
                "habitacion-view.fxml",
                "Rinkong - Gestión de Habitaciones"
        );
    }

    @FXML
    public void Huespedes() {
        abrirVentana(
                "huesped-view.fxml",
                "Rinkong - Gestión de Huéspedes"
        );
    }

    @FXML
    public void Reservas() {
        abrirVentana(
                "reserva-view.fxml",
                "Rinkong - Gestión de Reservas"
        );
    }

    @FXML
    public void Reportes() {
        abrirVentana(
                "reporte-view.fxml",
                "Rinkong - Reportes"
        );
    }

    @FXML
    public void Ofertas() {
        abrirVentana(
                "oferta-view.fxml",
                "Rinkong - Ofertas (Supabase)"
        );
    }

    // Carga el archivo FXML y lo muestra en una nueva ventana
    private void abrirVentana(String archivoFXML, String titulo) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    PrincipalApplication.class.getResource(archivoFXML)
            );

            // Carga los elementos de la interfaz definidos en el FXML
            Parent root = loader.load();

            // Crea la ventana y establece su título y contenido
            Stage ventana = new Stage();
            ventana.setTitle(titulo);
            ventana.setScene(new Scene(root));
            ventana.setResizable(false);

            // Actualiza los contadores al cerrar cualquier modulo
            ventana.setOnHidden(event -> cargarEstadisticas());

            ventana.show();

        } catch (IOException e) {
            mostrarError("No se pudo abrir la ventana: " + e.getMessage());

        } catch (RuntimeException e) {
            mostrarError("Error al cargar el módulo: " + e.getMessage());
        }
    }

    // Muestra una alerta cuando ocurre un error al cargar una ventana
    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
