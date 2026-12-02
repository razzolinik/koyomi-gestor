package com.kiki.turnos.soporte;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;

/**
 * Postgres real. Con Docker usa Testcontainers (es lo que corre en CI); sin Docker, un
 * Postgres embebido que baja Maven. En los dos casos crea los mismos usuarios que producción.
 */
public final class PostgresDePrueba {
    private static PostgresDePrueba unico;
    private final String jdbc;

    private PostgresDePrueba(String jdbc) { this.jdbc = jdbc; }

    public static synchronized PostgresDePrueba iniciar() {
        if (unico == null) unico = conDocker() ? contenedor() : embebido(null, 0);
        return unico;
    }

    /** Para desarrollo sin Docker: guarda los datos entre corridas. */
    public static PostgresDePrueba embebido(Path datos, int puerto) {
        try {
            var b = EmbeddedPostgres.builder().setPort(puerto);
            if (datos != null) b.setDataDirectory(datos).setCleanDataDirectory(false);
            var pg = b.start();
            return preparar(pg.getJdbcUrl("postgres", "postgres"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static PostgresDePrueba contenedor() {
        @SuppressWarnings("resource")
        var c = new PostgreSQLContainer<>("postgres:17-alpine").withUsername("postgres").withPassword("postgres");
        c.start();
        return preparar(c.getJdbcUrl() + (c.getJdbcUrl().contains("?") ? "&" : "?") + "user=postgres&password=postgres");
    }

    private static boolean conDocker() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static PostgresDePrueba preparar(String admin) {
        try (Connection c = DriverManager.getConnection(admin); var st = c.createStatement()) {
            st.execute("""
                    DO $$ BEGIN
                        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'turnos_owner') THEN
                            CREATE ROLE turnos_owner LOGIN PASSWORD 'owner';
                            CREATE ROLE app_turnos LOGIN PASSWORD 'app';
                            CREATE ROLE n8n_notif LOGIN PASSWORD 'n8n';
                        END IF;
                    END $$""");
            try (var rs = st.executeQuery("SELECT 1 FROM pg_database WHERE datname = 'turnos'")) {
                if (rs.next()) return new PostgresDePrueba(base(admin));
            }
            st.execute("CREATE DATABASE turnos OWNER turnos_owner");
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        String sinUsuario = base(admin);
        try (Connection c = DriverManager.getConnection(conUsuario(admin)); var st = c.createStatement()) {
            st.execute("REVOKE CREATE ON SCHEMA public FROM PUBLIC");
            st.execute("GRANT ALL ON SCHEMA public TO turnos_owner");
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return new PostgresDePrueba(sinUsuario);
    }

    private static String conUsuario(String admin) {
        return admin.replaceFirst("(jdbc:postgresql://[^/]+/)[^?]+", "$1turnos");
    }

    private static String base(String admin) { return conUsuario(admin).replaceFirst("\\?.*$", ""); }

    public String url() { return jdbc; }

    public Connection comoN8n() throws SQLException { return DriverManager.getConnection(jdbc, "n8n_notif", "n8n"); }

    public Connection comoApp() throws SQLException { return DriverManager.getConnection(jdbc, "app_turnos", "app"); }

    public Map<String, String> propiedades() {
        return Map.of("spring.datasource.url", jdbc,
                "spring.datasource.username", "app_turnos", "spring.datasource.password", "app",
                "spring.flyway.user", "turnos_owner", "spring.flyway.password", "owner");
    }
}
