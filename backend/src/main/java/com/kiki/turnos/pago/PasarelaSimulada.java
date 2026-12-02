package com.kiki.turnos.pago;

import com.kiki.turnos.comun.AppPropiedades;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Para desarrollo y demo: nadie paga nada. Se niega a arrancar en producción. */
@Component
@ConditionalOnProperty(name = "app.pagos.proveedor", havingValue = "simulado")
public class PasarelaSimulada implements PasarelaPago {
    private final AppPropiedades app;
    private final Map<String, PagoExterno> aprobados = new ConcurrentHashMap<>();

    PasarelaSimulada(AppPropiedades app, Environment env) {
        if (env.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("PAGOS_PROVEEDOR=simulado no se puede usar en producción");
        }
        this.app = app;
    }

    @Override
    public String crearLink(PedidoLink p) { return app.frontUrl() + "/pago-simulado/" + p.referencia(); }

    public String aprobar(String referencia, BigDecimal monto) {
        var pago = new PagoExterno("sim-" + referencia, referencia, true, monto, "ARS");
        aprobados.put(pago.id(), pago);
        return pago.id();
    }

    @Override
    public PagoExterno consultar(String id) { return aprobados.get(id); }

    @Override
    public void devolver(String id) { aprobados.remove(id); }
}
