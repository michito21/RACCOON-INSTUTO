package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.web;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.IdentidadAccesoResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.IdentidadAccesoService;

@RestController
@RequestMapping("/api/v1/seguridad/identidad-acceso")
public class IdentidadAccesoController {
    private final IdentidadAccesoService service;

    public IdentidadAccesoController(IdentidadAccesoService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<IdentidadAccesoResponse> consultar() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
    }
}
