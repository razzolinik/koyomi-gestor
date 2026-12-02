package com.kiki.turnos;

import com.fasterxml.jackson.databind.JsonNode;
import com.kiki.turnos.soporte.IntegracionTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SeguridadTest extends IntegracionTest {

    @Test
    void cambiarElIdNoMuestraDatosDeOtroNegocio() throws Exception {
        var a = nuevoLocal("veterinaria");
        var b = nuevoLocal("peluqueria");
        var cuerpo = turno(b, en(3, 10, 0), telefono());
        JsonNode t = leer(post(b.sesion(), "/api/turnos", cuerpo));
        long turno = t.get("id").asLong();
        long cliente = t.get("cliente").get("id").asLong();

        for (String url : List.of("/api/turnos/" + turno, "/api/clientes/" + cliente,
                "/api/turnos/" + turno + "/calendario.ics", "/api/profesionales/" + b.profesional() + "/calendario.ics",
                "/api/lista-espera/sugerencias?turnoId=" + turno)) {
            get(a.sesion(), url).andExpect(status().isNotFound());
        }
        for (String accion : List.of("llegada", "confirmar", "atender", "ausente")) {
            post(a.sesion(), "/api/turnos/" + turno + "/" + accion, null).andExpect(status().isNotFound());
        }
        post(a.sesion(), "/api/turnos/" + turno + "/cancelar", Map.of("motivo", "NEGOCIO")).andExpect(status().isNotFound());
        post(a.sesion(), "/api/turnos/" + turno + "/senia", Map.of("medio", "EFECTIVO")).andExpect(status().isNotFound());
        post(a.sesion(), "/api/turnos/" + turno + "/reprogramar",
                Map.of("inicio", en(3, 15, 0).toString(), "profesionalId", a.profesional())).andExpect(status().isNotFound());
        put(a.sesion(), "/api/servicios/" + b.servicio(), servicioBase()).andExpect(status().isNotFound());
        put(a.sesion(), "/api/horarios?profesionalId=" + b.profesional(), Map.of("franjas", List.of()))
                .andExpect(status().isNotFound());

        // Tampoco se pueden mezclar ids ajenos en un alta propia
        for (String clave : List.of("profesionalId", "servicioId", "clienteId")) {
            var mezcla = turno(a, en(3, 10, 0), telefono());
            mezcla.put(clave, Map.of("profesionalId", b.profesional(), "servicioId", b.servicio(), "clienteId", cliente).get(clave));
            post(a.sesion(), "/api/turnos", mezcla).andExpect(status().isNotFound());
        }
        assertThat(leer(get(a.sesion(), "/api/clientes"))).isEmpty();
        assertThat(leer(get(a.sesion(), "/api/agenda?desde=" + en(2, 0, 0).toInstant() + "&hasta=" + en(5, 0, 0).toInstant())))
                .isEmpty();
    }

    @Test
    void sinSesionNoSeVeNada() throws Exception {
        for (String url : List.of("/api/turnos/1", "/api/clientes", "/api/negocio", "/api/panel", "/api/avisos",
                "/api/usuarios", "/api/auth/me", "/api/widgets/ausentismo")) {
            get(null, url).andExpect(status().isUnauthorized());
        }
        get(new Cookie("sesion", "eyJhbGciOiJub25lIn0.eyJzdWIiOiIxIiwidiI6MH0."), "/api/auth/me")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenCsrfSeRechaza() throws Exception {
        var l = nuevoLocal("otro");
        mvc.perform(MockMvcRequestBuilders.post("/api/negocio/finalizar").cookie(l.sesion())).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF"));
        mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void laCookieEsHttpOnlyYSameSite() throws Exception {
        var l = nuevoLocal("otro");
        post(null, "/api/auth/login", Map.of("email", l.email(), "password", "clave-segura-1"))
                .andExpect(status().isNoContent())
                .andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.allOf(containsString("sesion="), containsString("HttpOnly"),
                                containsString("SameSite=Lax")))));
    }

    @Test
    void elRolNoSePuedeMandarEnElRegistro() throws Exception {
        Map<String, Object> r = new HashMap<>(Map.of("nombre", "X", "email", "x@prueba.example", "password",
                "clave-segura-1", "negocio", "X", "rubro", "otro", "zonaHoraria", ZONA.getId(), "slug", "con-rol"));
        r.put("rol", "ADMIN");
        post(null, "/api/auth/registro", r).andExpect(status().isBadRequest());
    }

    @Test
    void cincoFallosBloqueanLaCuenta() throws Exception {
        var l = nuevoLocal("otro");
        for (int i = 0; i < 5; i++) {
            post(null, "/api/auth/login", Map.of("email", l.email(), "password", "incorrecta"))
                    .andExpect(status().isUnauthorized());
        }
        post(null, "/api/auth/login", Map.of("email", l.email(), "password", "clave-segura-1"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void elLoginTieneLimitePorIp() throws Exception {
        int ultimo = 0;
        for (int i = 0; i < 21; i++) {
            ultimo = post(null, "/api/auth/login", Map.of("email", "nadie" + i + "@prueba.example", "password", "x"))
                    .andReturn().getResponse().getStatus();
        }
        assertThat(ultimo).isEqualTo(429);
    }

    @Test
    void salirInvalidaElTokenYaEmitido() throws Exception {
        var l = nuevoLocal("otro");
        post(l.sesion(), "/api/auth/logout", null).andExpect(status().isNoContent());
        get(l.sesion(), "/api/auth/me").andExpect(status().isUnauthorized());
    }

    @Test
    void cadaRolHaceLoSuyo() throws Exception {
        var l = nuevoLocal("peluqueria");
        long t = leer(post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 0), telefono()))).get("id").asLong();
        var recepcion = invitado(l, "RECEPCION", null);
        get(recepcion, "/api/turnos/" + t).andExpect(status().isOk());
        get(recepcion, "/api/usuarios").andExpect(status().isForbidden());
        get(recepcion, "/api/widgets/ausentismo").andExpect(status().isForbidden());
        post(recepcion, "/api/servicios", servicioBase()).andExpect(status().isForbidden());

        // Un profesional sin turnos no ve los de otro, y no puede cancelar ni los propios
        var ajeno = invitado(l, "PROFESIONAL", null);
        get(ajeno, "/api/turnos/" + t).andExpect(status().isNotFound());
        var propio = invitado(l, "PROFESIONAL", l.profesional());
        get(propio, "/api/turnos/" + t).andExpect(status().isOk());
        post(propio, "/api/turnos/" + t + "/cancelar", Map.of("motivo", "NEGOCIO")).andExpect(status().isForbidden());
        post(propio, "/api/turnos/" + t + "/llegada", null).andExpect(status().isOk());
    }

    @Test
    void elUnicoAdminNoSePuedeSacar() throws Exception {
        var l = nuevoLocal("otro");
        long id = leer(get(l.sesion(), "/api/auth/me")).get("id").asLong();
        put(l.sesion(), "/api/usuarios/" + id, Map.of("rol", "RECEPCION", "activo", true))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void losDtosNoFiltranDatosInternos() throws Exception {
        var l = nuevoLocal("otro");
        assertThat(leer(get(l.sesion(), "/api/usuarios")).toString()).doesNotContainIgnoringCase("hash");
        long t = leer(post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 0), telefono()))).get("id").asLong();
        assertThat(leer(get(l.sesion(), "/api/turnos/" + t)).toString()).doesNotContain("tokenPublico", "negocioId");
    }

    private Cookie invitado(Local l, String rol, Long profesionalId) throws Exception {
        Map<String, Object> r = new HashMap<>(Map.of("nombre", rol, "email", telefono().substring(1) + "@prueba.example",
                "rol", rol));
        if (profesionalId != null) r.put("profesionalId", profesionalId);
        String token = leer(post(l.sesion(), "/api/usuarios", r)).get("token").asText();
        return post(null, "/api/auth/invitacion/aceptar", Map.of("token", token, "password", "otra-clave-segura"))
                .andExpect(status().isNoContent()).andReturn().getResponse().getCookie("sesion");
    }
}
