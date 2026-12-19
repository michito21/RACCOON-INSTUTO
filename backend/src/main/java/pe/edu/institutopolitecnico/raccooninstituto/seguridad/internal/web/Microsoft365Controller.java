package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web.IdentidadActual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365Response;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365RotacionRequest;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365ConfiguracionInicialRequest;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.Microsoft365Service;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.Microsoft365DiagnosticoService;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365DiagnosticoResponse;

@RestController
@RequestMapping("/api/v1/seguridad/microsoft365")
public class Microsoft365Controller {
    private static final Logger LOG = LoggerFactory.getLogger(Microsoft365Controller.class);
    private final Microsoft365Service service;
    private final AutorizacionInstitucional autorizacion;
    private final Microsoft365DiagnosticoService diagnostico;

    public Microsoft365Controller(Microsoft365Service service, AutorizacionInstitucional autorizacion,
            Microsoft365DiagnosticoService diagnostico) {
        this.service = service;
        this.autorizacion = autorizacion;
        this.diagnostico = diagnostico;
    }

    @GetMapping("/diagnostico")
    public ResponseEntity<Microsoft365DiagnosticoResponse> diagnosticar() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(diagnostico.ejecutar());
    }

    @GetMapping
    public ResponseEntity<Microsoft365Response> consultar() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
    }

    @PostMapping(path = "/configuracion-inicial", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> configurarInicial(@IdentidadActual IdentidadAutenticada usuario,
            @RequestBody Microsoft365ConfiguracionInicialRequest request) {
        Long actor = autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN));
        LOG.info("Configuracion inicial Microsoft 365 solicitada por administrador id={}", actor);
        try {
            service.configurarInicial(request);
        } catch (ResponseStatusException ex) {
            LOG.warn("Configuracion inicial Microsoft 365 no confirmada; administrador id={}, estado={}",
                    actor, ex.getStatusCode().value());
            throw ex;
        }
        LOG.info("Creacion Microsoft 365 confirmada por Keycloak; administrador id={}", actor);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).build();
    }

    @PutMapping(path = "/secreto", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> rotarSecreto(@IdentidadActual IdentidadAutenticada usuario,
            @RequestBody Microsoft365RotacionRequest request) {
        Long actor = autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN));
        LOG.info("Rotacion de secreto Microsoft 365 solicitada por administrador id={}", actor);
        try {
            service.rotarSecreto(request);
        } catch (ResponseStatusException ex) {
            LOG.warn("Rotacion de secreto Microsoft 365 no confirmada; administrador id={}, estado={}",
                    actor, ex.getStatusCode().value());
            throw ex;
        }
        LOG.info("Rotacion de secreto Microsoft 365 confirmada por Keycloak; administrador id={}", actor);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
