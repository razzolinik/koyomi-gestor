package com.kiki.turnos.negocio;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;

@Entity
@Table(name = "negocio")
@Getter
@Setter
@NoArgsConstructor
public class Negocio {
    public enum Politica { FIJA, DURACION }
    public enum Canal { WHATSAPP, TELEGRAM }
    public enum Acento { TERRACOTA, AZUL, PETROLEO, GRAFITO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String rubro;
    private String telefono;
    private String zonaHoraria;
    private String slug;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> vocabulario = new HashMap<>();
    @JdbcTypeCode(SqlTypes.JSON)
    private List<CampoDef> campos = new ArrayList<>();
    private boolean usaAtendido;
    @Enumerated(EnumType.STRING)
    private Acento acento = Acento.TERRACOTA;
    private boolean reservaOnline;
    @Enumerated(EnumType.STRING)
    private Politica politicaDisponibilidad = Politica.DURACION;
    private int intervaloMin = 30;
    private int anticipacionMinHoras = 2;
    private int anticipacionMaxDias = 60;
    private boolean recordatoriosActivos;
    @Column(name = "recordatorio_24h")
    private boolean recordatorio24h = true;
    @Column(name = "recordatorio_2h")
    private boolean recordatorio2h;
    @Enumerated(EnumType.STRING)
    private Canal canal = Canal.WHATSAPP;
    private boolean googleCalendar;
    private int seniaVenceMin = 30;
    private int seniaHorasDevolucion = 24;
    private boolean configurado;
    private OffsetDateTime creadoEn;

    public ZoneId zona() { return ZoneId.of(zonaHoraria); }
}
