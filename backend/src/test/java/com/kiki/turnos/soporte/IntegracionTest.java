package com.kiki.turnos.soporte;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kiki.turnos.seguridad.LimitadorIntentos;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Base de los tests de integración: app completa contra un Postgres real. */
@SpringBootTest(properties = {
        "app.jwt.secreto=secreto-de-prueba-con-mas-de-treinta-y-dos", "app.captcha.habilitado=false",
        "app.pagos.proveedor=simulado", "app.pagos.mp-webhook-secreto=firma-de-prueba", "app.cookie-segura=false",
        "app.demo=false", "app.tareas.inicio=86400000"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegracionTest {
    protected static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final AtomicInteger SECUENCIA = new AtomicInteger((int) (System.nanoTime() % 1_000_000));

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired private LimitadorIntentos limitador;

    @DynamicPropertySource
    static void base(DynamicPropertyRegistry r) {
        PostgresDePrueba.iniciar().propiedades().forEach((k, v) -> r.add(k, () -> v));
    }

    @BeforeEach
    void sinLimites() { limitador.reiniciar(); }

    /** Un negocio listo para usar: abre todos los días de 9 a 18. */
    protected record Local(Cookie sesion, String slug, String email, long profesional, long servicio) {}

    protected Local nuevoLocal(String rubro) throws Exception {
        int n = SECUENCIA.incrementAndGet();
        String slug = "local-" + n;
        String email = "admin" + n + "@prueba.example";
        var sesion = post(null, "/api/auth/registro", Map.of("nombre", "Admin", "email", email, "password", "clave-segura-1",
                "negocio", "Local " + n, "rubro", rubro, "zonaHoraria", ZONA.getId(), "slug", slug))
                .andExpect(status().isNoContent()).andReturn().getResponse().getCookie("sesion");
        var servicios = leer(get(sesion, "/api/servicios"));
        long servicio = servicios.size() > 0 ? servicios.get(0).get("id").asLong()
                : leer(post(sesion, "/api/servicios", servicioBase())).get("id").asLong();
        long profesional = leer(post(sesion, "/api/profesionales", Map.of("nombre", "Pro", "color", "#4E6B57",
                "activo", true, "servicios", List.of(servicio)))).get("id").asLong();
        List<Map<String, Object>> franjas = new ArrayList<>();
        for (int d = 1; d <= 7; d++) franjas.add(Map.of("diaSemana", d, "desde", "09:00", "hasta", "18:00"));
        put(sesion, "/api/horarios", Map.of("franjas", franjas)).andExpect(status().isNoContent());
        return new Local(sesion, slug, email, profesional, servicio);
    }

    protected Map<String, Object> servicioBase() {
        return new HashMap<>(Map.of("nombre", "Consulta", "duracionMin", 30, "margenMin", 0, "pideSenia", false,
                "reservableOnline", true, "activo", true));
    }

    protected void abrirReservas(Local l) throws Exception {
        put(l.sesion(), "/api/negocio/reserva", Map.of("reservaOnline", true, "politicaDisponibilidad", "DURACION",
                "intervaloMin", 30, "anticipacionMinHoras", 2, "anticipacionMaxDias", 60, "seniaVenceMin", 30,
                "seniaHorasDevolucion", 24)).andExpect(status().isOk());
    }

    protected Map<String, Object> turno(Local l, OffsetDateTime inicio, String telefono) {
        Map<String, Object> m = new HashMap<>();
        m.put("profesionalId", l.profesional());
        m.put("servicioId", l.servicio());
        m.put("clienteNuevo", Map.of("nombre", "Ana " + telefono, "telefono", telefono, "aceptaWhatsapp", true));
        m.put("inicio", inicio.toString());
        m.put("pedirSenia", false);
        return m;
    }

    protected static OffsetDateTime en(int dias, int hora, int minuto) {
        return LocalDate.now(ZONA).plusDays(dias).atTime(hora, minuto).atZone(ZONA).toOffsetDateTime();
    }

    protected static String telefono() { return "+54911%08d".formatted(SECUENCIA.incrementAndGet()); }

    protected ResultActions get(Cookie sesion, String url) throws Exception { return pedir(HttpMethod.GET, sesion, url, null); }
    protected ResultActions post(Cookie sesion, String url, Object c) throws Exception { return pedir(HttpMethod.POST, sesion, url, c); }
    protected ResultActions put(Cookie sesion, String url, Object c) throws Exception { return pedir(HttpMethod.PUT, sesion, url, c); }

    private ResultActions pedir(HttpMethod metodo, Cookie sesion, String url, Object cuerpo) throws Exception {
        // Igual que el front: cookie XSRF-TOKEN + el mismo valor en el header
        String token = UUID.randomUUID().toString();
        var r = request(metodo, java.net.URI.create(url)).header("X-XSRF-TOKEN", token);
        r.cookie(new Cookie("XSRF-TOKEN", token));
        if (sesion != null) r.cookie(sesion);
        if (cuerpo != null) r.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        return mvc.perform(r);
    }

    protected JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andExpect(status().is2xxSuccessful()).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    }
}
