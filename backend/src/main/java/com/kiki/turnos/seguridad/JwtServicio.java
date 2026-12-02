package com.kiki.turnos.seguridad;

import com.kiki.turnos.comun.AppPropiedades;
import com.kiki.turnos.cuenta.Usuario;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

/** Emite y lee el JWT, que viaja solo en una cookie HttpOnly. */
@Component
public class JwtServicio {
    public static final String COOKIE = "sesion";

    private final NimbusJwtEncoder codificador;
    private final NimbusJwtDecoder decodificador;
    private final Duration duracion;
    private final boolean segura;
    private final Clock reloj;

    public JwtServicio(AppPropiedades app, Clock reloj) {
        byte[] secreto = Optional.ofNullable(app.jwt().secreto()).orElse("").getBytes(StandardCharsets.UTF_8);
        if (secreto.length < 32) {
            throw new IllegalStateException("JWT_SECRETO debe tener al menos 32 caracteres");
        }
        var clave = new SecretKeySpec(secreto, "HmacSHA256");
        this.codificador = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
        this.decodificador = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
        this.duracion = Duration.ofHours(app.jwt().horas());
        this.segura = app.cookieSegura();
        this.reloj = reloj;
    }

    public ResponseCookie cookiePara(Usuario u) {
        var ahora = reloj.instant();
        var claims = JwtClaimsSet.builder()
                .subject(u.getId().toString())
                .claim("v", u.getVersionSesion())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(duracion))
                .build();
        var token = codificador.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return cookie(token, duracion);
    }

    public ResponseCookie cookieVacia() { return cookie("", Duration.ZERO); }

    public Optional<Jwt> leer(String token) {
        try {
            return Optional.of(decodificador.decode(token));
        } catch (JwtException e) {
            return Optional.empty();
        }
    }

    private ResponseCookie cookie(String valor, Duration vida) {
        return ResponseCookie.from(COOKIE, valor)
                .httpOnly(true).secure(segura).sameSite("Lax").path("/").maxAge(vida).build();
    }
}
