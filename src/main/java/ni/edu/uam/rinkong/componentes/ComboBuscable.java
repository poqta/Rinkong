package ni.edu.uam.rinkong.componentes;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.StringConverter;

import java.text.Normalizer;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Convierte un ComboBox normal en uno en el que se puede ESCRIBIR PARA BUSCAR.
 *
 * - Mientras el usuario escribe, la lista se filtra (sin importar mayúsculas ni tildes,
 *   y cada palabra se busca por separado: "car mart" encuentra "Carlos Martínez").
 * - Enter elige la primera coincidencia; flecha abajo abre la lista.
 * - Al salir del campo, si el texto no corresponde a ningún elemento, se limpia.
 *
 * Uso:
 * <pre>
 *   ComboBuscable&lt;Huesped&gt; buscable = ComboBuscable.aplicar(cmbHuesped, h -&gt; h.getNombre());
 *   buscable.setDatos(huespedService.listar());
 * </pre>
 */
public final class ComboBuscable<T> {

    private final ComboBox<T> combo;
    private final Function<T, String> texto;
    private final ObservableList<T> todos = FXCollections.observableArrayList();
    private final FilteredList<T> filtrados = new FilteredList<>(todos, t -> true);

    // Evita que los cambios hechos por el propio código vuelvan a filtrar la lista
    private boolean actualizando;

    private ComboBuscable(ComboBox<T> combo, Function<T, String> texto) {
        this.combo = combo;
        this.texto = texto;

        // Si el ComboBox ya tenía elementos, se conservan
        todos.setAll(combo.getItems());

        combo.setEditable(true);
        combo.setItems(filtrados);
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T valor) {
                return valor == null ? "" : texto.apply(valor);
            }

            @Override
            public T fromString(String escrito) {
                return resolver(escrito);
            }
        });

        TextField editor = combo.getEditor();

        // Filtra cada vez que cambia el texto escrito
        editor.textProperty().addListener((obs, antes, ahora) -> {
            if (!actualizando) {
                Platform.runLater(this::filtrar);
            }
        });

        // Al salir del campo se confirma la selección (o se limpia si no es válida)
        editor.focusedProperty().addListener((obs, antes, enfocado) -> {
            if (!enfocado) {
                confirmar();
            }
        });

        editor.addEventFilter(KeyEvent.KEY_PRESSED, evento -> {
            if (evento.getCode() == KeyCode.ENTER) {
                if (!coincideConValor(editor.getText()) && !filtrados.isEmpty()) {
                    seleccionar(filtrados.get(0));
                    evento.consume();
                }
            } else if (evento.getCode() == KeyCode.DOWN && !combo.isShowing()) {
                combo.show();
            } else if (evento.getCode() == KeyCode.ESCAPE) {
                combo.hide();
            }
        });
    }

    /** Hace que el ComboBox permita escribir para buscar. */
    public static <T> ComboBuscable<T> aplicar(ComboBox<T> combo, Function<T, String> texto) {
        return new ComboBuscable<>(combo, texto);
    }

    /** Reemplaza los elementos del ComboBox (conserva el valor elegido). */
    public void setDatos(Collection<? extends T> datos) {
        actualizando = true;
        try {
            T valor = combo.getValue();
            filtrados.setPredicate(t -> true);
            todos.setAll(datos);
            combo.setValue(valor);
        } finally {
            actualizando = false;
        }
    }

    /** Todos los elementos (sin filtro). */
    public List<T> getDatos() {
        return todos;
    }

    /** Elige un elemento por código. */
    public void seleccionar(T valor) {
        actualizando = true;
        try {
            filtrados.setPredicate(t -> true);
            combo.setValue(valor);
            combo.getEditor().setText(valor == null ? "" : texto.apply(valor));
            combo.getEditor().positionCaret(combo.getEditor().getText().length());
        } finally {
            actualizando = false;
        }
        combo.hide();
    }

    /** Quita la selección y el texto escrito. */
    public void limpiar() {
        seleccionar(null);
    }

    // ================================================================ INTERNOS

    private void filtrar() {
        TextField editor = combo.getEditor();
        String escrito = editor.getText() == null ? "" : editor.getText();

        // El texto viene de una selección: se muestra la lista completa
        if (coincideConValor(escrito)) {
            if (filtrados.getPredicate() != null) {
                actualizando = true;
                try {
                    filtrados.setPredicate(t -> true);
                } finally {
                    actualizando = false;
                }
            }
            return;
        }

        int antes = filtrados.size();
        actualizando = true;
        try {
            // El usuario cambió el texto: el valor anterior ya no es válido.
            // Quitar el valor borra el texto del editor, por eso se vuelve a poner.
            if (combo.getValue() != null) {
                combo.setValue(null);
            }
            filtrados.setPredicate(crearFiltro(escrito));
            if (!escrito.equals(editor.getText())) {
                editor.setText(escrito);
                editor.positionCaret(escrito.length());
            }
        } finally {
            actualizando = false;
        }

        if (!editor.isFocused()) return;

        if (filtrados.isEmpty()) {
            combo.hide();
        } else if (!combo.isShowing()) {
            combo.show();
        } else if (antes != filtrados.size()) {
            // Vuelve a abrir la lista para que tome el nuevo alto
            combo.hide();
            combo.show();
        }
    }

    private void confirmar() {
        String escrito = combo.getEditor().getText();
        if (coincideConValor(escrito)) {
            return;
        }
        T elegido = resolver(escrito);
        seleccionar(elegido);
    }

    /**
     * Busca el elemento que corresponde al texto: primero una coincidencia exacta y,
     * si no la hay, el único elemento que contenga lo escrito.
     */
    private T resolver(String escrito) {
        if (escrito == null || escrito.isBlank()) return null;
        String buscado = normalizar(escrito);
        for (T item : todos) {
            if (normalizar(texto.apply(item)).equals(buscado)) {
                return item;
            }
        }
        Predicate<T> filtro = crearFiltro(escrito);
        List<T> coincidencias = todos.stream().filter(filtro).limit(2).toList();
        return coincidencias.size() == 1 ? coincidencias.get(0) : null;
    }

    private boolean coincideConValor(String escrito) {
        T valor = combo.getValue();
        return valor != null && texto.apply(valor).equals(escrito);
    }

    private Predicate<T> crearFiltro(String escrito) {
        String[] palabras = normalizar(escrito).split("\\s+");
        return item -> {
            String candidato = normalizar(texto.apply(item));
            for (String palabra : palabras) {
                if (!candidato.contains(palabra)) return false;
            }
            return true;
        };
    }

    // Minúsculas y sin tildes, para que "Martinez" encuentre "Martínez"
    public static String normalizar(String valor) {
        if (valor == null) return "";
        return Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}
