package cl.ipss.coleccioname.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad que representa un album de coleccion de laminas.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "albumes",
        uniqueConstraints = @UniqueConstraint(name = "uk_album_nombre", columnNames = "nombre")
)
public class Album extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "editorial", length = 80)
    private String editorial;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Column(name = "fecha_lanzamiento", nullable = false)
    private LocalDate fechaLanzamiento;

    @Column(name = "tipo_laminas", nullable = false, length = 100)
    private String tipoLaminas;

    @Version
    @Column(name = "version")
    private Long version;

    @OneToMany(mappedBy = "album", fetch = FetchType.LAZY)
    private List<Lamina> laminas = new ArrayList<>();
}
