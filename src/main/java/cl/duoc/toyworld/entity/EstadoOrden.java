package cl.duoc.toyworld.entity;

/** Toda orden nace PENDIENTE y pasa a PAGADA o RECHAZADA según el resultado del pago. */
public enum EstadoOrden {
    PENDIENTE,
    PAGADA,
    RECHAZADA;

    /** Acepta "pagada", "PAGADA", " Pagada "... Devuelve null si no corresponde a ningún estado. */
    public static EstadoOrden desde(String texto) {
        if (texto == null) return null;
        for (EstadoOrden e : values()) {
            if (e.name().equalsIgnoreCase(texto.trim())) return e;
        }
        return null;
    }

    /** El frontend usa los estados en minúscula: "pagada", "rechazada", "pendiente". */
    public String json() {
        return name().toLowerCase();
    }
}
