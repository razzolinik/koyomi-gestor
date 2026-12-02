package com.kiki.turnos;

import com.fasterxml.jackson.databind.JsonNode;
import com.kiki.turnos.notificacion.Notificacion;
import com.kiki.turnos.notificacion.NotificacionRepository;
import com.kiki.turnos.notificacion.RespuestasTarea;
import com.kiki.turnos.pago.*;
import com.kiki.turnos.soporte.IntegracionTest;
import com.kiki.turnos.soporte.PostgresDePrueba;
import com.kiki.turnos.turno.TurnoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReservaYSeniaTest extends IntegracionTest {
    @Autowired private PagoRepository pagos;
    @Autowired private PagoService pagoService;
    @Autowired private PasarelaSimulada pasarela;
    @Autowired private TurnoRepository turnos;
    @Autowired private NotificacionRepository notificaciones;
    @Autowired private RespuestasTarea respuestas;

    private Local conSenia() throws Exception {
        var l = nuevoLocal("peluqueria");
        var s = servicioBase();
        s.put("precio", 10000);
        s.put("pideSenia", true);
        s.put("seniaTipo", "PORCENTAJE");
        s.put("seniaValor", 30);
        put(l.sesion(), "/api/servicios/" + l.servicio(), s).andExpect(status().isOk());
        abrirReservas(l);
        return l;
    }

    private Map<String, Object> reserva(Local l, OffsetDateTime inicio) {
        return new HashMap<>(Map.of("servicioId", l.servicio(), "inicio", inicio.toString(), "nombre", "Beto",
                "telefono", telefono(), "aceptaWhatsapp", true));
    }

    private ResultActions reservar(Local l, Map<String, Object> r) throws Exception {
        return post(null, "/api/publico/negocios/" + l.slug() + "/reservas", r);
    }

    private JsonNode ver(String token) throws Exception { return leer(get(null, "/api/publico/reservas/" + token)); }

    private Pago pagoDe(String token) {
        var t = turnos.buscarPorToken(token).orElseThrow();
        return pagos.deTurnos(t.getNegocioId(), List.of(t.getId())).getFirst();
    }

    @Test
    void soloSeReservaLoQueSeOfrece() throws Exception {
        var l = nuevoLocal("peluqueria");
        get(null, "/api/publico/negocios/" + l.slug()).andExpect(status().isNotFound()); // todavía apagada
        abrirReservas(l);
        var dia = en(3, 0, 0).toLocalDate();
        var huecos = leer(get(null, "/api/publico/negocios/" + l.slug() + "/disponibilidad?servicioId=" + l.servicio()
                + "&desde=" + dia + "&hasta=" + dia));
        assertThat(huecos).hasSize(18);
        reservar(l, reserva(l, en(3, 8, 0))).andExpect(status().isConflict());   // cerrado
        reservar(l, reserva(l, en(3, 9, 7))).andExpect(status().isConflict());   // fuera de la grilla
        reservar(l, reserva(l, en(-1, 10, 0))).andExpect(status().isConflict()); // pasado
        reservar(l, reserva(l, en(90, 10, 0))).andExpect(status().isConflict()); // demasiado lejos
        String token = leer(reservar(l, reserva(l, en(3, 9, 0)))).get("token").asText();
        assertThat(ver(token).get("estado").asText()).isEqualTo("CONFIRMADO");
        reservar(l, reserva(l, en(3, 9, 0))).andExpect(status().isConflict());
        get(null, "/api/publico/reservas/" + token + "/calendario.ics").andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("BEGIN:VEVENT")));
    }

    @Test
    void losCierresYFeriadosNoSeOfrecen() throws Exception {
        var l = nuevoLocal("peluqueria");
        abrirReservas(l);
        post(l.sesion(), "/api/bloqueos", Map.of("inicio", en(3, 9, 0).toString(), "fin", en(3, 17, 0).toString(),
                "motivo", "Feriado")).andExpect(status().isOk());
        var dia = en(3, 0, 0).toLocalDate();
        assertThat(leer(get(null, "/api/publico/negocios/" + l.slug() + "/disponibilidad?servicioId=" + l.servicio()
                + "&desde=" + dia + "&hasta=" + dia))).hasSize(2);
    }

    @Test
    void pagarLaSeniaConfirmaUnaSolaVez() throws Exception {
        var l = conSenia();
        String token = leer(reservar(l, reserva(l, en(3, 10, 0)))).get("token").asText();
        assertThat(ver(token).get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(ver(token).get("montoSenia").decimalValue()).isEqualByComparingTo("3000");
        String link = leer(post(null, "/api/publico/reservas/" + token + "/pago", null)).get("link").asText();
        String referencia = link.substring(link.lastIndexOf('/') + 1);

        for (int i = 0; i < 3; i++) {
            post(null, "/api/publico/pagos/simulado/" + referencia, null).andExpect(status().isNoContent());
        }
        assertThat(ver(token).get("estado").asText()).isEqualTo("CONFIRMADO");
        assertThat(ver(token).get("senia").asText()).isEqualTo("PAGADA");
        var t = turnos.buscarPorToken(token).orElseThrow();
        assertThat(pagos.deTurnos(t.getNegocioId(), List.of(t.getId()))).hasSize(1);
    }

    @Test
    void unMontoMenorNoConfirma() throws Exception {
        var l = conSenia();
        String token = leer(reservar(l, reserva(l, en(3, 10, 0)))).get("token").asText();
        pagoService.procesarAviso(pasarela.aprobar(pagoDe(token).getReferencia(), new BigDecimal("1")));
        assertThat(ver(token).get("estado").asText()).isEqualTo("PENDIENTE");
    }

    @Test
    void elWebhookSinFirmaValidaSeRechaza() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/publico/pagos/webhook?data.id=123&type=payment")).andExpect(status().isUnauthorized());
        mvc.perform(MockMvcRequestBuilders.post("/api/publico/pagos/webhook?data.id=123&type=payment")
                .header("x-signature", "ts=1,v1=" + "0".repeat(64)).header("x-request-id", "r"))
                .andExpect(status().isUnauthorized());
        mvc.perform(MockMvcRequestBuilders.post("/api/publico/pagos/webhook?data.id=123&type=payment")
                .header("x-signature", "ts=1,v1=" + FirmaWebhook.hmac("firma-de-prueba", "id:123;request-id:r;ts:1;"))
                .header("x-request-id", "r")).andExpect(status().isOk());
    }

    @Test
    void laSeniaVencidaLiberaElHuecoYUnPagoTardioSeDevuelve() throws Exception {
        var l = conSenia();
        String token = leer(reservar(l, reserva(l, en(3, 10, 0)))).get("token").asText();
        String referencia = pagoDe(token).getReferencia();
        try (var c = PostgresDePrueba.iniciar().comoApp(); var st = c.createStatement()) {
            st.executeUpdate("UPDATE pago SET vence_en = now() - interval '1 minute' WHERE referencia = '" + referencia + "'");
        }
        pagoService.vencerSenias();
        assertThat(ver(token).get("estado").asText()).isEqualTo("CANCELADO");
        reservar(l, reserva(l, en(3, 10, 0))).andExpect(status().isOk());

        String externo = pasarela.aprobar(referencia, new BigDecimal("3000"));
        pagoService.procesarAviso(externo);
        pagoService.procesarAviso(externo);
        assertThat(ver(token).get("estado").asText()).isEqualTo("CANCELADO");
        pagoService.ejecutarDevoluciones();
        var t = turnos.buscarPorToken(token).orElseThrow();
        var devueltos = pagos.deTurnos(t.getNegocioId(), List.of(t.getId())).stream()
                .filter(p -> p.getEstado() == EstadoSenia.DEVUELTA).toList();
        assertThat(devueltos).hasSize(1);
        assertThat(devueltos.getFirst().getDevueltoEn()).isNotNull();
    }

    @Test
    void laPoliticaDecideSiSeDevuelveOSePierde() throws Exception {
        var l = conSenia();
        for (var caso : Map.of(3, "DEVUELTA", 0, "PERDIDA").entrySet()) {
            // en el mismo día hay menos de 24 h: se carga por recepción para no depender de la hora actual
            var inicio = caso.getKey() == 0 ? OffsetDateTime.now().plusHours(3).withNano(0) : en(caso.getKey(), 12, 0);
            var t = turno(l, inicio, telefono());
            t.put("pedirSenia", true);
            long id = leer(post(l.sesion(), "/api/turnos", t)).get("id").asLong();
            var pagado = leer(post(l.sesion(), "/api/turnos/" + id + "/senia", Map.of("medio", "EFECTIVO")));
            assertThat(pagado.get("estado").asText()).isEqualTo("CONFIRMADO");
            var c = leer(post(l.sesion(), "/api/turnos/" + id + "/cancelar", Map.of("motivo", "CLIENTE")));
            assertThat(c.get("senia").get("estado").asText()).isEqualTo(caso.getValue());
        }
    }

    @Test
    void elOutboxGuardaLosRecordatoriosYSeActualizaAlReprogramar() throws Exception {
        var l = nuevoLocal("peluqueria");
        put(l.sesion(), "/api/negocio/recordatorios", Map.of("recordatoriosActivos", true, "recordatorio24h", true,
                "recordatorio2h", true, "canal", "WHATSAPP", "googleCalendar", true)).andExpect(status().isOk());
        JsonNode t = leer(post(l.sesion(), "/api/turnos", turno(l, en(5, 10, 0), telefono())));
        long id = t.get("id").asLong();
        long negocio = leer(get(l.sesion(), "/api/negocio")).get("id").asLong();
        assertThat(pendientes(negocio, id)).containsExactlyInAnyOrder("RECORDATORIO_24H", "RECORDATORIO_2H", "CALENDARIO_CREAR");

        post(l.sesion(), "/api/turnos/" + id + "/reprogramar",
                Map.of("inicio", en(6, 10, 0).toString(), "profesionalId", l.profesional())).andExpect(status().isOk());
        assertThat(pendientes(negocio, id)).containsExactlyInAnyOrder("RECORDATORIO_24H", "RECORDATORIO_2H",
                "CALENDARIO_CREAR", "CALENDARIO_MOVER");
        var n = notificaciones.findByNegocioIdAndTurnoIdOrderById(negocio, id).stream()
                .filter(x -> x.getEstado() == Notificacion.Estado.PENDIENTE && x.getTipo() == Notificacion.Tipo.RECORDATORIO_24H)
                .findFirst().orElseThrow();
        assertThat(n.getEnviarEn().toInstant()).isEqualTo(en(6, 10, 0).minusHours(24).toInstant());
        assertThat(n.getMensaje()).contains("10:00");

        // El cliente contesta "Cancelo": n8n lo anota con su propio usuario y la app lo aplica
        try (var c = PostgresDePrueba.iniciar().comoN8n(); var st = c.createStatement()) {
            st.executeUpdate("UPDATE notificacion SET estado = 'ENVIADO', respuesta = 'CANCELO' WHERE id = " + n.getId());
        }
        respuestas.procesar();
        assertThat(leer(get(l.sesion(), "/api/turnos/" + id)).get("estado").asText()).isEqualTo("CANCELADO");
        assertThat(pendientes(negocio, id)).contains("CALENDARIO_BORRAR").doesNotContain("RECORDATORIO_2H");
    }

    private List<String> pendientes(long negocio, long turno) {
        return notificaciones.findByNegocioIdAndTurnoIdOrderById(negocio, turno).stream()
                .filter(x -> x.getEstado() == Notificacion.Estado.PENDIENTE).map(x -> x.getTipo().name()).toList();
    }

    @Test
    void laReservaTieneLimiteYNoFiltraClientes() throws Exception {
        var l = nuevoLocal("peluqueria");
        abrirReservas(l);
        String tel = telefono();
        for (int i = 0; i < 4; i++) {
            var r = reserva(l, en(3 + i, 9, 0));
            r.put("telefono", tel);
            reservar(l, r).andExpect(status().isOk());
        }
        var quinta = reserva(l, en(8, 9, 0));
        quinta.put("telefono", tel);
        quinta.put("nombre", "Impostor");
        reservar(l, quinta).andExpect(status().isUnprocessableEntity());
        var cliente = leer(get(l.sesion(), "/api/clientes")).get(0);
        assertThat(cliente.get("nombre").asText()).isEqualTo("Beto");
        for (int i = 0; i < 3; i++) reservar(l, reserva(l, en(20, 8, 0)));
        reservar(l, reserva(l, en(9, 9, 0))).andExpect(status().isTooManyRequests());
    }

    @Test
    void laListaDeEsperaSugiereAQuienLeSirve() throws Exception {
        var l = nuevoLocal("peluqueria");
        JsonNode t = leer(post(l.sesion(), "/api/turnos", turno(l, en(3, 10, 0), telefono())));
        long cliente = t.get("cliente").get("id").asLong();
        int dia = en(3, 0, 0).getDayOfWeek().getValue();
        var si = Map.of("clienteId", cliente, "servicioId", l.servicio(), "dias", List.of(dia), "hasta", "12:00");
        var no = Map.of("clienteId", cliente, "servicioId", l.servicio(), "dias", List.of(dia % 7 + 1));
        var tarde = Map.of("clienteId", cliente, "servicioId", l.servicio(), "dias", List.of(), "desde", "15:00");
        for (var e : List.of(si, no, tarde)) post(l.sesion(), "/api/lista-espera", e).andExpect(status().isOk());
        post(l.sesion(), "/api/turnos/" + t.get("id").asLong() + "/cancelar", Map.of("motivo", "CLIENTE"));
        assertThat(leer(get(l.sesion(), "/api/lista-espera/sugerencias?turnoId=" + t.get("id").asLong()))).hasSize(1);
    }
}
