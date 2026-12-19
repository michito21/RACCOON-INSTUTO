package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosApariencia;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.AparienciaService;

@RestController
@RequestMapping("/api/v1/core/apariencia")
public class AparienciaController {
    private final AparienciaService aparienciaService;

    public AparienciaController(AparienciaService aparienciaService) {
        this.aparienciaService = aparienciaService;
    }

    @GetMapping
    public ResponseEntity<DatosApariencia> consultar(@IdentidadActual IdentidadAutenticada usuario) {
        return respuesta(aparienciaService.consultar(usuario));
    }

    @PutMapping
    public ResponseEntity<DatosApariencia> guardar(
            @Valid @RequestBody DatosApariencia datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        return respuesta(aparienciaService.guardar(datos, usuario));
    }

    @DeleteMapping
    public ResponseEntity<DatosApariencia> restaurar(@IdentidadActual IdentidadAutenticada usuario) {
        return respuesta(aparienciaService.restaurar(usuario));
    }

    private ResponseEntity<DatosApariencia> respuesta(DatosApariencia datos) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(datos);
    }
}
