package com.kiki.turnos;

import com.kiki.turnos.soporte.IntegracionTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConfiguracionTest extends IntegracionTest {

    @Test
    void unaVeterinariaNuevaQuedaConfigurada() throws Exception {
        var l = nuevoLocal("veterinaria");
        var n = leer(get(l.sesion(), "/api/negocio"));
        assertThat(n.get("usaAtendido").asBoolean()).isTrue();
        assertThat(n.get("vocabulario").get("atendido").asText()).isEqualTo("Mascota");
        assertThat(n.get("campos").findValuesAsText("clave")).contains("especie", "raza", "peso", "fechaNacimiento");
        assertThat(leer(get(l.sesion(), "/api/servicios")).findValuesAsText("nombre"))
                .containsExactly("Consulta", "Vacunación", "Baño y corte");
    }

    @Test
    void losRubrosSalenDeLosArchivosYOtroVaUltimo() throws Exception {
        var rubros = leer(get(null, "/api/presets")).findValuesAsText("rubro");
        assertThat(rubros).containsExactly("estetica", "peluqueria", "veterinaria", "otro");
    }

    @Test
    void losCamposExtraSeValidanContraElRubro() throws Exception {
        var l = nuevoLocal("veterinaria");
        var t = turno(l, en(3, 10, 0), telefono());
        post(l.sesion(), "/api/turnos", t).andExpect(status().isUnprocessableEntity()); // falta la mascota
        t.put("atendidoNuevo", Map.of("nombre", "Pancho", "campos", Map.of("especie", "Dragón")));
        post(l.sesion(), "/api/turnos", t).andExpect(status().isUnprocessableEntity());
        t.put("atendidoNuevo", Map.of("nombre", "Pancho", "campos", Map.of("especie", "Perro", "esAdmin", true)));
        post(l.sesion(), "/api/turnos", t).andExpect(status().isUnprocessableEntity());
        t.put("atendidoNuevo", Map.of("nombre", "Pancho", "campos", Map.of("especie", "Perro", "peso", 12.5)));
        post(l.sesion(), "/api/turnos", t).andExpect(status().isOk());
        // Los intentos fallidos no dejaron clientes a medio crear
        assertThat(leer(get(l.sesion(), "/api/clientes"))).hasSize(1);
    }

    @Test
    void buscaPorNombreTelefonoOMascota() throws Exception {
        var l = nuevoLocal("veterinaria");
        var t = turno(l, en(3, 10, 0), "+5491155554321");
        t.put("atendidoNuevo", Map.of("nombre", "Pancho", "campos", Map.of("especie", "Perro")));
        post(l.sesion(), "/api/turnos", t).andExpect(status().isOk());
        for (String q : List.of("ana", "5555-4321".replace("-", ""), "PANCHO")) {
            assertThat(leer(get(l.sesion(), "/api/clientes?q=" + q))).as(q).hasSize(1);
        }
        assertThat(leer(get(l.sesion(), "/api/clientes?q=%25"))).isEmpty(); // % no es comodín
    }

    @Test
    void elTelefonoVaEnFormatoInternacional() throws Exception {
        var l = nuevoLocal("otro");
        post(l.sesion(), "/api/clientes", Map.of("nombre", "Ana", "telefono", "11 2233-4455", "aceptaWhatsapp", false))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elPanelSeGuardaPorUsuario() throws Exception {
        var l = nuevoLocal("otro");
        assertThat(leer(get(l.sesion(), "/api/panel"))).isEmpty();
        put(l.sesion(), "/api/panel", Map.of("disposicion", List.of(Map.of("id", "turnos-hoy", "x", 0, "y", 0, "w", 6, "h", 4))))
                .andExpect(status().isNoContent());
        assertThat(leer(get(l.sesion(), "/api/panel")).get(0).get("id").asText()).isEqualTo("turnos-hoy");
        for (String w : List.of("turnos-hoy", "sala-espera", "huecos-libres", "senias-pendientes", "recordatorios",
                "ocupacion", "ausentismo", "seguimiento", "notas")) {
            get(l.sesion(), "/api/widgets/" + w).andExpect(status().isOk());
        }
        get(l.sesion(), "/api/widgets/proximo-turno").andExpect(status().isNoContent());
        get(l.sesion(), "/api/reportes/servicios").andExpect(status().isOk());
    }

    @Test
    void elSeguimientoDeVacunasNoSeRompeConElFormato() throws Exception {
        var l = nuevoLocal("veterinaria");
        var t = turno(l, en(3, 10, 0), telefono());
        t.put("atendidoNuevo", Map.of("nombre", "Pancho", "campos",
                Map.of("especie", "Perro", "proximaVacuna", en(10, 0, 0).toLocalDate().toString())));
        post(l.sesion(), "/api/turnos", t).andExpect(status().isOk());
        var s = leer(get(l.sesion(), "/api/widgets/seguimiento"));
        assertThat(s.get("tipo").asText()).isEqualTo("VACUNAS");
        assertThat(s.get("items")).hasSize(1);
    }
}
