package ni.edu.uam.rinkong.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Un registro de la bitácora de auditoría: quién hizo qué, sobre qué y cuándo.
 */
@Entity
@Table(name = "bitacora", schema = "hotel")
public class Bitacora {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bitacora")
    private Long idBitacora;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "usuario", nullable = false, length = 30)
    private String usuario;

    @Column(name = "accion", nullable = false, length = 40)
    private String accion;

    @Column(name = "entidad", nullable = false, length = 30)
    private String entidad;

    @Column(name = "id_entidad")
    private Long idEntidad;

    @Column(name = "detalle", length = 500)
    private String detalle;

    public Bitacora() {
    }

    public Bitacora(String usuario, String accion, String entidad, Long idEntidad, String detalle) {
        this.fecha = LocalDateTime.now();
        this.usuario = usuario;
        this.accion = accion;
        this.entidad = entidad;
        this.idEntidad = idEntidad;
        this.detalle = detalle;
    }

    public Long getIdBitacora() {
        return idBitacora;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getAccion() {
        return accion;
    }

    public String getEntidad() {
        return entidad;
    }

    public Long getIdEntidad() {
        return idEntidad;
    }

    public String getDetalle() {
        return detalle;
    }
}
