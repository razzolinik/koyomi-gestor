package com.kiki.turnos.seguridad;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.AppPropiedades;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Cloudflare Turnstile. Si está habilitado y algo falla, se rechaza (falla cerrado). */
@Slf4j
@Component
public class VerificadorCaptcha {
    private final AppPropiedades.Captcha config;
    private final RestClient http = RestClient.create("https://challenges.cloudflare.com");

    public VerificadorCaptcha(AppPropiedades app) {
        this.config = app.captcha();
        if (config.habilitado() && !StringUtils.hasText(config.secreto())) {
            throw new IllegalStateException(
                    "Falta CAPTCHA_SECRETO (o poné CAPTCHA_HABILITADO=false si es solo una prueba)");
        }
    }

    public void exigir(String token, String ip) {
        if (!config.habilitado()) return;
        boolean ok = false;
        if (StringUtils.hasText(token)) {
            var form = new LinkedMultiValueMap<String, String>();
            form.add("secret", config.secreto());
            form.add("response", token);
            form.add("remoteip", ip);
            try {
                Map<?, ?> r = http.post().uri("/turnstile/v0/siteverify")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
                ok = r != null && Boolean.TRUE.equals(r.get("success"));
            } catch (RuntimeException e) {
                log.warn("No se pudo verificar el captcha: {}", e.getMessage());
            }
        }
        if (!ok) throw ApiException.regla("No pudimos verificar que no sos un robot. Probá de nuevo");
    }
}
