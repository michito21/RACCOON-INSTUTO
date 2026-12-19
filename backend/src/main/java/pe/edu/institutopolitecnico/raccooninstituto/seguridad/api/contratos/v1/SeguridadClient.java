package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange(url = "/internal/api/v1/seguridad", accept = "application/json", contentType = "application/json")
public interface SeguridadClient {

    @PostExchange("/autorizaciones/evaluar")
    EvaluarAutorizacionResponse evaluar(@RequestBody EvaluarAutorizacionRequest solicitud);
}
