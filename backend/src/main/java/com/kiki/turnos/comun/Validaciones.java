package com.kiki.turnos.comun;

/** Expresiones compartidas por los DTOs. */
public final class Validaciones {
    public static final String E164 = "^\\+[1-9][0-9]{7,14}$";
    public static final String E164_MENSAJE = "Usá el formato internacional, por ejemplo +5491122334455";
    public static final String SLUG = "^[a-z0-9]+(-[a-z0-9]+)*$";
    public static final String COLOR = "^#[0-9A-Fa-f]{6}$";

    private Validaciones() {}
}
