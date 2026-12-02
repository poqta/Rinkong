package ni.edu.uam.rinkong.servicioweb;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

/**
 * SERVICIO WEB: consume la API REST que Supabase genera para la tabla "ofertas".
 *
 *  - GET  /rest/v1/ofertas   -> listar / buscar ofertas   (respuesta en JSON)
 *  - POST /rest/v1/ofertas   -> crear una oferta           (se envía JSON)
 *
 * Usa HttpClient (java.net.http) para las peticiones HTTP y Jackson para el JSON.
 * Cada petición lleva la clave pública (anon) en los encabezados "apikey" y "Authorization".
 */
public class OfertaService {

    private static final String RECURSO = "/rest/v1/ofertas";
    private static final String CAMPOS =
            "id,habitacion_numero,titulo,descuento,vigente_desde,vigente_hasta,activa,creada_en";

    private final String url;
    private final String anonKey;

    // Cliente HTTP que se utiliza para comunicarse con Supabase
    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    // Permite convertir objetos Java a JSON y leer respuestas JSON
    private final ObjectMapper json = new ObjectMapper();

    // Carga la configuración de Supabase desde el archivo de propiedades
    public OfertaService() {
        Properties config = new Properties();
        try (InputStream entrada = OfertaService.class.getResourceAsStream("/supabase.properties")) {
            if (entrada == null) {
                throw new IllegalStateException("Falta el archivo supabase.properties. "
                        + "Copie src/main/resources/supabase.properties.example como supabase.properties "
                        + "y ponga la URL y la clave anon de su proyecto de Supabase.");
            }
            config.load(entrada);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer supabase.properties", e);
        }
        this.url = config.getProperty("supabase.url", "").trim();
        this.anonKey = config.getProperty("supabase.anonKey", "").trim();
        if (url.isEmpty() || anonKey.isEmpty()
                || url.contains("TU-PROYECTO") || anonKey.contains("PEGAR_AQUI")) {
            throw new IllegalStateException("Configure supabase.properties con la URL y la clave anon "
                    + "de su proyecto de Supabase (vea supabase.properties.example).");
        }
    }

    // ================================================================ GET

    /** Todas las ofertas activas, de la más reciente a la más antigua. */
    public List<Oferta> listar() {
        String consulta = "?select=" + CAMPOS + "&activa=eq.true&order=creada_en.desc";
        return leerOfertas(get(consulta));
    }

    /**
     * Ofertas que cumplen los filtros elegidos por el usuario. El filtrado lo hace
     * Supabase (PostgREST) en el servidor: solo viajan por la red las filas necesarias.
     *
     * Ejemplo de la consulta generada:
     *   ?select=...&habitacion_numero=eq.201&descuento=gte.15
     *   &vigente_hasta=gte.2026-12-01&vigente_desde=lte.2026-12-31&order=creada_en.desc
     */
    public List<Oferta> listar(FiltroOfertas filtro) {
        if (filtro == null) {
            return listar();
        }
        filtro.validar();
        return leerOfertas(get(filtro.consulta(CAMPOS)));
    }

    /**
     * Busca la oferta con mayor descuento para una habitación que esté vigente en algún día
     * de la estadía [entrada, salida). Si no hay, devuelve Optional.empty().
     */
    public Optional<Oferta> buscarMejorOferta(String habitacionNumero, LocalDate entrada, LocalDate salida) {
        if (habitacionNumero == null || entrada == null || salida == null || !salida.isAfter(entrada)) {
            return Optional.empty();
        }

        // Construye la consulta con la habitación, las fechas y el mayor descuento
        String consulta = "?select=" + CAMPOS
                + "&habitacion_numero=eq." + codificar(habitacionNumero)
                + "&activa=eq.true"
                + "&vigente_desde=lt." + salida          // empieza antes de que se vaya
                + "&vigente_hasta=gte." + entrada        // termina después de que llega
                + "&order=descuento.desc"
                + "&limit=1";
        return leerOfertas(get(consulta)).stream().findFirst();
    }

