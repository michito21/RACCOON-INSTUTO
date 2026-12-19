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
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.AmbienteLocalResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.AmbienteService;

@RestController
@RequestMapping("/api/v1/core/sedes/{sede}/locales/{local}/ambientes")
public class AmbienteLocalController {
    private final AmbienteService servicio;
    public AmbienteLocalController(AmbienteService servicio) { this.servicio = servicio; }
    public record Datos(@NotNull @Positive Long idTipoAmbiente, @NotBlank @Size(max = 255) String nombre,
            @Size(max = 500) String descripcion, @Positive Integer aforoMaximo,
            @PositiveOrZero Integer capacidadAcademica, @Positive Long idNivel) { }
    public record Estado(@NotBlank String estado) { }
    @GetMapping
    public ResponseEntity<List<AmbienteLocalResponse>> listar(@PathVariable("sede") long sede, @PathVariable("local") long local,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.listarLocal(sede, local, usuario));
    }
    @GetMapping("/{id}")
    public ResponseEntity<AmbienteLocalResponse> consultar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.consultarLocal(sede, local, id, usuario));
    }
    @PostMapping
    public ResponseEntity<AmbienteLocalResponse> crear(@PathVariable("sede") long sede, @PathVariable("local") long local,
            @Valid @RequestBody Datos d, @IdentidadActual IdentidadAutenticada usuario) {
        var a = servicio.crearLocal(sede, local, d.idNivel(), d.idTipoAmbiente(), d.nombre(), d.descripcion(), d.aforoMaximo(), d.capacidadAcademica(), usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede + "/locales/" + local + "/ambientes/" + a.ambiente().idAmbiente()))
                .cacheControl(CacheControl.noStore()).body(a);
    }
    @PutMapping("/{id}")
    public ResponseEntity<AmbienteLocalResponse> actualizar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @Valid @RequestBody Datos d, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizarLocal(sede, local, id, d.idNivel(), d.idTipoAmbiente(), d.nombre(), d.descripcion(), d.aforoMaximo(), d.capacidadAcademica(), usuario));
    }
    @PutMapping("/{id}/estado")
    public ResponseEntity<AmbienteLocalResponse> estado(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @Valid @RequestBody Estado e, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstadoLocal(sede, local, id, e.estado(), usuario));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminarLocal(sede, local, id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
