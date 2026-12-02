package com.kiki.turnos.pago;

import com.kiki.turnos.comun.EntidadNegocio;
import com.kiki.turnos.turno.Turno;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "pago")
@Getter
@Setter
@NoArgsConstructor
public class Pago extends EntidadNegocio {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_id")
    private Turno turno;
    private BigDecimal monto;
    @Enumerated(EnumType.STRING)
    private EstadoSenia estado = EstadoSenia.PENDIENTE;
    @Enumerated(EnumType.STRING)
    private MedioPago medio;
    private String referencia;
    private String linkPago;
    private String mpPagoId;
    private OffsetDateTime venceEn;
    private OffsetDateTime pagadoEn;
    private OffsetDateTime devueltoEn;
    private OffsetDateTime creadoEn;

    public boolean vigente() { return estado == EstadoSenia.PENDIENTE || estado == EstadoSenia.PAGADA; }
}
