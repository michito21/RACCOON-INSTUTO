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
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.EdificioResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.EdificioService;

@RestController
@RequestMapping("/api/v1/core/sedes/{sede}/locales/{local}/edificios")
public class EdificioController {
    private final EdificioService servicio;
    public EdificioController(EdificioService servicio) { this.servicio = servicio; }
    public record Datos(@NotBlank @Size(max = 255) String nombre, @Size(max = 500) String descripcion) { }
    public record Estado(@NotNull Boolean activo) { }

    @GetMapping
    public ResponseEntity<List<EdificioResponse>> listar(@PathVariable("sede") long sede, @PathVariable("local") long local,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.listar(sede, local, usuario)); }
    @GetMapping("/{id}")
    public ResponseEntity<EdificioResponse> consultar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.consultar(sede, local, id, usuario)); }
    @PostMapping
    public ResponseEntity<EdificioResponse> crear(@PathVariable("sede") long sede, @PathVariable("local") long local, @Valid @RequestBody Datos datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        var creado = servicio.crear(sede, local, datos.nombre(), datos.descripcion(), usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede + "/locales/" + local + "/edificios/" + creado.idEdificio()))
                .cacheControl(CacheControl.noStore()).body(creado);
    }
    @PutMapping("/{id}")
    public ResponseEntity<EdificioResponse> actualizar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @Valid @RequestBody Datos datos, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizar(sede, local, id, datos.nombre(), datos.descripcion(), usuario));
    }
    @PutMapping("/{id}/estado")
    public ResponseEntity<EdificioResponse> estado(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @Valid @RequestBody Estado estado, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstado(sede, local, id, estado.activo(), usuario));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("sede") long sede, @PathVariable("local") long local, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(sede, local, id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
