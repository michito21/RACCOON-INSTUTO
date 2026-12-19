
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosInstitucion;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.InstitucionService;

@RestController
@RequestMapping("/api/v1/core/institucion")
public class InstitucionController {

    private final InstitucionService institucionService;

    public InstitucionController(
            InstitucionService institucionService) {
        this.institucionService = institucionService;
    }

    // ==================================================
    // CONSULTAR DATOS INSTITUCIONALES
    // ==================================================

    @GetMapping
    public ResponseEntity<DatosInstitucion> consultar(
            @IdentidadActual IdentidadAutenticada usuario) {

        var datos = institucionService.consultar(usuario);

        if (datos.isEmpty()) {

            return ResponseEntity.noContent()
                    .cacheControl(CacheControl.noStore())
                    .build();
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(datos.get());
    }

    // ==================================================
    // REGISTRAR O ACTUALIZAR INSTITUCION
    // ==================================================

    @PutMapping
    public ResponseEntity<DatosInstitucion> guardar(
            @Valid @RequestBody DatosInstitucion datos,
            @IdentidadActual IdentidadAutenticada usuario) {

        var resultado = institucionService.guardar(
                datos,
                usuario);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resultado);
    }
}
