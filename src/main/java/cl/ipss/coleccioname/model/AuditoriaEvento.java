package cl.ipss.coleccioname.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de bitacora para rastrear en tiempo real cada operacion relevante sobre albumes y laminas.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "auditoria_eventos",
        indexes = {
                @Index(name = "idx_auditoria_fecha_hora", columnList = "fecha_hora"),
                @Index(name = "idx_auditoria_album", columnList = "album_id"),
                @Index(name = "idx_auditoria_entidad_accion", columnList = "entidad, accion")
        }
)
public class AuditoriaEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "accion", nullable = false, length = 30)
    private AccionAuditoria accion;

    @Column(name = "entidad", nullable = false, length = 50)
    private String entidad;

    @Column(name = "entidad_id")
    private Long entidadId;

    @Column(name = "album_id")
    private Long albumId;

    @Column(name = "usuario_responsable", nullable = false, length = 80)
    private String usuarioResponsable;

    @Column(name = "origen", nullable = false, length = 20)
    private String origen;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "detalle_anterior", columnDefinition = "TEXT")
    private String detalleAnterior;

    @Column(name = "detalle_nuevo", columnDefinition = "TEXT")
    private String detalleNuevo;
}
