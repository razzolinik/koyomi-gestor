package com.kiki.turnos.avisos;

import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequiredArgsConstructor
public class AvisosController {
    private final AvisosService avisos;
    private final Sesion sesion;

    @GetMapping(value = "/api/avisos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter avisos() { return avisos.conectar(sesion.usuario()); }
}
