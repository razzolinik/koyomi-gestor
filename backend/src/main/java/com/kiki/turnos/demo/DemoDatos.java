package com.kiki.turnos.demo;

import com.kiki.turnos.cliente.*;
import com.kiki.turnos.comun.Tokens;
import com.kiki.turnos.cuenta.*;
import com.kiki.turnos.cuenta.CuentaDtos.RegistroRequest;
import com.kiki.turnos.equipo.*;
import com.kiki.turnos.espera.ListaEspera;
import com.kiki.turnos.espera.ListaEsperaRepository;
import com.kiki.turnos.negocio.*;
import com.kiki.turnos.panel.NotaEquipo;
import com.kiki.turnos.panel.NotaEquipoRepository;
import com.kiki.turnos.seguridad.Rol;
import com.kiki.turnos.turno.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/**
 * Veterinaria ficticia para la demo. Todos los datos son inventados. Cada día completa la
 * agenda para que la demo siempre tenga algo que mostrar.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
class DemoDatos implements ApplicationRunner {
    static final String SLUG = "vete-san-roque";
    private static final String PASSWORD = "demo-turnos-2026";
    private static final String[][] CLIENTES = {
            {"Ana Molina", "Pancho", "Perro"}, {"Bruno Sosa", "Mishi", "Gato"}, {"Carla Vega", "Luna", "Perro"},
            {"Diego Paz", "Toto", "Perro"}, {"Elena Ibáñez", "Nube", "Gato"}, {"Facundo Lima", "Coco", "Ave"},
            {"Gabi Núñez", "Simba", "Gato"}, {"Hugo Campos", "Olivia", "Perro"}, {"Inés Duarte", "Milo", "Perro"},
            {"Juan Acosta", "Frida", "Gato"}, {"Lola Medina", "Tambor", "Conejo"}, {"Mateo Godoy", "Uma", "Perro"}};

    private final CuentaService cuentas;
    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;
    private final ServicioRepository servicios;
    private final ProfesionalRepository profesionales;
    private final ProfesionalServicioRepository relaciones;
    private final HorarioRepository horarios;
    private final ClienteRepository clientes;
    private final AtendidoRepository atendidos;
    private final TurnoRepository turnos;
    private final ListaEsperaRepository espera;
    private final NotaEquipoRepository notas;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;
    private final Clock reloj;

    @Override
    public void run(ApplicationArguments args) {
        tx.executeWithoutResult(s -> {
            if (!negocios.existsBySlug(SLUG)) crear();
        });
        completarAgenda();
    }

    @Scheduled(cron = "0 5 3 * * *")
    void completarAgenda() { tx.executeWithoutResult(s -> negocios.findBySlug(SLUG).ifPresent(this::turnosQueFaltan)); }

    private void crear() {
        var admin = cuentas.registrar(new RegistroRequest("Kiki (demo)", "demo@vetesanroque.example", PASSWORD,
                "Veterinaria San Roque", "veterinaria", "+5491155550100", "America/Argentina/Buenos_Aires", SLUG));
        var n = negocios.findById(admin.getNegocioId()).orElseThrow();
        n.setReservaOnline(true);
        n.setRecordatoriosActivos(true);
        n.setRecordatorio2h(true);
        n.setConfigurado(true);

        var lista = servicios.findByNegocioIdOrderById(n.getId());
        String[] precios = {"18000", "12000", "25000"};
        for (int i = 0; i < lista.size(); i++) lista.get(i).setPrecio(new BigDecimal(precios[i]));
        var banio = lista.get(2);
        banio.setPideSenia(true);
        banio.setSeniaTipo(Servicio.SeniaTipo.PORCENTAJE);
        banio.setSeniaValor(new BigDecimal("30"));

        var recepcion = usuario(n, "Rocío (recepción)", "recepcion@vetesanroque.example", Rol.RECEPCION);
        var usuarioVet = usuario(n, "Dra. Paula Ríos", "paula@vetesanroque.example", Rol.PROFESIONAL);
        profesional(n, "Dra. Paula Ríos", "#4E6B57", usuarioVet.getId(), lista.subList(0, 2));
        profesional(n, "Dr. Iván Costa", "#2F5D86", null, lista.subList(0, 2));
        profesional(n, "Sol (peluquería)", "#85601E", null, lista.subList(2, 3));
        for (int dia = 1; dia <= 6; dia++) {
            horario(n, dia, 9, 13);
            if (dia < 6) horario(n, dia, 15, 19);
        }

        var ahora = OffsetDateTime.now(reloj);
        for (int i = 0; i < CLIENTES.length; i++) {
            var c = new Cliente();
            c.setNegocioId(n.getId());
            c.setNombre(CLIENTES[i][0]);
            c.setTelefono("+54911555501%02d".formatted(i + 1));
            c.setAceptaWhatsapp(i % 3 != 2);
            c.setCreadoEn(ahora);
            clientes.save(c);
            var a = new Atendido();
            a.setNegocioId(n.getId());
            a.setCliente(c);
            a.setNombre(CLIENTES[i][1]);
            Map<String, Object> campos = new HashMap<>(Map.of("especie", CLIENTES[i][2]));
            if (i % 4 == 0) campos.put("proximaVacuna", LocalDate.now(reloj).plusDays(5 + i * 3L).toString());
            a.setCampos(campos);
            atendidos.save(a);
        }
        var todos = clientes.findByNegocioIdOrderByNombre(n.getId(), org.springframework.data.domain.Pageable.unpaged());
        for (int i = 0; i < 2; i++) {
            var e = new ListaEspera();
            e.setNegocioId(n.getId());
            e.setCliente(todos.get(i + 4));
            e.setServicio(lista.get(i));
            e.setDias(i == 0 ? List.of() : List.of(1, 2, 3, 4, 5));
            e.setNotas(i == 0 ? "Cualquier día, avisar por WhatsApp" : "Solo a la mañana");
            if (i == 1) e.setHasta(LocalTime.of(13, 0));
            e.setCreadoEn(ahora);
            espera.save(e);
        }
        var nota = new NotaEquipo();
        nota.setNegocioId(n.getId());
        nota.setUsuarioId(recepcion.getId());
        nota.setTexto("Llegó el pedido de vacunas, está en la heladera chica.");
        nota.setCreadoEn(ahora);
        notas.save(nota);
        log.info("Demo creada: {} / {}", admin.getEmail(), PASSWORD);
    }

    /** Llena los días que todavía no tienen turnos, de un mes atrás a dos semanas adelante. */
    private void turnosQueFaltan(Negocio n) {
        var zona = n.zona();
        var hoy = LocalDate.ofInstant(reloj.instant(), zona);
        var ahora = OffsetDateTime.now(reloj);
        var rel = relaciones.findByNegocioId(n.getId());
        var equipo = profesionales.findByNegocioIdOrderById(n.getId()).stream().filter(Profesional::isActivo).toList();
        var gente = clientes.findByNegocioIdOrderByNombre(n.getId(), org.springframework.data.domain.Pageable.unpaged());
        if (equipo.isEmpty() || gente.isEmpty()) return;
        for (var dia = hoy.minusDays(30); !dia.isAfter(hoy.plusDays(14)); dia = dia.plusDays(1)) {
            var desde = dia.atStartOfDay(zona).toOffsetDateTime();
            var hasta = dia.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
            if (!turnos.agenda(n.getId(), desde, hasta).isEmpty()) continue;
            var azar = new Random(dia.toEpochDay());
            for (var p : equipo) {
                var hace = rel.stream().filter(r -> r.getProfesionalId().equals(p.getId()))
                        .map(ProfesionalServicio::getServicioId).toList();
                if (hace.isEmpty()) continue;
                int duracionMax = servicios.findAllById(hace).stream().mapToInt(Servicio::getDuracionMin).max().orElse(30);
                var huecos = new AgendaLibre(n, p, dia, duracionMax, zona);
                for (var inicio : huecos.inicios()) {
                    if (azar.nextInt(100) < (dia.isAfter(hoy.plusDays(3)) ? 70 : 42)) continue;
                    crearTurno(n, p, servicios.findById(hace.get(azar.nextInt(hace.size()))).orElseThrow(),
                            gente.get(azar.nextInt(gente.size())), inicio, ahora, azar);
                }
            }
        }
    }

    private void crearTurno(Negocio n, Profesional p, Servicio s, Cliente c, OffsetDateTime inicio,
                            OffsetDateTime ahora, Random azar) {
        var t = new Turno();
        t.setNegocioId(n.getId());
        t.setProfesional(p);
        t.setServicio(s);
        t.setCliente(c);
        t.setAtendido(atendidos.findByNegocioIdAndClienteIdInAndActivoTrueOrderByNombre(n.getId(), List.of(c.getId()))
                .stream().findFirst().orElse(null));
        t.setInicio(inicio);
        t.setFin(inicio.plusMinutes(s.getDuracionMin()));
        t.setOrigen(azar.nextInt(3) == 0 ? Turno.Origen.PUBLICO : Turno.Origen.RECEPCION);
        t.setTokenPublico(Tokens.nuevo());
        t.setCreadoEn(inicio.minusDays(3));
        t.confirmar();
        int suerte = azar.nextInt(100);
        if (t.getFin().isBefore(ahora)) {
            if (suerte < 8) t.marcarAusente();
            else if (suerte < 18) t.cancelar(inicio.minusHours(20));
            else {
                t.llego(inicio.minusMinutes(azar.nextInt(10)));
                t.atender();
            }
        } else if (inicio.minusMinutes(15).isBefore(ahora)) {
            t.llego(ahora.minusMinutes(4));
        } else if (suerte < 6) {
            t.cancelar(ahora);
        }
        turnos.save(t);
    }

    /** Horarios posibles de un día, según las franjas del local. */
    private final class AgendaLibre {
        private final List<OffsetDateTime> inicios = new ArrayList<>();

        AgendaLibre(Negocio n, Profesional p, LocalDate dia, int paso, ZoneId zona) {
            for (var h : horarios.findByNegocioIdOrderByDiaSemanaAscDesdeAsc(n.getId())) {
                if (h.getProfesionalId() != null || h.getDiaSemana() != dia.getDayOfWeek().getValue()) continue;
                for (var i = h.getDesde(); !i.plusMinutes(paso).isAfter(h.getHasta()); i = i.plusMinutes(paso)) {
                    inicios.add(dia.atTime(i).atZone(zona).toOffsetDateTime());
                }
            }
        }

        List<OffsetDateTime> inicios() { return inicios; }
    }

    private Usuario usuario(Negocio n, String nombre, String email, Rol rol) {
        var u = new Usuario();
        u.setNegocioId(n.getId());
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(PASSWORD));
        u.setRol(rol);
        u.setCreadoEn(OffsetDateTime.now(reloj));
        return usuarios.save(u);
    }

    private void profesional(Negocio n, String nombre, String color, Long usuarioId, List<Servicio> hace) {
        var p = new Profesional();
        p.setNegocioId(n.getId());
        p.setNombre(nombre);
        p.setColor(color);
        p.setUsuarioId(usuarioId);
        profesionales.save(p);
        for (var s : hace) {
            var r = new ProfesionalServicio();
            r.setNegocioId(n.getId());
            r.setProfesionalId(p.getId());
            r.setServicioId(s.getId());
            relaciones.save(r);
        }
    }

    private void horario(Negocio n, int dia, int desde, int hasta) {
        var h = new Horario();
        h.setNegocioId(n.getId());
        h.setDiaSemana(dia);
        h.setDesde(LocalTime.of(desde, 0));
        h.setHasta(LocalTime.of(hasta, 0));
        horarios.save(h);
    }
}
