package ni.edu.uam.rinkong.componentes;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

/**
 * Muestra los estados (Confirmada, Ocupada, Disponible...) como "insignias" de color
 * dentro de las tablas, para reconocerlos de un vistazo.
 */
public final class Insignias {

    private Insignias() {
    }

    /** Hace que la columna muestre su texto como una insignia de color. */
    public static <T> void aplicar(TableColumn<T, String> columna) {
        columna.setCellFactory(col -> new TableCell<>() {
            private final Label insignia = new Label();

            @Override
            protected void updateItem(String estado, boolean vacio) {
                super.updateItem(estado, vacio);
                setText(null);
                if (vacio || estado == null || estado.isBlank()) {
                    setGraphic(null);
                    return;
                }
                insignia.setText(estado);
                insignia.getStyleClass().setAll("label", "badge", claseDe(estado));
                setGraphic(insignia);
            }
        });
    }

    /** Clase CSS de la insignia según el estado (ej. "badge-confirmada"). */
    public static String claseDe(String estado) {
        return "badge-" + ComboBuscable.normalizar(estado).replace(' ', '-');
    }
}
