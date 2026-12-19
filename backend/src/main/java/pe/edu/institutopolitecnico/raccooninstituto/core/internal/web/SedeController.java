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
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.SedeResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.SedeService;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.UbigeoPeru;

@RestController
@RequestMapping("/api/v1/core/sedes")
public class SedeController {
    private final SedeService servicio;
    public SedeController(SedeService servicio) { this.servicio = servicio; }

    public record EstadoSede(@NotNull Boolean activo) { }

    @GetMapping
    public ResponseEntity<List<SedeResponse>> listar(@IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.listar(usuario));
    }

    @GetMapping("/ubigeo")
    public ResponseEntity<List<UbigeoPeru.Opcion>> ubigeos(
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.ubigeos(usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SedeResponse> consultar(@PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.consultar(id, usuario));
    }

    @PostMapping
    public ResponseEntity<SedeResponse> crear(@Valid @RequestBody DatosSede datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        var sede = servicio.crear(datos, usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede.idSede()))
                .cacheControl(CacheControl.noStore()).body(sede);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SedeResponse> actualizar(@PathVariable("id") long id,
            @Valid @RequestBody DatosSede datos, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.actualizar(id, datos, usuario));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<SedeResponse> estado(@PathVariable("id") long id,
            @Valid @RequestBody EstadoSede estado, @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.cambiarEstado(id, estado.activo(), usuario));
    }

    @PutMapping("/{id}/principal")
    public ResponseEntity<SedeResponse> principal(@PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ok(servicio.designarPrincipal(id, usuario));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id,
            @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(id, usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
