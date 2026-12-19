package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.http.HttpMethod.POST;
import static org.hamcrest.Matchers.containsString;

class SeguridadClientTests {
    @Test void contratoHttp() {
        var builder = RestClient.builder().baseUrl("https://seguridad.example.test");
        var server = MockRestServiceServer.bindTo(builder).build();
        var cliente = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build().createClient(SeguridadClient.class);
        server.expect(requestTo("https://seguridad.example.test/internal/api/v1/seguridad/autorizaciones/evaluar"))
                .andExpect(method(POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(containsString("CORE.INSTITUCION.ACTUALIZAR")))
                .andRespond(withSuccess("""
                        {"permitido":true,"usuarioId":1,"codigo":"AUTORIZADO"}
                        """, MediaType.APPLICATION_JSON));
        assertEquals(EvaluarAutorizacionResponse.autorizado(1L), cliente.evaluar(
                new EvaluarAutorizacionRequest("CORE.INSTITUCION.ACTUALIZAR", "INSTITUCION", "1", null, null)));
        server.verify();
    }
}
