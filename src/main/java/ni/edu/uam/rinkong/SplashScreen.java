package ni.edu.uam.rinkong;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * Pantalla de bienvenida animada que se muestra al abrir Rinkong.
 *
 * Secuencia (unos 3 segundos):
 *  1. Un círculo se dibuja con un punto que lo recorre.
 *  2. Aparece el logo dentro del círculo.
 *  3. "BIENVENIDO A" y luego "RINKONG" escrito letra por letra.
 *  4. Subtítulo y desvanecido hacia la ventana principal.
 *
 * Mientras tanto la aplicación se conecta a PostgreSQL (Hibernate) en segundo plano;
 * la pantalla se cierra cuando terminan las dos cosas, o al presionar "Omitir".
 */
public class SplashScreen {

    private static final double ANCHO = 1120;
    private static final double ALTO = 680;
    private static final double RADIO = 78;          // radio del círculo
    private static final double CENTRO = RADIO + 12; // centro dentro del panel del círculo
    private static final String TITULO = "RINKONG";

    private final Stage stage = new Stage(StageStyle.TRANSPARENT);
    private final StackPane raiz = new StackPane();
    private final Label lblEstado = new Label("Conectando con la base de datos...");

    private Timeline animacion;
    private Timeline escritura;
    private Runnable alTerminar;

    private boolean animacionTerminada;
    private boolean cargaTerminada;
    private boolean cerrando;