    // ================================================================ POST

    /** Envía una oferta nueva a Supabase y devuelve la oferta creada (con su id). */
    public Oferta crear(Oferta oferta) {
        validar(oferta);

        // Construye el JSON con los datos de la oferta
        ObjectNode cuerpo = json.createObjectNode();
        cuerpo.put("habitacion_numero", oferta.habitacionNumero());
        cuerpo.put("titulo", oferta.titulo().strip());
        cuerpo.put("descuento", oferta.descuento());
        cuerpo.put("vigente_desde", oferta.vigenteDesde().toString());
        cuerpo.put("vigente_hasta", oferta.vigenteHasta().toString());

        // Prepara la petición POST para enviar la oferta a Supabase
        HttpRequest peticion = base(URI.create(url + RECURSO + "?select=" + CAMPOS))
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")   // que Supabase devuelva la fila creada
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo.toString(), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> respuesta = enviar(peticion);

        // Verifica que Supabase responda con el código 201 (creado)
        if (respuesta.statusCode() != 201) {
            throw new IllegalStateException("Supabase no guardó la oferta (error "
                    + respuesta.statusCode() + "): " + mensajeDeError(respuesta.body()));
        }
        List<Oferta> creadas = leerOfertas(respuesta.body());
        return creadas.isEmpty() ? oferta : creadas.get(0);
    }

    // ================================================================ PATCH

    /** Modifica una oferta existente (habitación, título, descuento y fechas). */
    public Oferta actualizar(Oferta oferta) {
        validar(oferta);
        if (oferta.id() == null) {
            throw new IllegalArgumentException("Seleccione la oferta que desea modificar");
        }
        ObjectNode cuerpo = json.createObjectNode();
        cuerpo.put("habitacion_numero", oferta.habitacionNumero());
        cuerpo.put("titulo", oferta.titulo().strip());
        cuerpo.put("descuento", oferta.descuento());
        cuerpo.put("vigente_desde", oferta.vigenteDesde().toString());
        cuerpo.put("vigente_hasta", oferta.vigenteHasta().toString());
        return patch(oferta.id(), cuerpo);
    }

    /** Activa o desactiva una oferta (las desactivadas no se aplican a la cuenta del huésped). */
    public Oferta cambiarActiva(Long id, boolean activa) {
        if (id == null) {
            throw new IllegalArgumentException("Seleccione una oferta");
        }
        ObjectNode cuerpo = json.createObjectNode();
        cuerpo.put("activa", activa);
        return patch(id, cuerpo);
    }

