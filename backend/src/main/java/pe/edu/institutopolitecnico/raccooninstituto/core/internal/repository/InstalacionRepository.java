
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class InstalacionRepository {

    private final JdbcClient jdbcClient;

    public InstalacionRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public String obtenerEstado() {

        return jdbcClient.sql("""
                SELECT estado
                FROM core.tb_instalacion
                WHERE id = 1
                """)
                .query(String.class)
                .single();
    }
}
