package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosApariencia;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.AutorizacionService;

class AparienciaServiceTest {
    private final JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    private final AutorizacionService autorizacion = mock(AutorizacionService.class);
    private final IdentidadAutenticada usuario =
            new IdentidadAutenticada(
                    "https://identidad.example.test",
                    "administrador-prueba",
                    false,
                    java.util.Set.of("pwd", "otp"));
    private final AparienciaService servicio = new AparienciaService(jdbc, autorizacion);
    private final DatosApariencia fabrica = new DatosApariencia(
            "Instituto Politécnico", "RACCOON | Instituto", "#0080FF", "#53E0A9", "#FFFFFF");

    @BeforeEach
    void preparar() {
        when(autorizacion.obtenerAdministradorIdIdentidad(usuario)).thenReturn(Optional.of(1L));
    }

    @SuppressWarnings("unchecked")
    private void configurarConsulta(Optional<DatosApariencia> datos) {
        when(jdbc.sql(anyString()).query(org.mockito.ArgumentMatchers.<RowMapper<DatosApariencia>>any())
                .optional()).thenReturn(datos);
    }

    @Test
    void consultaPublicaSinConfiguracion() {
        configurarConsulta(Optional.empty());
        assertEquals(fabrica, servicio.consultarPublica());
        verifyNoInteractions(autorizacion);
    }

    @Test
    void consultaAdministrativaSinConfiguracion() {
        configurarConsulta(Optional.empty());
        assertEquals(fabrica, servicio.consultar(usuario));
        verify(autorizacion).obtenerAdministradorIdIdentidad(usuario);
    }

    @Test
    void conservaConfiguracionAntiguaPersonalizada() {
        var antigua = new DatosApariencia("RACCOON INSTITUTO", "RACCOON | Instituto",
                "#1D4ED8", "#06B6D4", "#0F172A");
        configurarConsulta(Optional.of(antigua));
        assertEquals(antigua, servicio.consultarPublica());
    }

    @Test
    void restaurarDevuelveValoresDeFabrica() {
        when(jdbc.sql(anyString()).query(Long.class).optional()).thenReturn(Optional.of(1L));
        assertEquals(fabrica, servicio.restaurar(usuario));
        verify(jdbc).sql(argThat(sql -> sql.contains("DELETE FROM core.tb_apariencia")));
    }

    @Test
    void rechazaOperacionesSinAutorizacion() {
        when(autorizacion.obtenerAdministradorIdIdentidad(usuario)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> servicio.consultar(usuario)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> servicio.guardar(fabrica, usuario)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> servicio.restaurar(usuario)).getStatusCode());
        verifyNoInteractions(jdbc);
    }
}
