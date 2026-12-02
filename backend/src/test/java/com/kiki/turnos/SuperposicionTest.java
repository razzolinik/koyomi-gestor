package com.kiki.turnos;

import com.kiki.turnos.soporte.IntegracionTest;
import com.kiki.turnos.soporte.PostgresDePrueba;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** "Lista cuando es imposible dar dos turnos en el mismo hueco, incluso desde dos pestañas a la vez". */
class SuperposicionTest extends IntegracionTest {

    @Test
    void elMismoHuecoDaConflicto() throws Exception {
        var l = nuevoLocal("peluqueria");
        post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 0), telefono())).andExpect(status().isOk());
        post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 15), telefono()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("HORARIO_OCUPADO"))
                .andExpect(jsonPath("$.detail").value("Ese horario se acaba de ocupar"));
        // [) : el siguiente puede empezar justo cuando termina el anterior
        post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 30), telefono())).andExpect(status().isOk());
    }

    @Test
    void enSimultaneoGanaUnoSolo() throws Exception {
        var l = nuevoLocal("peluqueria");
        int hilos = 12;
        var largada = new CyclicBarrier(hilos);
        try (var pool = Executors.newFixedThreadPool(hilos)) {
            List<Future<Integer>> r = pool.invokeAll(java.util.Collections.nCopies(hilos, () -> {
                var cuerpo = turno(l, en(4, 11, 0), telefono());
                largada.await();
                return post(l.sesion(), "/api/turnos", cuerpo).andReturn().getResponse().getStatus();
            }));
            int ok = 0;
            for (var f : r) {
                if (f.get() == 200) ok++;
                else assertThat(f.get()).isEqualTo(409);
            }
            assertThat(ok).isEqualTo(1);
        }
        assertThat(leer(get(l.sesion(), "/api/agenda?desde=" + en(4, 0, 0).toInstant() + "&hasta=" + en(5, 0, 0).toInstant())))
                .hasSize(1);
    }

    @Test
    void canceladoLiberaElHueco() throws Exception {
        var l = nuevoLocal("peluqueria");
        long id = leer(post(l.sesion(), "/api/turnos", turno(l, en(3, 12, 0), telefono()))).get("id").asLong();
        post(l.sesion(), "/api/turnos/" + id + "/cancelar", Map.of("motivo", "NEGOCIO")).andExpect(status().isOk());
        post(l.sesion(), "/api/turnos", turno(l, en(3, 12, 0), telefono())).andExpect(status().isOk());
        post(l.sesion(), "/api/turnos/" + id + "/atender", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("TRANSICION_INVALIDA"));
    }

    @Test
    void reprogramarSobreOtroDaConflictoYNoMueveNada() throws Exception {
        var l = nuevoLocal("peluqueria");
        post(l.sesion(), "/api/turnos", turno(l, en(3, 9, 0), telefono())).andExpect(status().isOk());
        long id = leer(post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 0), telefono()))).get("id").asLong();
        post(l.sesion(), "/api/turnos/" + id + "/reprogramar",
                Map.of("inicio", en(3, 9, 15).toString(), "profesionalId", l.profesional())).andExpect(status().isConflict());
        assertThat(leer(get(l.sesion(), "/api/turnos/" + id)).get("inicio").asText())
                .isEqualTo(en(3, 10, 0).toInstant().toString());
        // Correrlo 15 minutos, pisándose consigo mismo, sí vale
        post(l.sesion(), "/api/turnos/" + id + "/reprogramar",
                Map.of("inicio", en(3, 10, 15).toString(), "profesionalId", l.profesional())).andExpect(status().isOk());
    }

    @Test
    void losUsuariosDeBaseTienenLosPermisosJustos() throws Exception {
        nuevoLocal("otro");
        try (var app = PostgresDePrueba.iniciar().comoApp(); var st = app.createStatement()) {
            falla(st, "CREATE TABLE intrusa (id INT)");
            falla(st, "DROP TABLE turno");
            falla(st, "UPDATE auditoria SET accion = 'X'");
            falla(st, "DELETE FROM auditoria");
        }
        try (var n8n = PostgresDePrueba.iniciar().comoN8n(); var st = n8n.createStatement()) {
            st.executeQuery("SELECT * FROM notificacion").close();
            st.executeUpdate("UPDATE notificacion SET estado = 'ENVIADO' WHERE FALSE");
            falla(st, "SELECT * FROM cliente");
            falla(st, "SELECT * FROM turno");
            falla(st, "UPDATE notificacion SET destino = 'x'");
            falla(st, "DELETE FROM notificacion");
        }
    }

    private static void falla(java.sql.Statement st, String sql) {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> st.execute(sql)).as(sql)
                // 42501 = insufficient_privilege, sin depender del idioma del servidor
                .isInstanceOfSatisfying(java.sql.SQLException.class, e -> assertThat(e.getSQLState()).isEqualTo("42501"));
    }
}
