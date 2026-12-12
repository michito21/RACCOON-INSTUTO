
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import org.springframework.stereotype.Service;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.repository.InstalacionRepository;

@Service
public class InstalacionService {

    private final InstalacionRepository repository;

    public InstalacionService(
            InstalacionRepository repository) {

        this.repository = repository;
    }

    public EstadoInstalacion obtenerEstado() {

        String estado = repository.obtenerEstado();

        return new EstadoInstalacion(
                estado,
                "CONFIGURADA".equals(estado));
    }

    public record EstadoInstalacion(
            String estado,
            boolean configuracionInstitucionalCompleta) {
    }
}