    // PATCH /rest/v1/ofertas?id=eq.X  -> Supabase devuelve la fila modificada
    private Oferta patch(Long id, ObjectNode cuerpo) {
        HttpRequest peticion = base(URI.create(url + RECURSO + "?id=eq." + id + "&select=" + CAMPOS))
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(cuerpo.toString(), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> respuesta = enviar(peticion);
        if (respuesta.statusCode() != 200) {
            throw new IllegalStateException("Supabase no modificó la oferta (error "
                    + respuesta.statusCode() + "): " + mensajeDeError(respuesta.body()));
        }
        List<Oferta> modificadas = leerOfertas(respuesta.body());
        if (modificadas.isEmpty()) {
            // Sin permiso de UPDATE (seguridad de la tabla) Supabase responde 200 pero no cambia nada
            throw new IllegalStateException("Supabase no permitió modificar la oferta. Ejecute en Supabase "
                    + "la versión actualizada de Supabase_ofertas.sql (agrega el permiso para actualizar).");
        }
        return modificadas.get(0);
    }

    // ================================================================ AUXILIARES

    // Valida los datos antes de enviar una oferta al servicio web
    private void validar(Oferta oferta) {
        if (oferta == null) {
            throw new IllegalArgumentException("La oferta no puede ser nula");
        }
        if (oferta.habitacionNumero() == null || oferta.habitacionNumero().isBlank()) {
            throw new IllegalArgumentException("Seleccione una habitación");
        }
        if (oferta.titulo() == null || oferta.titulo().strip().length() < 3) {
            throw new IllegalArgumentException("El título debe tener al menos 3 caracteres");
        }
        if (oferta.titulo().strip().length() > 100) {
            throw new IllegalArgumentException("El título debe tener como máximo 100 caracteres");
        }
        if (oferta.descuento() < 1 || oferta.descuento() > 90) {
            throw new IllegalArgumentException("El descuento debe estar entre 1% y 90%");
        }
        if (oferta.vigenteDesde() == null || oferta.vigenteHasta() == null) {
            throw new IllegalArgumentException("Seleccione las fechas de vigencia");
        }
        if (oferta.vigenteHasta().isBefore(oferta.vigenteDesde())) {
            throw new IllegalArgumentException("La fecha \"hasta\" no puede ser anterior a \"desde\"");
        }
    }

    // Realiza la petición GET y devuelve la respuesta JSON
    private String get(String consulta) {
        HttpRequest peticion = base(URI.create(url + RECURSO + consulta)).GET().build();
        HttpResponse<String> respuesta = enviar(peticion);
        if (respuesta.statusCode() != 200) {
            throw new IllegalStateException("El servicio de ofertas respondió con error "
                    + respuesta.statusCode() + ": " + mensajeDeError(respuesta.body()));
        }
        return respuesta.body();
    }

    // Configura los encabezados y el tiempo máximo de cada petición HTTP
    private HttpRequest.Builder base(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + anonKey)
                .header("Accept", "application/json");
    }

    // Envía la petición HTTP y maneja los errores de conexión
    private HttpResponse<String> enviar(HttpRequest peticion) {
        try {
            return cliente.send(peticion, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se pudo conectar con Supabase. Revise su conexión a internet.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la consulta a Supabase", e);
        }
    }

    /** Convierte el arreglo JSON de Supabase en una lista de Oferta. */
    private List<Oferta> leerOfertas(String cuerpoJson) {
        try {
            JsonNode arreglo = json.readTree(cuerpoJson);
            List<Oferta> ofertas = new ArrayList<>();
            for (JsonNode fila : arreglo) {
                ofertas.add(new Oferta(
                        fila.path("id").isMissingNode() || fila.path("id").isNull() ? null : fila.path("id").asLong(),
                        fila.path("habitacion_numero").asText(""),
                        fila.path("titulo").asText(""),
                        fila.path("descuento").asInt(0),
                        LocalDate.parse(fila.path("vigente_desde").asText()),
                        LocalDate.parse(fila.path("vigente_hasta").asText()),
                        fila.path("activa").asBoolean(true),
                        leerFechaHora(fila.path("creada_en"))));
            }
            return ofertas;
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("La respuesta de Supabase no tiene el formato esperado", e);
        }
    }

    // Supabase devuelve las fechas con zona horaria (UTC): se pasan a la hora local
    private static LocalDateTime leerFechaHora(JsonNode nodo) {
        if (nodo.isMissingNode() || nodo.isNull() || nodo.asText().isBlank()) {
            return null;
        }
        return OffsetDateTime.parse(nodo.asText())
                .atZoneSameInstant(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    /** Saca el texto "message" del JSON de error de Supabase, si existe. */
    private String mensajeDeError(String cuerpo) {
        try {
            JsonNode nodo = json.readTree(cuerpo);
            String mensaje = nodo.path("message").asText("");
            return mensaje.isEmpty() ? cuerpo : mensaje;
        } catch (IOException | RuntimeException e) {
            return cuerpo;
        }
    }

    // Codifica el número de habitación para incluirlo correctamente en la URL
    static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
