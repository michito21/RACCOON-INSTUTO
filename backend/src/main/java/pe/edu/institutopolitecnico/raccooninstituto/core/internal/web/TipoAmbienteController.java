package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import java.net.URI;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.bind.annotation.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.TipoAmbienteResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.TipoAmbienteService;

@RestController
@RequestMapping("/api/v1/core/tipos-ambiente")
public class TipoAmbienteController {
    private final TipoAmbienteService servicio;
    public TipoAmbienteController(TipoAmbienteService servicio) { this.servicio = servicio; }

    public record CrearTipo(@NotBlank @Size(max = 10) String codigo,
            @NotBlank @Size(max = 150) String nombre, @Size(max = 500) String descripcion) { }
    public record EditarTipo(@NotBlank @Size(max = 150) String nombre,
            @Size(max = 500) String descripcion) { }
    public record EstadoTipo(@NotNull Boolean activo) { }

    @GetMapping
    public ResponseEntity<List<TipoAmbienteResponse>> listar(@IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.listar(usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TipoAmbienteResponse> consultar(@PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.consultar(id, usuario)); }

    @PostMapping
    public ResponseEntity<TipoAmbienteResponse> crear(@Valid @RequestBody CrearTipo datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        var tipo = servicio.crear(datos.codigo(), datos.nombre(), datos.descripcion(), usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/tipos-ambiente/" + tipo.idTipoAmbiente()))
                .cacheControl(CacheControl.noStore()).body(tipo);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TipoAmbienteResponse> actualizar(@PathVariable("id") long id,
            @Valid @RequestBody EditarTipo datos, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizar(id, datos.nombre(), datos.descripcion(), usuario));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<TipoAmbienteResponse> estado(@PathVariable("id") long id,
            @Valid @RequestBody EstadoTipo estado, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstado(id, estado.activo(), usuario));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id, @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
