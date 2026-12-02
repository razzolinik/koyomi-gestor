package com.kiki.turnos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kiki.turnos.soporte.IntegracionTest;
import com.kiki.turnos.soporte.PostgresDePrueba;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/** Las consultas de los flujos de n8n corren con los permisos de n8n_notif sobre el esquema real. */
class AutomatizacionTest extends IntegracionTest {
    private static final Path CARPETA = Path.of("..", "automatizacion");

    @ParameterizedTest
    @ValueSource(strings = {"recordatorios-whatsapp.json", "recordatorios-telegram.json", "respuestas.json", "google-calendar.json"})
    void lasConsultasSonValidas(String archivo) throws Exception {
        JsonNode flujo = new ObjectMapper().readTree(Files.readString(CARPETA.resolve(archivo)));
        int consultas = 0;
        try (var c = PostgresDePrueba.iniciar().comoN8n(); var st = c.createStatement()) {
            for (JsonNode nodo : flujo.get("nodes")) {
                if (!nodo.get("type").asText().endsWith(".postgres")) continue;
                // PREPARE + EXPLAIN: valida sintaxis, columnas, tipos y permisos sin tocar datos.
                st.execute("PREPARE q AS " + nodo.at("/parameters/query").asText());
                st.execute("EXPLAIN " + "EXECUTE q" + argumentos(nodo));
                st.execute("DEALLOCATE q");
                consultas++;
            }
        } catch (SQLException e) {
            throw new AssertionError(archivo + ": " + e.getMessage(), e);
        }
        assertThat(consultas).isPositive();
        assertThat(flujo.toString()).doesNotContain("\"credentials\"");
    }

    private static String argumentos(JsonNode nodo) {
        String q = nodo.at("/parameters/query").asText();
        int n = 0;
        while (q.contains("$" + (n + 1))) n++;
        return n == 0 ? "" : "(" + String.join(", ", java.util.Collections.nCopies(n, "'1'")) + ")";
    }
}
