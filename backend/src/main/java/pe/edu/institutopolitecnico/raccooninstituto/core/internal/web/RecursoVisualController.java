package pe.edu.institutopolitecnico.raccooninstituto.core.internal.web;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.RecursoVisualMetadata;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.TipoRecursoVisual;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.RecursoVisualService;

@RestController
@RequestMapping("/api/v1/core/apariencia/recursos")
public class RecursoVisualController {
    private final RecursoVisualService servicio;

    public RecursoVisualController(RecursoVisualService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public ResponseEntity<List<RecursoVisualMetadata>> listar(@IdentidadActual IdentidadAutenticada usuario) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(servicio.listar(usuario));
    }

    @GetMapping("/{tipo}")
    public ResponseEntity<byte[]> consultar(@PathVariable("tipo") String tipo,
                                            @IdentidadActual IdentidadAutenticada usuario) {
        var recurso = servicio.consultar(tipo(tipo), usuario);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(recurso.tipoMime()))
                .contentLength(recurso.contenido().length).body(recurso.contenido());
    }

    @PutMapping(value = "/{tipo}", consumes = {MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_JPEG_VALUE})
    public ResponseEntity<RecursoVisualMetadata> guardar(@PathVariable("tipo") String tipo,
            HttpServletRequest request, @IdentidadActual IdentidadAutenticada usuario) throws IOException {
        var recurso = tipo(tipo);
        if (request.getContentLengthLong() > recurso.maxBytes()) {
            throw new ResponseStatusException(HttpStatus.valueOf(413), "Archivo demasiado grande");
        }
        // Tambien limita peticiones sin Content-Length (transferencia por bloques).
        byte[] contenido = request.getInputStream().readNBytes(recurso.maxBytes() + 1);
        if (contenido.length > recurso.maxBytes()) {
            throw new ResponseStatusException(HttpStatus.valueOf(413), "Archivo demasiado grande");
        }
        MediaType media = MediaType.parseMediaType(request.getContentType());
        String mime = media.getType() + "/" + media.getSubtype();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(servicio.guardar(recurso, mime, contenido, usuario));
    }

    @DeleteMapping("/{tipo}")
    public ResponseEntity<Void> eliminar(@PathVariable("tipo") String tipo,
                                          @IdentidadActual IdentidadAutenticada usuario) {
        servicio.eliminar(tipo(tipo), usuario);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static TipoRecursoVisual tipo(String tipo) {
        try {
            return TipoRecursoVisual.valueOf(tipo);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de recurso no valido");
        }
    }
}
