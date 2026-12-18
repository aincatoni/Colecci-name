package cl.ipss.coleccioname.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Entidad que representa una lamina perteneciente a un {@link Album}.
 * <p>
 * El estado y la cantidad de repetidas se derivan de {@code cantidad} para evitar
 * inconsistencias entre columnas redundantes.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "laminas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_lamina_album_codigo",
                columnNames = {"album_id", "codigo"}
        ),
        indexes = {
                @Index(name = "idx_lamina_album_cantidad", columnList = "album_id, cantidad"),
                @Index(name = "idx_lamina_album_tipo", columnList = "album_id, tipo_lamina")
        }
)
public class Lamina extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "album_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lamina_album"))
    private Album album;

    @Column(name = "codigo", nullable = false, length = 30)
    private String codigo;

    @Column(name = "numero_orden")
    private Integer numeroOrden;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_lamina", nullable = false, length = 30)
    private TipoLamina tipoLamina;

    @Column(name = "seccion", length = 80)
    private String seccion;

    @Column(name = "fecha_lanzamiento")
    private LocalDate fechaLanzamiento;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad = 0;

    @Version
    @Column(name = "version")
    private Long version;

    /**
     * Calcula de forma deterministica el estado de la lamina a partir de {@code cantidad}.
     *
     * @return {@link EstadoLamina#FALTANTE} si es {@code <= 0}, {@link EstadoLamina#TENIDA} si es {@code 1},
     * o {@link EstadoLamina#REPETIDA} si es {@code >= 2}.
     */
    @Transient
    public EstadoLamina getEstado() {
        int actual = cantidad != null ? cantidad : 0;
        if (actual <= 0) {
            return EstadoLamina.FALTANTE;
        }
        if (actual == 1) {
            return EstadoLamina.TENIDA;
        }
        return EstadoLamina.REPETIDA;
    }

    /**
     * Calcula la cantidad de ejemplares repetidos disponibles para intercambio.
     *
     * @return {@code Math.max(0, cantidad - 1)}
     */
    @Transient
    public int getCantidadRepetidas() {
        int actual = cantidad != null ? cantidad : 0;
        return Math.max(0, actual - 1);
    }
}
