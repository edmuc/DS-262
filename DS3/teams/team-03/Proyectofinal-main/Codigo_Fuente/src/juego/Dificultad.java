package juego;

/** La preparación cambia el número de epidemias, no las reglas del turno. */
public enum Dificultad {
    INTRODUCTORIA("Introductoria", 4), ESTANDAR("Estándar", 5), HEROICA("Heroica", 6);

    private final String nombre;
    private final int epidemias;

    Dificultad(String nombre, int epidemias) {
        this.nombre = nombre;
        this.epidemias = epidemias;
    }

    public String obtenerNombre() { return nombre; }
    public int obtenerEpidemias() { return epidemias; }

    public static Dificultad desdeEpidemias(int cantidad) {
        for (Dificultad dificultad : values()) {
            if (dificultad.epidemias == cantidad) return dificultad;
        }
        throw new IllegalArgumentException("La dificultad debe usar 4, 5 o 6 epidemias.");
    }
}
