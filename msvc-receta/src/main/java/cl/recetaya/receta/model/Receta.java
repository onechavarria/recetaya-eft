package cl.recetaya.receta.model;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "recetas")
public class Receta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull @Positive
    @Column(nullable = false)
    private Long medicoId;

    @NotBlank
    @Column(nullable = false)
    private String sucursal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReceta estado = EstadoReceta.PENDIENTE_RESERVA;

    // Los detalles pertenecen a la misma base de datos que la receta.
    @Valid @NotEmpty
    @OneToMany(mappedBy = "receta", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.EAGER)
    private List<@NotNull DetalleReceta> detalles = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMedicoId() { return medicoId; }
    public void setMedicoId(Long medicoId) { this.medicoId = medicoId; }
    public String getSucursal() { return sucursal; }
    public void setSucursal(String sucursal) { this.sucursal = sucursal; }
    public EstadoReceta getEstado() { return estado; }
    public void setEstado(EstadoReceta estado) { this.estado = estado; }
    public List<DetalleReceta> getDetalles() { return detalles; }

    public void setDetalles(List<DetalleReceta> nuevos) {
        detalles.clear();
        if (nuevos != null) {
            for (DetalleReceta detalle : nuevos) {
                if (detalle == null) throw new IllegalArgumentException("Detalle nulo");
                detalle.setId(null);
                detalle.setReceta(this);
                detalles.add(detalle);
            }
        }
    }
}
