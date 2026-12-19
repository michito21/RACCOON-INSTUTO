package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import java.net.URI;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.bind.annotation.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.AmbienteResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.AmbienteService;

@RestController
@RequestMapping("/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes")
public class AmbienteController {
    private final AmbienteService servicio;
    public AmbienteController(AmbienteService servicio) { this.servicio = servicio; }
    public record Datos(@NotNull @Positive Long idTipoAmbiente, @NotBlank @Size(max = 255) String nombre,
            @Size(max = 500) String descripcion, @Positive Integer aforoMaximo,
            @PositiveOrZero Integer capacidadAcademica) { }
    public record Estado(@NotBlank String estado) { }
    @GetMapping
    public ResponseEntity<List<AmbienteResponse>> listar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("nivel") long nivel,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.listar(sede, local, edificio, nivel, usuario));
    }
    @GetMapping("/{id}")
    public ResponseEntity<AmbienteResponse> consultar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("nivel") long nivel, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.consultar(sede, local, edificio, nivel, id, usuario));
    }
    @PostMapping
    public ResponseEntity<AmbienteResponse> crear(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("nivel") long nivel,
            @Valid @RequestBody Datos d, @IdentidadActual IdentidadAutenticada usuario) {
        var a = servicio.crear(sede, local, edificio, nivel, d.idTipoAmbiente(), d.nombre(), d.descripcion(), d.aforoMaximo(), d.capacidadAcademica(), usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede + "/locales/" + local + "/edificios/" + edificio + "/niveles/" + nivel + "/ambientes/" + a.idAmbiente()))
                .cacheControl(CacheControl.noStore()).body(a);
    }
    @PutMapping("/{id}")
    public ResponseEntity<AmbienteResponse> actualizar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("nivel") long nivel, @PathVariable("id") long id,
            @Valid @RequestBody Datos d, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizar(sede, local, edificio, nivel, id, d.idTipoAmbiente(), d.nombre(), d.descripcion(), d.aforoMaximo(), d.capacidadAcademica(), usuario));
    }
    @PutMapping("/{id}/estado")
    public ResponseEntity<AmbienteResponse> estado(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("nivel") long nivel, @PathVariable("id") long id,
            @Valid @RequestBody Estado e, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstado(sede, local, edificio, nivel, id, e.estado(), usuario));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("nivel") long nivel, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(sede, local, edificio, nivel, id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
