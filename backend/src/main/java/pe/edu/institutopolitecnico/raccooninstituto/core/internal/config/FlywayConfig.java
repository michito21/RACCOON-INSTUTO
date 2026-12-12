
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.config;

import java.sql.SQLException;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class FlywayConfig {

    @Bean
    FlywayMigrationStrategy raccoonMigrationStrategy() {

        return flyway -> {

            try (
                var connection = flyway.getConfiguration()
                        .getDataSource()
                        .getConnection();

                var statement = connection.prepareStatement(
                        "SELECT current_database()");

                var result = statement.executeQuery()
            ) {

                if (!result.next()
                        || !"raccoon_instituto_dev".equals(
                                result.getString(1))) {

                    throw new IllegalStateException(
                            "Migracion cancelada: base de datos incorrecta");
                }

            } catch (SQLException exception) {

                throw new IllegalStateException(
                        "No se pudo verificar la base de datos",
                        exception);
            }

            flyway.migrate();
        };
    }
}
