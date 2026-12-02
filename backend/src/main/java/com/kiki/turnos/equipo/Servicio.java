package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.EntidadNegocio;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "servicio")
@Getter
@Setter
@NoArgsConstructor
public class Servicio extends EntidadNegocio {
    public enum SeniaTipo { FIJO, PORCENTAJE }

    private String nombre;
    private int duracionMin;
    private int margenMin;
    private BigDecimal precio;
    private boolean pideSenia;
    @Enumerated(EnumType.STRING)
    private SeniaTipo seniaTipo;
    private BigDecimal seniaValor;
    private boolean reservableOnline = true;
    private boolean activo = true;

    /** El monto sale siempre de acá, nunca de lo que manda el navegador. */
    public BigDecimal montoSenia() {
        if (!pideSenia) return BigDecimal.ZERO;
        if (seniaTipo == SeniaTipo.FIJO) return seniaValor.setScale(2, RoundingMode.HALF_UP);
        return precio.multiply(seniaValor).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
