package com.kiki.turnos.cliente;

import com.kiki.turnos.cliente.ClienteDtos.*;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.negocio.*;
import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPCION')")
public class ClienteService {
    private final ClienteRepository clientes;
    private final AtendidoRepository atendidos;
    private final NegocioRepository negocios;
    private final CamposExtraValidador campos;
    private final Sesion sesion;
    private final Clock reloj;

    /** Nombre, teléfono o nombre de la mascota. Sin texto, los primeros por orden alfabético. */
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<ClienteResponse> buscar(String q, int pagina) {
        Long negocioId = sesion.negocioId();
        var pedido = PageRequest.of(Math.max(0, pagina), 30);
        List<Cliente> encontrados;
        if (q == null || q.isBlank()) {
            encontrados = clientes.findByNegocioIdOrderByNombre(negocioId, pedido);
        } else {
            String texto = q.strip().toLowerCase();
            String patron = "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            String digitos = texto.replaceAll("\\D", "");
            encontrados = clientes.buscar(negocioId, patron, digitos.length() < 3 ? null : "%" + digitos + "%", pedido);
        }
        var ids = encontrados.stream().map(Cliente::getId).toList();
        var porCliente = atendidos.findByNegocioIdAndClienteIdInAndActivoTrueOrderByNombre(negocioId, ids).stream()
                .collect(Collectors.groupingBy(a -> a.getCliente().getId()));
        return encontrados.stream()
                .map(c -> ClienteResponse.de(c, porCliente.getOrDefault(c.getId(), List.of()))).toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public ClienteResponse ver(Long id) { return respuesta(cliente(id)); }

    @Transactional
    public ClienteResponse crear(ClienteRequest r) { return respuesta(alta(r)); }

    /** Para dar de alta un cliente en la misma transacción que su primer turno. */
    @Transactional
    public Cliente alta(ClienteRequest r) {
        var c = new Cliente();
        c.setNegocioId(sesion.negocioId());
        c.setCreadoEn(OffsetDateTime.now(reloj));
        aplicar(c, r);
        return clientes.saveAndFlush(c);
    }

    @Transactional
    public ClienteResponse editar(Long id, ClienteRequest r) {
        var c = cliente(id);
        aplicar(c, r);
        return respuesta(clientes.saveAndFlush(c));
    }

    @Transactional
    public AtendidoResponse crearAtendido(Long clienteId, AtendidoRequest r) {
        return AtendidoResponse.de(altaAtendido(cliente(clienteId), r));
    }

    @Transactional
    public Atendido altaAtendido(Cliente c, AtendidoRequest r) {
        var a = new Atendido();
        a.setNegocioId(c.getNegocioId());
        a.setCliente(c);
        a.setNombre(r.nombre().strip());
        a.setCampos(campos.validar(negocio(), CampoDef.Destino.ATENDIDO, r.campos()));
        return atendidos.save(a);
    }

    @Transactional
    public AtendidoResponse editarAtendido(Long id, AtendidoRequest r) {
        var a = atendido(id);
        a.setNombre(r.nombre().strip());
        a.setCampos(campos.validar(negocio(), CampoDef.Destino.ATENDIDO, r.campos()));
        return AtendidoResponse.de(a);
    }

    /** No se borra: queda en los turnos viejos, pero deja de ofrecerse. */
    @Transactional
    public void archivarAtendido(Long id) { atendido(id).setActivo(false); }

    private void aplicar(Cliente c, ClienteRequest r) {
        c.setNombre(r.nombre().strip());
        c.setTelefono(r.telefono());
        c.setEmail(r.email() == null || r.email().isBlank() ? null : r.email().strip());
        c.setAceptaWhatsapp(r.aceptaWhatsapp());
        c.setCampos(campos.validar(negocio(), CampoDef.Destino.CLIENTE, r.campos()));
        c.setNotas(r.notas());
    }

    private Negocio negocio() { return negocios.findById(sesion.negocioId()).orElseThrow(); }

    private Cliente cliente(Long id) {
        return clientes.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("El cliente no existe"));
    }

    private Atendido atendido(Long id) {
        return atendidos.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("No existe"));
    }

    private ClienteResponse respuesta(Cliente c) {
        return ClienteResponse.de(c, atendidos.findByNegocioIdAndClienteIdInAndActivoTrueOrderByNombre(
                c.getNegocioId(), List.of(c.getId())));
    }
}
