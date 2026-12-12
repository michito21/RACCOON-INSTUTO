package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosApariencia;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.TipoRecursoVisual;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.AparienciaService;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.RecursoVisualService;

@RestController
@RequestMapping("/api/v1/publico/apariencia")
public class AparienciaPublicaController {
    private final AparienciaService apariencia;
    private final RecursoVisualService recursos;

    public AparienciaPublicaController(AparienciaService apariencia, RecursoVisualService recursos) {
        this.apariencia = apariencia;
        this.recursos = recursos;
    }

    // No se exponen identificadores de usuarios, auditoria, datos legales ni secretos.
    public record RecursoPublico(TipoRecursoVisual tipo, OffsetDateTime version) {}
    public record AparienciaPublica(DatosApariencia apariencia, List<RecursoPublico> recursos) {}

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AparienciaPublica> consultar() {
        var datos = apariencia.consultarPublica();
        var imagenes = recursos.listarPublicos().stream()
                .map(r -> new RecursoPublico(r.tipo(), r.fechaActualizacion()))
                .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new AparienciaPublica(datos, imagenes));
    }

    @GetMapping("/recursos/{tipo}")
    public ResponseEntity<byte[]> imagen(@PathVariable("tipo") String tipo) {
        TipoRecursoVisual tipoRecurso;
        try {
            tipoRecurso = TipoRecursoVisual.valueOf(tipo);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurso no disponible");
        }
        var recurso = recursos.consultarPublico(tipoRecurso);
        // Solo los formatos raster autorizados; no se sirve HTML ni SVG.
        if (!MediaType.IMAGE_PNG_VALUE.equals(recurso.tipoMime()) &&
                !MediaType.IMAGE_JPEG_VALUE.equals(recurso.tipoMime())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurso no disponible");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(recurso.tipoMime()))
                .contentLength(recurso.contenido().length)
                .body(recurso.contenido());
    }
}