    public SplashScreen() {
        // ---------- Círculo que se dibuja ----------
        Circle anillo = new Circle(CENTRO, CENTRO, RADIO);
        anillo.setFill(null);
        anillo.setStroke(Color.rgb(255, 255, 255, 0.08));
        anillo.setStrokeWidth(2);

        Arc trazo = new Arc(CENTRO, CENTRO, RADIO, RADIO, 90, 0);
        trazo.setType(ArcType.OPEN);
        trazo.setFill(null);
        trazo.setStroke(Color.web("#9FBFCC"));
        trazo.setStrokeWidth(2.5);

        Circle punto = new Circle(CENTRO, CENTRO - RADIO, 4, Color.WHITE);
        // El punto sigue la punta del trazo
        trazo.lengthProperty().addListener((obs, anterior, largo) -> {
            double angulo = Math.toRadians(90 + largo.doubleValue());
            punto.setCenterX(CENTRO + RADIO * Math.cos(angulo));
            punto.setCenterY(CENTRO - RADIO * Math.sin(angulo));
        });

        // ---------- Logo ----------
        double tamLogo = (RADIO - 12) * 2;
        ImageView logo = new ImageView(new Image(
                SplashScreen.class.getResource("img/logo.png").toExternalForm()));
        logo.setFitWidth(tamLogo);
        logo.setFitHeight(tamLogo);
        logo.setPreserveRatio(false);
        logo.setSmooth(true);
        logo.setLayoutX(CENTRO - tamLogo / 2);
        logo.setLayoutY(CENTRO - tamLogo / 2);
        logo.setClip(new Circle(tamLogo / 2, tamLogo / 2, tamLogo / 2));

        Pane circulo = new Pane(anillo, trazo, logo, punto);
        circulo.setPrefSize(CENTRO * 2, CENTRO * 2);
        circulo.setMaxSize(CENTRO * 2, CENTRO * 2);

        // ---------- Textos ----------
        Label lblBienvenido = new Label("B I E N V E N I D O    A");
        lblBienvenido.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #7FA3B3;");

        Label lblTitulo = new Label("");
        lblTitulo.setMinHeight(80);
        lblTitulo.setStyle("-fx-font-family: 'Impact', 'Arial Black', sans-serif; "
                + "-fx-font-size: 64px; -fx-text-fill: white;");

        Label lblSubtitulo = new Label("H A B I T A C I O N E S   ·   H U É S P E D E S   ·   R E S E R V A S");
        lblSubtitulo.setStyle("-fx-font-size: 11px; -fx-text-fill: #9FBFCC;");

        VBox centro = new VBox(14, circulo, lblBienvenido, lblTitulo, lblSubtitulo);
        centro.setAlignment(Pos.CENTER);

        // ---------- Botón Omitir y estado de carga ----------
        Button btnOmitir = new Button("OMITIR");
        btnOmitir.setStyle("-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #CFE0E7; "
                + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 6; "
                + "-fx-border-color: rgba(255,255,255,0.15); -fx-border-radius: 6; -fx-cursor: hand;");
        btnOmitir.setOnAction(e -> omitir());
        StackPane.setAlignment(btnOmitir, Pos.TOP_RIGHT);
        StackPane.setMargin(btnOmitir, new Insets(22, 24, 0, 0));

        lblEstado.setStyle("-fx-font-size: 11px; -fx-text-fill: #6F8E9B;");
        StackPane.setAlignment(lblEstado, Pos.BOTTOM_CENTER);
        StackPane.setMargin(lblEstado, new Insets(0, 0, 26, 0));

        raiz.getChildren().addAll(centro, btnOmitir, lblEstado);
        raiz.setStyle("-fx-background-color: radial-gradient(center 50% 42%, radius 75%, #24475A, #0B141B); "
                + "-fx-background-radius: 14;");

        Scene escena = new Scene(raiz, ANCHO, ALTO);
        escena.setFill(Color.TRANSPARENT);
        stage.setScene(escena);
        stage.setTitle("Rinkong");

        // ---------- "RINKONG" letra por letra ----------
        escritura = new Timeline();
        for (int i = 1; i <= TITULO.length(); i++) {
            String parcial = TITULO.substring(0, i);
            escritura.getKeyFrames().add(new KeyFrame(Duration.millis(90.0 * i),
                    e -> lblTitulo.setText(parcial)));
        }

        // ---------- Línea de tiempo principal ----------
        animacion = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(trazo.lengthProperty(), 0),
                        new KeyValue(punto.opacityProperty(), 1),
                        new KeyValue(logo.opacityProperty(), 0),
                        new KeyValue(logo.scaleXProperty(), 0.6),
                        new KeyValue(logo.scaleYProperty(), 0.6),
                        new KeyValue(lblBienvenido.opacityProperty(), 0),
                        new KeyValue(lblSubtitulo.opacityProperty(), 0)),
                // 1) el círculo se dibuja
                new KeyFrame(Duration.seconds(0.9),
                        new KeyValue(trazo.lengthProperty(), -360, Interpolator.EASE_BOTH),
                        new KeyValue(punto.opacityProperty(), 1)),
                new KeyFrame(Duration.seconds(1.15),
                        new KeyValue(punto.opacityProperty(), 0)),
                // 2) aparece el logo
                new KeyFrame(Duration.seconds(0.6),
                        new KeyValue(logo.opacityProperty(), 0),
                        new KeyValue(logo.scaleXProperty(), 0.6),
                        new KeyValue(logo.scaleYProperty(), 0.6)),
                new KeyFrame(Duration.seconds(1.2),
                        new KeyValue(logo.opacityProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(logo.scaleXProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(logo.scaleYProperty(), 1, Interpolator.EASE_OUT)),
                // 3) "BIENVENIDO A" y "RINKONG"
                new KeyFrame(Duration.seconds(1.1),
                        new KeyValue(lblBienvenido.opacityProperty(), 0)),
                new KeyFrame(Duration.seconds(1.45),
                        new KeyValue(lblBienvenido.opacityProperty(), 1)),
                new KeyFrame(Duration.seconds(1.35), e -> escritura.play()),
                // 4) subtítulo
                new KeyFrame(Duration.seconds(2.1),
                        new KeyValue(lblSubtitulo.opacityProperty(), 0)),
                new KeyFrame(Duration.seconds(2.5),
                        new KeyValue(lblSubtitulo.opacityProperty(), 1)),
                // fin de la animación
                new KeyFrame(Duration.seconds(3.1), e -> {
                    animacionTerminada = true;
                    intentarCerrar();
                })
        );
    }

    /** Muestra la pantalla y arranca la animación. */
    public void mostrar(Runnable alTerminar) {
        this.alTerminar = alTerminar;
        stage.centerOnScreen();
        stage.show();
        animacion.play();
    }

    /** Se llama cuando terminó de conectarse a la base de datos. */
    public void cargaLista(String mensaje) {
        cargaTerminada = true;
        lblEstado.setText(mensaje);
        intentarCerrar();
    }

    private void omitir() {
        animacion.stop();
        escritura.stop();
        animacionTerminada = true;
        cargaTerminada = true;   // la ventana principal termina de conectarse sola
        intentarCerrar();
    }

    private void intentarCerrar() {
        if (!animacionTerminada || !cargaTerminada || cerrando) {
            return;
        }
        cerrando = true;
        FadeTransition desvanecer = new FadeTransition(Duration.millis(350), raiz);
        desvanecer.setFromValue(1);
        desvanecer.setToValue(0);
        desvanecer.setOnFinished(e -> {
            stage.close();
            if (alTerminar != null) {
                alTerminar.run();
            }
        });
        desvanecer.play();
    }
}
