package com.kiki.turnos.pago;

import com.fasterxml.jackson.databind.JsonNode;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.AppPropiedades;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Checkout Pro. Un solo access token para toda la instalación (ver README, "Pendientes"). */
@Component
@ConditionalOnProperty(name = "app.pagos.proveedor", havingValue = "mercadopago")
class MercadoPagoPasarela implements PasarelaPago {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx");

    private final AppPropiedades app;
    private final RestClient http;

    MercadoPagoPasarela(AppPropiedades app) {
        this.app = app;
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(5));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl("https://api.mercadopago.com").requestFactory(fabrica)
                .defaultHeader("Authorization", "Bearer " + app.pagos().mpAccessToken()).build();
    }

    @Override
    public String crearLink(PedidoLink p) {
        exigirToken();
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("items", List.of(Map.of("title", p.titulo(), "quantity", 1, "currency_id", "ARS",
                "unit_price", p.monto())));
        cuerpo.put("external_reference", p.referencia());
        cuerpo.put("notification_url", app.apiUrl() + "/api/publico/pagos/webhook?source_news=webhooks");
        cuerpo.put("back_urls", Map.of("success", p.urlVuelta(), "pending", p.urlVuelta(), "failure", p.urlVuelta()));
        // Solo medios que acreditan al instante: el horario se reserva por pocos minutos.
        cuerpo.put("binary_mode", true);
        cuerpo.put("payment_methods", Map.of("excluded_payment_types",
                List.of(Map.of("id", "ticket"), Map.of("id", "atm"))));
        if (p.vence() != null) {
            cuerpo.put("expires", true);
            cuerpo.put("expiration_date_to", FECHA.format(p.vence()));
        }
        var r = http.post().uri("/checkout/preferences").header("X-Idempotency-Key", p.referencia())
                .body(cuerpo).retrieve().body(JsonNode.class);
        return r.path("init_point").asText();
    }

    @Override
    public PagoExterno consultar(String id) {
        exigirToken();
        var r = http.get().uri("/v1/payments/{id}", id).retrieve().body(JsonNode.class);
        return new PagoExterno(r.path("id").asText(), r.path("external_reference").asText(null),
                "approved".equals(r.path("status").asText()),
                new BigDecimal(r.path("transaction_amount").asText("0")), r.path("currency_id").asText());
    }

    @Override
    public void devolver(String id) {
        exigirToken();
        http.post().uri("/v1/payments/{id}/refunds", id).header("X-Idempotency-Key", "devolucion-" + id)
                .body(Map.of()).retrieve().toBodilessEntity();
    }

    private void exigirToken() {
        if (!StringUtils.hasText(app.pagos().mpAccessToken())) {
            throw ApiException.regla("El pago online todavía no está configurado");
        }
    }
}
