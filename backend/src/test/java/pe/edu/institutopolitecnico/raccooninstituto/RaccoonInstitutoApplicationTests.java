
package pe.edu.institutopolitecnico.raccooninstituto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.test.context.bean.override.mockito.MockitoBean;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.repository.InstalacionRepository;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.InstalacionService;

import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.AutorizacionService;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.InstitucionService;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.AparienciaService;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.RecursoVisualService;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.RegionalizacionService;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration",

        "spring.flyway.enabled=false",

        "spring.security.oauth2.client.registration.keycloak.client-secret=solo-pruebas"
})
class RaccoonInstitutoApplicationTests {

    @MockitoBean
    private InstalacionRepository repository;

    @Autowired
    private InstalacionService service;

    @Test
    void contextLoads() {
    }

    @Test
    void instalacionPendiente() {

        when(repository.obtenerEstado())
                .thenReturn("PENDIENTE");

        var resultado = service.obtenerEstado();

        assertEquals("PENDIENTE", resultado.estado());

        assertFalse(
                resultado.configuracionInstitucionalCompleta());
    }

    @Test
    void instalacionConfigurada() {

        when(repository.obtenerEstado())
                .thenReturn("CONFIGURADA");

        var resultado = service.obtenerEstado();

        assertEquals("CONFIGURADA", resultado.estado());

        assertTrue(
                resultado.configuracionInstitucionalCompleta());
    }

    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @MockitoBean
    private AutorizacionService autorizacionService;

    @MockitoBean
    private InstitucionService institucionService;

    @MockitoBean
    private AparienciaService aparienciaService;

    @MockitoBean
    private RecursoVisualService recursoVisualService;

    @MockitoBean
    private RegionalizacionService regionalizacionService;

    @MockitoBean
    private pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.SedeService sedeService;

    @MockitoBean
    private pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.LocalService localService;

    @MockitoBean
    private pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.TipoAmbienteService tipoAmbienteService;

    @MockitoBean
    private pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.EdificioService edificioService;

    @MockitoBean
    private pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.NivelService nivelService;

    @MockitoBean
    private pe.edu.institutopolitecnico.raccooninstituto.core.internal.service.AmbienteService ambienteService;

}
