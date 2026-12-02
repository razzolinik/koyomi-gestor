package com.kiki.turnos.comun;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ProblemDetail api(ApiException e) {
        return problema(e.estado(), e.codigo(), e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail denegado() {
        return problema(HttpStatus.FORBIDDEN, "SIN_PERMISO", "No tenés permiso para hacer esto");
    }

    /** La restricción de la base es la que tiene la última palabra sobre los huecos. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integridad(DataIntegrityViolationException e) {
        String detalle = String.valueOf(e.getMostSpecificCause().getMessage());
        if (detalle.contains("turno_sin_superposicion")) return horarioOcupado();
        if (detalle.contains("usuario_email_unico")) {
            return problema(HttpStatus.CONFLICT, "EMAIL_EN_USO", "Ya hay una cuenta con ese email");
        }
        if (detalle.contains("negocio_slug_key")) {
            return problema(HttpStatus.CONFLICT, "LINK_EN_USO", "Ese link ya está en uso");
        }
        if (detalle.contains("cliente_negocio_id_telefono_key")) {
            return problema(HttpStatus.CONFLICT, "TELEFONO_EN_USO", "Ya hay un cliente con ese teléfono");
        }
        log.warn("Violación de integridad: {}", detalle.lines().findFirst().orElse(""));
        return problema(HttpStatus.CONFLICT, "CONFLICTO", "El cambio choca con datos existentes");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail concurrencia() {
        return problema(HttpStatus.CONFLICT, "CAMBIO_SIMULTANEO",
                "Otra persona modificó esto recién. Actualizá y probá de nuevo");
    }

    /** Dos INSERT simultáneos sobre el mismo hueco pueden resolverse como deadlock en Postgres. */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ProblemDetail deadlock() { return horarioOcupado(); }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        log.error("Error inesperado", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR", "Algo salió mal. Probá de nuevo");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders h, HttpStatusCode s, WebRequest r) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", "Revisá los datos marcados");
        p.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(p);
    }

    private static ProblemDetail horarioOcupado() {
        return problema(HttpStatus.CONFLICT, "HORARIO_OCUPADO", "Ese horario se acaba de ocupar");
    }

    private static ProblemDetail problema(HttpStatus estado, String codigo, String mensaje) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(estado, mensaje);
        p.setProperty("codigo", codigo);
        return p;
    }
}
