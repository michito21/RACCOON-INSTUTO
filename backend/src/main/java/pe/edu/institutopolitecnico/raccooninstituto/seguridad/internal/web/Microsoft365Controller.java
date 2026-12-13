package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.web;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365Response;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.Microsoft365Service;

@RestController
@RequestMapping("/api/v1/seguridad/microsoft365")
public class Microsoft365Controller {
    private final Microsoft365Service service;

    public Microsoft365Controller(Microsoft365Service service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Microsoft365Response> consultar() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
    }
}
