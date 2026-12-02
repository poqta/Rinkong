package ni.edu.uam.rinkong.componentes;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.function.Function;

/**
 * Búsqueda rápida sobre una tabla: mientras se escribe en el campo, la tabla
 * muestra solo las filas que contienen el texto (sin importar mayúsculas ni tildes).
 * Se mantiene el ordenamiento por columnas.
 */
public final class BuscadorTabla {

    private BuscadorTabla() {
    }

    /**
     * @param tabla    tabla a filtrar
     * @param datos    lista original (el controlador la sigue actualizando con setAll)
     * @param campo    campo de texto donde el usuario escribe
     * @param texto    texto de cada fila en el que se busca
     * @param contador etiqueta opcional donde se muestra "x de y registros" (puede ser null)
     */
    public static <T> void aplicar(TableView<T> tabla, ObservableList<T> datos, TextField campo,
                                   Function<T, String> texto, Label contador) {
        FilteredList<T> filtrados = new FilteredList<>(datos, t -> true);
        SortedList<T> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);

        Runnable actualizarContador = () -> {
            if (contador == null) return;
            int total = datos.size();
            int vistos = filtrados.size();
            contador.setText(vistos == total ? total + " registro(s)" : vistos + " de " + total + " registro(s)");
        };

        campo.textProperty().addListener((obs, antes, ahora) -> {
            String[] palabras = ComboBuscable.normalizar(ahora).split("\\s+");
            filtrados.setPredicate(fila -> {
                String candidato = ComboBuscable.normalizar(texto.apply(fila));
                for (String palabra : palabras) {
                    if (!candidato.contains(palabra)) return false;
                }
                return true;
            });
            actualizarContador.run();
        });
        datos.addListener((javafx.collections.ListChangeListener<T>) c -> actualizarContador.run());
        actualizarContador.run();
    }
}
