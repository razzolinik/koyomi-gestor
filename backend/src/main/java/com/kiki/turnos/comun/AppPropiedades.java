package com.kiki.turnos.comun;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppPropiedades(
        String frontUrl, String apiUrl, Jwt jwt, boolean cookieSegura, Captcha captcha, Pagos pagos, boolean demo) {
    public record Jwt(String secreto, int horas) {}
    public record Captcha(boolean habilitado, String secreto) {}
    public record Pagos(String proveedor, String mpAccessToken, String mpWebhookSecreto) {}
}
