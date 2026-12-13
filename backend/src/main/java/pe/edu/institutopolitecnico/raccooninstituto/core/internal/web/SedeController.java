package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import java.net.URI;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.SedeResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.SedeService;

@RestController
@RequestMapping("/api/v1/core/sedes")
public class SedeController {
    private final SedeService servicio;
    public SedeController(SedeService servicio) { this.servicio = servicio; }

    public record EstadoSede(@NotNull Boolean activo) { }

    @GetMapping
    public ResponseEntity<List<SedeResponse>> listar(@AuthenticationPrincipal OidcUser usuario) {
        return ok(servicio.listar(usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SedeResponse> consultar(@PathVariable("id") long id,
            @AuthenticationPrincipal OidcUser usuario) {
        return ok(servicio.consultar(id, usuario));
    }

    @PostMapping
    public ResponseEntity<SedeResponse> crear(@Valid @RequestBody DatosSede datos,
            @AuthenticationPrincipal OidcUser usuario) {
        var sede = servicio.crear(datos, usuario);
        return ResponseEntity.created(URI.create("/api/v1/core/sedes/" + sede.idSede()))
                .cacheControl(CacheControl.noStore()).body(sede);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SedeResponse> actualizar(@PathVariable("id") long id,
            @Valid @RequestBody DatosSede datos, @AuthenticationPrincipal OidcUser usuario) {
        return ok(servicio.actualizar(id, datos, usuario));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<SedeResponse> estado(@PathVariable("id") long id,
            @Valid @RequestBody EstadoSede estado, @AuthenticationPrincipal OidcUser usuario) {
        return ok(servicio.cambiarEstado(id, estado.activo(), usuario));
    }

    @PutMapping("/{id}/principal")
    public ResponseEntity<SedeResponse> principal(@PathVariable("id") long id,
            @AuthenticationPrincipal OidcUser usuario) {
        return ok(servicio.designarPrincipal(id, usuario));
    }

    private static <T> ResponseEntity<T> ok(T dato) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dato);
    }
}
