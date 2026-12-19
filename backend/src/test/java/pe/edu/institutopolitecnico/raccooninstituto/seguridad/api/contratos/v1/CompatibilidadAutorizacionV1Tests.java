package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.http.HttpMethod.POST;

class CompatibilidadAutorizacionV1Tests {
    private EvaluarAutorizacionResponse evaluar(String json) {
        var builder = RestClient.builder().baseUrl("https://seguridad.example.test");
        var server = MockRestServiceServer.bindTo(builder).build();
        var cliente = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build().createClient(SeguridadClient.class);
        server.expect(requestTo("https://seguridad.example.test/internal/api/v1/seguridad/autorizaciones/evaluar"))
                .andExpect(method(POST))
                .andExpect(jsonPath("$.permiso").value("CORE.LEER"))
                .andExpect(jsonPath("$.tipoRecurso").value("INSTITUCION"))
                .andExpect(jsonPath("$.recursoId").value("1"))
                .andExpect(jsonPath("$.sedeId").value(2))
                .andExpect(jsonPath("$.localId").value(3))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
        try {
            return cliente.evaluar(new EvaluarAutorizacionRequest("CORE.LEER", "INSTITUCION", "1", 2L, 3L));
        } finally {
            server.verify();
        }
    }

    @Test void autorizado() {
        assertEquals(EvaluarAutorizacionResponse.autorizado(1), evaluar("""
                {"permitido":true,"usuarioId":1,"codigo":"AUTORIZADO"}
                """));
    }
    @Test void denegado() {
        assertEquals(EvaluarAutorizacionResponse.denegado(), evaluar("""
                {"permitido":false,"usuarioId":null,"codigo":"ACCESO_DENEGADO"}
                """));
    }
    @Test void ordenDistinto() {
        assertEquals(EvaluarAutorizacionResponse.autorizado(1), evaluar("""
                {"codigo":"AUTORIZADO","usuarioId":1,"permitido":true}
                """));
    }
    @Test void campoAdicional() {
        assertEquals(EvaluarAutorizacionResponse.autorizado(1), evaluar("""
                {"permitido":true,"usuarioId":1,"codigo":"AUTORIZADO","detalle":"nuevo"}
                """));
    }
    @Test void sinUsuario() {
        assertThrows(RestClientException.class, () -> evaluar("""
                {"permitido":true,"codigo":"AUTORIZADO"}
                """));
    }
    @Test void sinCodigo() {
        assertThrows(RestClientException.class, () -> evaluar("""
                {"permitido":true,"usuarioId":1}
                """));
    }
    @Test void contradictorio() {
        assertThrows(RestClientException.class, () -> evaluar("""
                {"permitido":false,"usuarioId":1,"codigo":"AUTORIZADO"}
                """));
    }
    @Test void sinDecisionNoAutoriza() {
        assertThrows(RestClientException.class, () -> evaluar("""
                {"usuarioId":1,"codigo":"AUTORIZADO"}
                """));
    }
}
