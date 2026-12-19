package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import java.net.URI;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.bind.annotation.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosLocal;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.LocalResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.LocalService;

@RestController
@RequestMapping("/api/v1/core/sedes/{sede}/locales")
public class LocalController {
    private final LocalService servicio;
    public LocalController(LocalService servicio) { this.servicio = servicio; }
    public record EstadoLocal(@NotNull Boolean activo) { }

    @GetMapping
    public ResponseEntity<List<LocalResponse>> listar(@PathVariable("sede") long sede,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.listar(sede, usuario)); }

    @GetMapping("/{id}")
    public ResponseEntity<LocalResponse> consultar(@PathVariable("sede") long sede, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) { return ok(servicio.consultar(sede, id, usuario)); }

    @PostMapping
    public ResponseEntity<LocalResponse> crear(@PathVariable("sede") long sede, @Valid @RequestBody DatosLocal datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        var local = servicio.crear(sede, datos, usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede + "/locales/" + local.idLocal()))
                .cacheControl(CacheControl.noStore()).body(local);
    }

    @PutMapping("/{id}")
    public ResponseEntity<LocalResponse> actualizar(@PathVariable("sede") long sede, @PathVariable("id") long id,
            @Valid @RequestBody DatosLocal datos, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizar(sede, id, datos, usuario));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<LocalResponse> estado(@PathVariable("sede") long sede, @PathVariable("id") long id,
            @Valid @RequestBody EstadoLocal estado, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstado(sede, id, estado.activo(), usuario));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("sede") long sede, @PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(sede, id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
