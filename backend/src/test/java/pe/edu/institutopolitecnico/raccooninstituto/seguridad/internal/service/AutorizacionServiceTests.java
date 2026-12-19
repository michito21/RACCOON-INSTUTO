package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AutorizacionServiceTests {
    private final JdbcClient jdbc = mock(JdbcClient.class);
    private final AutorizacionService service = new AutorizacionService(jdbc);

    private IdentidadAutenticada identidad(boolean externo, String... amr) {
        return new IdentidadAutenticada("https://identity.example.test", "test-user", externo, Set.of(amr));
    }

    private void denegar(IdentidadAutenticada identidad) {
        assertFalse(service.esAdministradorIdentidad(identidad));
        assertTrue(service.obtenerAdministradorIdIdentidad(identidad).isEmpty());
        verifyNoInteractions(jdbc);
    }

    @Test void identidadNula() { denegar(null); }
    @Test void identidadFederada() { denegar(identidad(true, "pwd", "otp")); }
    @Test void soloPassword() { denegar(identidad(false, "pwd")); }
    @Test void soloOtp() { denegar(identidad(false, "otp")); }
    @Test void sinMetodos() { denegar(identidad(false)); }
    @Test void mfaLocalValido() {
        assertTrue(service.tieneMfaLocalIdentidad(identidad(false, "pwd", "otp")));
        verifyNoInteractions(jdbc);
    }
    @Test void sinEmisor() { denegar(new IdentidadAutenticada(null, "test-user", false, Set.of("pwd", "otp"))); }
    @Test void sinSujeto() { denegar(new IdentidadAutenticada("https://identity.example.test", null, false, Set.of("pwd", "otp"))); }

    private void resultadoConsulta(Optional<Long> resultado) {
        var statement = mock(JdbcClient.StatementSpec.class);
        @SuppressWarnings("unchecked")
        JdbcClient.MappedQuerySpec<Long> query = mock(JdbcClient.MappedQuerySpec.class);
        when(jdbc.sql(anyString())).thenReturn(statement);
        when(statement.param("emisor", "https://identity.example.test")).thenReturn(statement);
        when(statement.param("sujeto", "test-user")).thenReturn(statement);
        when(statement.query(Long.class)).thenReturn(query);
        when(query.optional()).thenReturn(resultado);
        assertEquals(resultado, service.obtenerAdministradorIdIdentidad(identidad(false, "pwd", "otp")));
        verify(statement).param("emisor", "https://identity.example.test");
        verify(statement).param("sujeto", "test-user");
        verify(jdbc).sql(argThat(sql -> sql.contains("i.activo = TRUE") && sql.contains("u.activo = TRUE") && sql.contains("r.activo = TRUE") && sql.contains("ADMINISTRADOR_INSTITUCIONAL") && sql.contains(":emisor") && sql.contains(":sujeto")));
    }
    @Test void administradorValido() { resultadoConsulta(Optional.of(42L)); }
    @Test void sinAdministrador() { resultadoConsulta(Optional.empty()); }
}
