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

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosRegionalizacion;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.CatalogosRegionales;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.RegionalizacionService;

@RestController
@RequestMapping("/api/v1/core/regionalizacion")
public class RegionalizacionController {
    private final RegionalizacionService servicio;

    public RegionalizacionController(RegionalizacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/catalogos")
    public ResponseEntity<CatalogosRegionales.Catalogos> catalogos(@IdentidadActual IdentidadAutenticada usuario) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(servicio.catalogos(usuario));
    }

    @GetMapping
    public ResponseEntity<DatosRegionalizacion> consultar(@IdentidadActual IdentidadAutenticada usuario) {
        var datos = servicio.consultar(usuario);
        if (datos.isEmpty()) return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(datos.get());
    }

    @PutMapping
    public ResponseEntity<DatosRegionalizacion> guardar(@Valid @RequestBody DatosRegionalizacion datos,
            @IdentidadActual IdentidadAutenticada usuario) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(servicio.guardar(datos, usuario));
    }
}
