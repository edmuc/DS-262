package mundo;

import juego.LogicaJuego;

public class Ciudad {

    // Identificador numérico único de la ciudad en el tablero y en la matriz de adyacencia
    private int[][] matriz;
    private Ciudad[] tablero;
    private final int id;
    private final String nombre;
    private final String color;
    // Un contador por color, en el orden de LogicaJuego.COLORES
    private final int[] cubos = new int[LogicaJuego.COLORES.length];
    private boolean tieneCentroDeInvestigacion;

    private final Personaje[] personajes;
    private int numPersonajes;

    /**
     * Inicializa una ciudad con su identificador alfabético, nombre y color.
     */
    public Ciudad(int id, String nombre, String color) {
        this.id = id;
        this.nombre = nombre;
        this.color = color;
        this.tieneCentroDeInvestigacion = false;
        this.personajes = new Personaje[7];
        this.numPersonajes = 0;
    }

    /**
     * Retorna el identificador numérico de la ciudad (0 a 47).
     */
    public void establecerMapa(int[][] matriz, Ciudad[] tablero) {
        this.matriz = matriz;
        this.tablero = tablero;
    }

    public int obtenerId() {
        return id;
    }

    public String obtenerNombre() {
        return nombre;
    }

    public String obtenerColor() {
        return color;
    }

    /** Total de cubos de todos los colores. */
    public int obtenerCubosDeInfeccion() {
        int total = 0;
        for (int cantidad : cubos) {
            total += cantidad;
        }
        return total;
    }

    public int obtenerCubos(int color) {
        return cubos[color];
    }

    /**
     * Agrega 1 cubo del color dado. Si ya tiene 3 de ese color, retorna true para detonar un brote.
     */
    public boolean agregarCubo(int color) {
        if (cubos[color] < 3) {
            cubos[color]++;
            return false;
        }
        return true;
    }

    public void quitarCubo(int color) {
        if (cubos[color] > 0) {
            cubos[color]--;
        }
    }

    public boolean tenerCentroDeInvestigacion() {
        return tieneCentroDeInvestigacion;
    }

    public void construirCentroDeInvestigacion() {
        this.tieneCentroDeInvestigacion = true;
    }

    public void removerCentroDeInvestigacion() {
        this.tieneCentroDeInvestigacion = false;
    }

    /**
     * Consulta la fila de esta ciudad en la matriz de adyacencia y retorna
     * las ciudades conectadas (celdas con valor 1).
     */
    public Ciudad[] obtenerVecinos() {
        if (matriz == null || tablero == null) {
            return new Ciudad[0];
        }

        int[] fila = matriz[this.id];
        int totalVecinos = 0;
        for (int j = 0; j < fila.length; j++) {
            if (fila[j] == 1) {
                totalVecinos++;
            }
        }

        Ciudad[] resultado = new Ciudad[totalVecinos];
        int idx = 0;
        for (int j = 0; j < fila.length; j++) {
            if (fila[j] == 1) {
                resultado[idx++] = tablero[j];
            }
        }
        return resultado;
    }

    /**
     * Verifica si existe conexión directa con la ciudad indicada consultando
     * si su intersección en la matriz de adyacencia vale 1.
     */
    public boolean esVecino(Ciudad ciudad) {
        if (ciudad == null) {
            return false;
        }
        if (matriz == null) {
            return false;
        }
        return matriz[this.id][ciudad.obtenerId()] == 1;
    }

    public void agregarPersonaje(Personaje personaje) {
        if (personaje != null && numPersonajes < personajes.length) {
            personajes[numPersonajes++] = personaje;
        }
    }

    public void removerPersonaje(Personaje personaje) {
        for (int i = 0; i < numPersonajes; i++) {
            if (personajes[i] == personaje) {
                for (int j = i; j < numPersonajes - 1; j++) {
                    personajes[j] = personajes[j + 1];
                }
                personajes[--numPersonajes] = null;
                return;
            }
        }
    }

    public Personaje[] obtenerPersonajes() {
        Personaje[] resultado = new Personaje[numPersonajes];
        for (int i = 0; i < numPersonajes; i++) {
            resultado[i] = personajes[i];
        }
        return resultado;
    }
}