
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.InstalacionService;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.InstalacionService.EstadoInstalacion;

@RestController
@RequestMapping("/api/v1/core/instalacion")
public class InstalacionController {

    private final InstalacionService service;

    public InstalacionController(
            InstalacionService service) {

        this.service = service;
    }

    @GetMapping("/estado")
    public ResponseEntity<EstadoInstalacion> obtenerEstado() {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.obtenerEstado());
    }
}
