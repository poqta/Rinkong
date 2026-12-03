package ni.edu.uam.rinkong.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ni.edu.uam.rinkong.dao.ConfiguracionDAO;
import ni.edu.uam.rinkong.model.Configuracion;
import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.seguridad.Sesion;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Configuración del hotel. Se lee una vez de la base y se guarda en memoria;
 * todas las pantallas la consultan con {@link #actual()}.
 */
public class ConfiguracionService {

    /** Servicio público y gratuito de tipos de cambio (no requiere clave). */
    private static final String URL_TIPO_CAMBIO = "https://open.er-api.com/v6/latest/USD";

    private static volatile Configuracion enMemoria;

    private final ConfiguracionDAO dao = new ConfiguracionDAO();

    /**
     * La configuración vigente. Si todavía no se ha leído, la lee de la base;
     * si la base no responde, usa los valores por defecto.
     */
    public static Configuracion actual() {
        Configuracion c = enMemoria;
        if (c == null) {
            synchronized (ConfiguracionService.class) {
                if (enMemoria == null) {
                    try {
                        enMemoria = new ConfiguracionDAO().obtener();
                    } catch (RuntimeException e) {
                        return new Configuracion();
                    }
                }
                c = enMemoria;
            }
        }
        return c;
    }

    /** Vuelve a leer la configuración de la base. */
    public static void recargar() {
        enMemoria = null;
        actual();
    }

    /** Guarda la configuración (solo Administrador) y la deja vigente. */
    public Configuracion guardar(Configuracion c) {
        Sesion.exigirAdministrador();
        validar(c);
        Configuracion antes = actual();
        boolean cambioTipo = antes.getTipoCambio().compareTo(c.getTipoCambio()) != 0;
        if (cambioTipo || c.getTipoCambioFecha() == null) {
            c.setTipoCambioFecha(LocalDateTime.now());
        }
        dao.guardar(c);
        enMemoria = c;

        StringBuilder detalle = new StringBuilder(c.getNombreHotel());
        if (cambioTipo) {
            detalle.append(" · tipo de cambio C$ ").append(antes.getTipoCambio().stripTrailingZeros().toPlainString())
                    .append(" → C$ ").append(c.getTipoCambio().stripTrailingZeros().toPlainString());
        }
        detalle.append(" · IVA ").append(c.getIva().stripTrailingZeros().toPlainString()).append("%")
                .append(" · INTUR ").append(c.getImpuestoTurismo().stripTrailingZeros().toPlainString()).append("%");
        Auditoria.registrar(Auditoria.CONFIGURACION, Auditoria.HOTEL, 1L, detalle.toString());
        return c;
    }

    /**
     * Consulta en internet cuántos córdobas vale hoy un dólar.
     * No guarda nada: la pantalla muestra el valor para que el administrador lo confirme.
     */
    public BigDecimal consultarTipoCambioEnLinea() {
        try {
            HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(URL_TIPO_CAMBIO))
                    .timeout(Duration.ofSeconds(8)).header("Accept", "application/json").GET().build();
            HttpResponse<String> r = cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                throw new IllegalStateException("El servicio de tipo de cambio respondió con error " + r.statusCode());
            }
            JsonNode nio = new ObjectMapper().readTree(r.body()).path("rates").path("NIO");
            if (!nio.isNumber()) {
                throw new IllegalStateException("La respuesta no trae el tipo de cambio del córdoba");
            }
            return nio.decimalValue().setScale(4, RoundingMode.HALF_UP);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo consultar el tipo de cambio. Revise su conexión a internet.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la consulta del tipo de cambio", e);
        }
    }

    static void validar(Configuracion c) {
        if (c.getNombreHotel() == null || c.getNombreHotel().isBlank()) {
            throw new IllegalArgumentException("El nombre del hotel es obligatorio");
        }
        if (c.getTipoCambio() == null || c.getTipoCambio().compareTo(BigDecimal.ONE) < 0
                || c.getTipoCambio().compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException("El tipo de cambio debe ser un número mayor que 1 (ej. 36.62)");
        }
        for (BigDecimal p : new BigDecimal[]{c.getIva(), c.getImpuestoTurismo()}) {
            if (p == null || p.signum() < 0 || p.compareTo(new BigDecimal("50")) > 0) {
                throw new IllegalArgumentException("Los impuestos deben estar entre 0% y 50%");
            }
        }
        if (c.getCorreo() != null && !c.getCorreo().isBlank() && Validaciones.correo(c.getCorreo()) != null) {
            throw new IllegalArgumentException("El correo del hotel no es válido");
        }
        if (c.getHoraCheckIn() == null || c.getHoraCheckOut() == null) {
            throw new IllegalArgumentException("Indique las horas de check-in y check-out");
        }
    }
}
