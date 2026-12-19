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
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.NivelResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.NivelService;

@RestController
@RequestMapping("/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles")
public class NivelController {
    private final NivelService servicio;
    public NivelController(NivelService servicio) { this.servicio = servicio; }
    public record Datos(@NotBlank @Size(max = 255) String nombre, @Size(max = 500) String descripcion, @NotNull Integer orden) { }
    public record Estado(@NotNull Boolean activo) { }

    @GetMapping
    public ResponseEntity<List<NivelResponse>> listar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.listar(sede, local, edificio, usuario)); }
    @GetMapping("/{id}")
    public ResponseEntity<NivelResponse> consultar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.consultar(sede, local, edificio, id, usuario)); }
    @PostMapping
    public ResponseEntity<NivelResponse> crear(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @Valid @RequestBody Datos datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        var creado = servicio.crear(sede, local, edificio, datos.nombre(), datos.descripcion(), datos.orden(), usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede + "/locales/" + local + "/edificios/" + edificio + "/niveles/" + creado.idNivel()))
                .cacheControl(CacheControl.noStore()).body(creado);
    }
    @PutMapping("/{id}")
    public ResponseEntity<NivelResponse> actualizar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("id") long id,
            @Valid @RequestBody Datos datos, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizar(sede, local, edificio, id, datos.nombre(), datos.descripcion(), datos.orden(), usuario));
    }
    @PutMapping("/{id}/estado")
    public ResponseEntity<NivelResponse> estado(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("id") long id,
            @Valid @RequestBody Estado estado, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstado(sede, local, edificio, id, estado.activo(), usuario));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("edificio") long edificio, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(sede, local, edificio, id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
