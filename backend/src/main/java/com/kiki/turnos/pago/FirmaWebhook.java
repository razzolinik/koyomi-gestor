package com.kiki.turnos.pago;

import com.kiki.turnos.comun.AppPropiedades;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Verifica el header x-signature de Mercado Pago (HMAC-SHA256). Sin secreto configurado, rechaza. */
@Component
@RequiredArgsConstructor
public class FirmaWebhook {
    private final AppPropiedades app;

    public boolean valida(String firma, String requestId, String dataId) {
        String secreto = app.pagos().mpWebhookSecreto();
        if (!StringUtils.hasText(secreto) || firma == null || dataId == null) return false;
        String ts = null;
        String v1 = null;
        for (String parte : firma.split(",")) {
            String[] kv = parte.split("=", 2);
            if (kv.length != 2) continue;
            if (kv[0].strip().equals("ts")) ts = kv[1].strip();
            if (kv[0].strip().equals("v1")) v1 = kv[1].strip();
        }
        if (ts == null || v1 == null) return false;
        String manifiesto = "id:" + dataId.toLowerCase() + ";"
                + (requestId == null ? "" : "request-id:" + requestId + ";") + "ts:" + ts + ";";
        return MessageDigest.isEqual(hmac(secreto, manifiesto).getBytes(StandardCharsets.UTF_8),
                v1.getBytes(StandardCharsets.UTF_8));
    }

    public static String hmac(String secreto, String texto) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
