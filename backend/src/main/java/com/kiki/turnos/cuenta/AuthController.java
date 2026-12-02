package com.kiki.turnos.cuenta;

import com.kiki.turnos.cuenta.CuentaDtos.*;
import com.kiki.turnos.seguridad.JwtServicio;
import com.kiki.turnos.seguridad.LimitadorIntentos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final CuentaService cuentas;
    private final JwtServicio jwt;
    private final LimitadorIntentos limite;

    /** El front lo llama al abrir: la respuesta trae la cookie XSRF-TOKEN. */
    @GetMapping("/csrf")
    ResponseEntity<Void> csrf() { return ResponseEntity.noContent().build(); }

    @PostMapping("/registro")
    ResponseEntity<Void> registro(@Valid @RequestBody RegistroRequest r, HttpServletRequest req) {
        limite.exigir("registro", req.getRemoteAddr(), 5, Duration.ofHours(1));
        return conSesion(cuentas.registrar(r));
    }

    @PostMapping("/login")
    ResponseEntity<Void> login(@Valid @RequestBody LoginRequest r, HttpServletRequest req) {
        limite.exigir("login", req.getRemoteAddr(), 20, Duration.ofMinutes(5));
        return conSesion(cuentas.ingresar(r));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout() {
        cuentas.salir();
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, jwt.cookieVacia().toString()).build();
    }

    @GetMapping("/me")
    SesionResponse me() { return cuentas.yo(); }

    @GetMapping("/invitacion/{token}")
    InvitacionInfo invitacion(@PathVariable String token, HttpServletRequest req) {
        limite.exigir("invitacion", req.getRemoteAddr(), 20, Duration.ofMinutes(5));
        return cuentas.verInvitacion(token);
    }

    @PostMapping("/invitacion/aceptar")
    ResponseEntity<Void> aceptar(@Valid @RequestBody AceptarRequest r, HttpServletRequest req) {
        limite.exigir("invitacion", req.getRemoteAddr(), 20, Duration.ofMinutes(5));
        return conSesion(cuentas.aceptar(r));
    }

    private ResponseEntity<Void> conSesion(Usuario u) {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, jwt.cookiePara(u).toString()).build();
    }
}
