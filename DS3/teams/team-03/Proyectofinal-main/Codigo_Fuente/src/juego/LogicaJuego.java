package juego;

import datosObjetos.Ciudades;
import java.util.Locale;
import datosObjetos.Roles;
import estructurasDatos.SinglyLinkedListQueue;
import estructurasDatos.TablaHash;
import juego.mazo.MazoAuxiliarEvento;
import juego.mazo.MazoInfeccion;
import juego.mazo.MazoJugador;
import mundo.Ciudad;
import mundo.Personaje;
import mundo.cartas.Carta;
import mundo.cartas.CartaEvento;
import mundo.cartas.CartaInfeccion;
import mundo.roles.Rol;

public class LogicaJuego {

    static final int MIN_JUGADORES = 2;
    static final int MAX_JUGADORES = 3;
    static final String RANGO_JUGADORES = MIN_JUGADORES + " a " + MAX_JUGADORES;

    private final TablaHash<String, Ciudad> directorioCiudades;
    private final Personaje[] jugadores;
    private int indiceJugadorActual;

    private final MazoInfeccion mazoInfeccion;
    private final MazoJugador mazoJugador;
    private final MazoAuxiliarEvento mazoAuxiliarEvento;

    private static final int[] PISTA_INFECCION = {2, 2, 2, 3, 3, 4, 4};
    private int posicionTasa;
    private final Dificultad dificultad;
    private final Ciudad[] tablero;
    private boolean derrotaPorMazo;
    private final Ciudad atlanta;

    private static final int MAX_CENTROS = 6;
    private int centrosConstruidos;

    // Marcador de brotes: avanza una casilla por brote. Con MAX_BROTES los jugadores pierden.
    private static final int MAX_BROTES = 8;
    private int contadorBrotes;

    public static final String[] COLORES = {"Azul", "Amarillo", "Negro", "Rojo"};
    private final boolean[] curas;

    // Reserva de cubos por color. Si hace falta colocar uno y no queda, los jugadores pierden.
    public static final int CUBOS_POR_COLOR = 24;
    private final int[] reservaCubos = new int[COLORES.length];
    private final boolean[] erradicadas = new boolean[COLORES.length];
    private boolean derrotaPorCubos;
    private boolean nocheTranquila;
    private boolean victoriaAlcanzada;

    public LogicaJuego() {
        this(3);
    }

    static boolean cantidadJugadoresValida(int cantidad) {
        return cantidad >= MIN_JUGADORES && cantidad <= MAX_JUGADORES;
    }

    public LogicaJuego(int numJugadores) {
        this(numJugadores, Dificultad.INTRODUCTORIA);
    }

    public LogicaJuego(int numJugadores, Dificultad dificultad) {
        if (dificultad == null) throw new IllegalArgumentException("Falta la dificultad.");
        this.dificultad = dificultad;
        if (!cantidadJugadoresValida(numJugadores)) {
            throw new IllegalArgumentException("Cantidad de jugadores permitida: " + RANGO_JUGADORES + ".");
        }
        Rol[] rolesDisponibles = Roles.crearRoles();

        // Inicializa el arreglo maestro de ciudades ordenadas alfabéticamente y las indexa en la TablaHash
        this.tablero = Ciudades.crearCiudades();
        this.directorioCiudades = new TablaHash<>(67);
        for (Ciudad ciudad : tablero) {
            this.directorioCiudades.insertar(ciudad.obtenerNombre().trim().toLowerCase(Locale.ROOT), ciudad);
        }
        this.atlanta = buscarCiudad("Atlanta");
        this.centrosConstruidos = 0;
        registrarCentroDeInvestigacion(this.atlanta);

        this.curas = new boolean[COLORES.length];
        this.victoriaAlcanzada = false;
        this.mazoAuxiliarEvento = new MazoAuxiliarEvento();

        // Barajar roles y asignar sin repetición
        for (int i = rolesDisponibles.length - 1; i > 0; i--) {
            int aleatorio = (int) (Math.random() * (i + 1));
            Rol temp = rolesDisponibles[i];
            rolesDisponibles[i] = rolesDisponibles[aleatorio];
            rolesDisponibles[aleatorio] = temp;
        }

        this.jugadores = new Personaje[numJugadores];
        for (int i = 0; i < numJugadores; i++) {
            this.jugadores[i] = new Personaje(rolesDisponibles[i], atlanta);
            this.jugadores[i].establecerMazoAuxiliarEvento(this.mazoAuxiliarEvento);
            atlanta.agregarPersonaje(this.jugadores[i]);
            System.out.println("Jugador " + (i + 1) + " -> " + this.jugadores[i].obtenerNombre()
                    + ": " + this.jugadores[i].obtenerRol().obtenerDescripcion());
        }
        this.indiceJugadorActual = 0;

        for (int i = 0; i < COLORES.length; i++) {
            this.reservaCubos[i] = CUBOS_POR_COLOR;
        }
        this.mazoInfeccion = new MazoInfeccion(tablero);
        this.mazoInfeccion.prepararInfeccionInicial(this);

        this.mazoJugador = new MazoJugador();
        Carta[] mazoInicial = mazoJugador.crearMazoInicialSinEpidemias(tablero);
        mazoJugador.barajarArreglo(mazoInicial);
        int cartasUsadas = mazoJugador.repartirManosIniciales(mazoInicial, jugadores, mazoAuxiliarEvento);
        mazoJugador.ensamblarYConvertirAStack(mazoInicial, cartasUsadas, dificultad.obtenerEpidemias());

        this.posicionTasa = 0;
        this.contadorBrotes = 0;
        this.nocheTranquila = false;
    }

    // ==========================================
    // GESTIÓN DE CENTROS DE INVESTIGACIÓN (MÁX. 6)
    // ==========================================

    public boolean puedeConstruirCentro() {
        return centrosConstruidos < MAX_CENTROS;
    }

    public boolean registrarCentroDeInvestigacion(Ciudad ciudad) {
        if (ciudad == null || ciudad.tenerCentroDeInvestigacion() || !puedeConstruirCentro()) {
            return false;
        }
        ciudad.construirCentroDeInvestigacion();
        centrosConstruidos++;
        return true;
    }

    public boolean moverCentroDeInvestigacion(Ciudad origen, Ciudad destino) {
        if (origen == null || destino == null
                || !origen.tenerCentroDeInvestigacion()
                || destino.tenerCentroDeInvestigacion()) {
            return false;
        }
        origen.removerCentroDeInvestigacion();
        destino.construirCentroDeInvestigacion();
        return true;
    }

    public Ciudad[] obtenerCiudadesConCentro() {
        Ciudad[] resultado = new Ciudad[centrosConstruidos];
        int idx = 0;
        for (Ciudad c : tablero) {
            if (c.tenerCentroDeInvestigacion() && idx < resultado.length) {
                resultado[idx++] = c;
            }
        }
        return resultado;
    }

    public int obtenerMaximoCentros() {
        return MAX_CENTROS;
    }

    public int obtenerCentrosConstruidos() {
        return centrosConstruidos;
    }

    // ==========================================
    // MÉTODOS DE BÚSQUEDA, TRASLADO Y PROTECCIÓN
    // ==========================================

    public Ciudad buscarCiudad(String nombre) {
        if (nombre == null) {
            return null;
        }
        return directorioCiudades.buscar(nombre.trim().toLowerCase(Locale.ROOT));
    }

    public void cambiarUbicacion(Personaje personaje, Ciudad ciudadDestino) {
        Ciudad ciudadOrigen = personaje.obtenerCiudadActual();
        if (ciudadOrigen != null) {
            ciudadOrigen.removerPersonaje(personaje);
        }
        personaje.establecerCiudadActual(ciudadDestino);
        ciudadDestino.agregarPersonaje(personaje);
        System.out.println(personaje.obtenerNombre() + " se ha movido a " + ciudadDestino.obtenerNombre());

        personaje.obtenerRol().alEntrarACiudad(personaje, ciudadDestino, this);
    }

    public boolean estaProtegidaDeInfeccion(Ciudad ciudad, int color) {
        for (Personaje p : jugadores) {
            if (p.obtenerRol().protegeCiudad(p, ciudad, color, this)) {
                return true;
            }
        }
        return false;
    }

    // ==========================================
    // GESTIÓN DE CURAS Y CONDICIÓN DE VICTORIA
    // ==========================================

    public int indiceColor(String color) {
        if (color == null) return -1;
        for (int i = 0; i < COLORES.length; i++) {
            if (COLORES[i].equalsIgnoreCase(color.trim())) {
                return i;
            }
        }
        return -1;
    }

    public boolean estaCurada(int indice) {
        return indice >= 0 && indice < curas.length && curas[indice];
    }

    public void registrarCura(int indice) {
        if (indice >= 0 && indice < curas.length) {
            curas[indice] = true;
            for (Personaje p : jugadores) {
                p.obtenerRol().alDescubrirCura(p, this);
            }
            verificarErradicacion(indice);
            verificarVictoria();
        }
    }

    private void verificarVictoria() {
        for (boolean curada : curas) {
            if (!curada) {
                return;
            }
        }
        victoriaAlcanzada = true;
        System.out.println("\n==========================================");
        System.out.println("¡¡¡ VICTORIA !!! SE HAN DESCUBIERTO LAS 4 CURAS.");
        System.out.println("==========================================");
    }

    public boolean hayVictoria() {
        return victoriaAlcanzada;
    }

    // ==========================================
    // CUBOS POR COLOR Y ERRADICACIÓN
    // ==========================================

    /**
     * Pasa un cubo de la reserva a la ciudad. Retorna true si la ciudad ya tenía 3 de ese color (brote).
     */
    public boolean colocarCubo(Ciudad ciudad, int color) {
        if (hayDerrota() || hayVictoria() || erradicadas[color]) return false;
        if (ciudad.obtenerCubos(color) >= 3) {
            return true;
        }
        if (reservaCubos[color] == 0) {
            derrotaPorCubos = true;
            System.out.println("No quedan cubos de color " + COLORES[color] + " en la reserva.");
            return false;
        }
        reservaCubos[color]--;
        ciudad.agregarCubo(color);
        return false;
    }

    /** Devuelve a la reserva hasta 'cantidad' cubos de la ciudad y retorna cuántos retiró. */
    public int retirarCubos(Ciudad ciudad, int color, int cantidad) {
        int retirados = 0;
        while (retirados < cantidad && ciudad.obtenerCubos(color) > 0) {
            ciudad.quitarCubo(color);
            reservaCubos[color]++;
            retirados++;
        }
        verificarErradicacion(color);
        return retirados;
    }

    private void verificarErradicacion(int color) {
        if (curas[color] && !erradicadas[color] && reservaCubos[color] == CUBOS_POR_COLOR) {
            erradicadas[color] = true;
            System.out.println("¡La enfermedad " + COLORES[color] + " ha sido ERRADICADA!");
        }
    }

    public boolean estaErradicada(int color) {
        return erradicadas[color];
    }

    public int obtenerReservaCubos(int color) {
        return reservaCubos[color];
    }

    public boolean hayDerrotaPorCubos() {
        return derrotaPorCubos;
    }

    public boolean hayDerrota() {
        return hayDerrotaPorBrotes() || hayDerrotaPorCubos() || derrotaPorMazo;
    }

    // ==========================================
    // DINÁMICA DEL TURNO, INFECCIÓN Y BROTES
    // ==========================================

    public void activarNocheTranquila() {
        this.nocheTranquila = true;
    }

    public void ejecutarInfeccionAutomatica() {
        if (hayDerrota() || hayVictoria()) return;
        System.out.println("\n--- FASE DE INFECCIÓN AUTOMÁTICA ---");
        if (nocheTranquila) {
            System.out.println("--- FASE SALTADA POR NOCHE TRANQUILA ---");
            nocheTranquila = false;
            return;
        }

        for (int i = 0; i < obtenerTasaInfeccion(); i++) {
            CartaInfeccion robada = this.mazoInfeccion.robarCarta();
            if (robada != null) {
                infectarCiudad(robada.obtenerCiudad(), 1);
                if (hayDerrota()) {
                    return;
                }
            }
        }
    }

    public void infectarCiudad(Ciudad ciudad, int cantidad) {
        if (hayDerrota() || hayVictoria() || cantidad <= 0) return;
        int color = indiceColor(ciudad.obtenerColor());
        if (erradicadas[color]) {
            System.out.println("La enfermedad " + COLORES[color] + " está erradicada: "
                    + ciudad.obtenerNombre() + " no recibe cubos.");
            return;
        }
        if (estaProtegidaDeInfeccion(ciudad, color)) {
            System.out.println("[Protección Activa] " + ciudad.obtenerNombre()
                    + " está protegida y no recibe cubos de infección.");
            return;
        }

        for (int i = 0; i < cantidad; i++) {
            boolean hayBrote = colocarCubo(ciudad, color);
            if (derrotaPorCubos) {
                return;
            }
            if (hayBrote) {
                resolverBrotes(ciudad, color);
                return;
            }
        }
        System.out.println("¡Infección! " + ciudad.obtenerNombre()
                + " ahora tiene " + ciudad.obtenerCubos(color) + " cubo(s) " + COLORES[color] + ".");
    }

    private void resolverBrotes(Ciudad ciudadInicial, int color) {
        SinglyLinkedListQueue<Ciudad> colaBrotes = new SinglyLinkedListQueue<>();
        // Arreglo booleano indexado por el ID de cada ciudad para evitar brotes repetidos en cadena
        boolean[] yaExplotaron = new boolean[tablero.length];

        colaBrotes.enqueue(ciudadInicial);
        yaExplotaron[ciudadInicial.obtenerId()] = true;

        while (!colaBrotes.estaVacia() && !hayDerrota()) {
            Ciudad ciudad = colaBrotes.dequeue();
            contadorBrotes++;
            System.out.println("\n*** ¡BROTE en " + ciudad.obtenerNombre() + "! ***");
            imprimirMarcadorBrotes();
            if (hayDerrotaPorBrotes()) return;

            for (Ciudad vecina : ciudad.obtenerVecinos()) {
                if (yaExplotaron[vecina.obtenerId()]) {
                    continue;
                }

                if (estaProtegidaDeInfeccion(vecina, color)) {
                    System.out.println("   [Protección Activa] " + vecina.obtenerNombre()
                            + " no recibe cubos del brote.");
                    continue;
                }

                boolean vecinaExplota = colocarCubo(vecina, color);
                if (derrotaPorCubos) {
                    return;
                }
                if (vecinaExplota) {
                    System.out.println("   " + vecina.obtenerNombre()
                            + " ya tenía 3 cubos de ese color: ¡reacción en cadena!");
                    colaBrotes.enqueue(vecina);
                    yaExplotaron[vecina.obtenerId()] = true;
                } else {
                    System.out.println("   " + vecina.obtenerNombre() + " recibe 1 cubo " + COLORES[color]
                            + " (ahora tiene " + vecina.obtenerCubos(color) + ").");
                }
            }
        }
    }

    public boolean hayDerrotaPorBrotes() {
        return contadorBrotes >= MAX_BROTES;
    }

    public int obtenerContadorBrotes() {
        return contadorBrotes;
    }

    public int obtenerMaximoBrotes() {
        return MAX_BROTES;
    }

    public void imprimirMarcadorBrotes() {
        StringBuilder marcador = new StringBuilder("Marcador de brotes:  ");
        int casillaActual = Math.min(contadorBrotes, MAX_BROTES);

        for (int i = 0; i <= MAX_BROTES; i++) {
            if (i == casillaActual) {
                marcador.append("[").append(i).append("]");
            } else {
                marcador.append(" ").append(i).append(" ");
            }
        }
        marcador.append(" (").append(MAX_BROTES).append(" = derrota)");

        System.out.println(marcador);
    }

    public boolean dinamicaTurno() {
        Personaje jugadorActual = jugadores[indiceJugadorActual];
        InterfazJuego.estadoTurno(indiceJugadorActual, 0);
        System.out.println("\n==========================================");
        System.out.println("TURNO DE: " + jugadorActual.obtenerNombre());
        System.out.println("==========================================");
        imprimirMarcadorBrotes();

        jugadorActual.ejecutarAccion(this);
        InterfazJuego.accionesRestantes(0);
        if (victoriaAlcanzada) {
            return false;
        }

        if (hayDerrota()) return false;
        System.out.println("\n--- Robando 2 cartas del mazo de jugador ---");
        if (mazoJugador.obtenerTamano() < 2) {
            derrotaPorMazo = true;
            System.out.println("¡¡¡ DERROTA !!! NO QUEDAN DOS CARTAS EN EL MAZO DE JUGADOR.");
            return false;
        }
        for (int i = 0; i < 2; i++) {
            Carta robada = mazoJugador.robarCarta();
            if (robada != null) {
                System.out.println("Carta robada: " + robada.obtenerNombre() + " [" + robada.obtenerTipo() + "]");
                if (robada.obtenerTipo().equals("Epidemia")) {
                    resolverEpidemia();
                    if (hayDerrota()) {
                        anunciarDerrota();
                        return false;
                    }
                } else {
                    if (robada instanceof CartaEvento || "Evento".equalsIgnoreCase(robada.obtenerTipo())) {
                        mazoAuxiliarEvento.agregarEvento(robada, jugadorActual);
                    }
                    jugadorActual.agarrarCarta(robada);
                }
            } else {
                System.out.println("\n==========================================");
                System.out.println("¡¡¡ DERROTA !!! EL MAZO DE JUGADOR SE HA AGOTADO.");
                System.out.println("==========================================");
                return false;
            }
        }

        ejecutarInfeccionAutomatica();
        if (hayDerrota()) {
            anunciarDerrota();
            return false;
        }

        if (!InterfazJuego.esGrafica()) {
            System.out.print("\n¿Desea consultar el estado del mapa actual? (s/n): ");
            if (InterfazJuego.entrada().nextLine().trim().equalsIgnoreCase("s")) {
                imprimirEstadoMapa();
            }
        }

        indiceJugadorActual = (indiceJugadorActual + 1) % jugadores.length;
        return true;
    }

    private void anunciarDerrota() {
        System.out.println("\n==========================================");
        System.out.println("¡¡¡ DERROTA !!! " + (derrotaPorCubos
                ? "SE AGOTARON LOS CUBOS DE UNA ENFERMEDAD."
                : "SE ALCANZARON " + MAX_BROTES + " BROTES."));
        System.out.println("==========================================");
    }

    public void imprimirEstadoMapa() {
        System.out.println("\n==========================================");
        System.out.println("              MAPA ACTUAL                 ");
        imprimirMarcadorBrotes();
        System.out.println("Tasa de infección: " + obtenerTasaInfeccion()
                + " | Centros: " + centrosConstruidos + "/" + MAX_CENTROS);
        for (int i = 0; i < COLORES.length; i++) {
            System.out.println("Cubos " + COLORES[i] + " en reserva: " + reservaCubos[i] + "/" + CUBOS_POR_COLOR
                    + (erradicadas[i] ? " (ERRADICADA)" : curas[i] ? " (curada)" : ""));
        }
        System.out.println("==========================================");

        // Recorre directamente el arreglo maestro de ciudades ordenado alfabéticamente
        for (Ciudad ciudad : tablero) {
            int cubos = ciudad.obtenerCubosDeInfeccion();
            String centro = ciudad.tenerCentroDeInvestigacion() ? " [Centro de Inv.]" : "";

            if (cubos > 0) {
                System.out.println("!!! " + ciudad.obtenerNombre()
                        + " (Cubos de infección: " + cubos + ")" + centro + " !!!");
            } else {
                System.out.println(ciudad.obtenerNombre()
                        + " (Cubos de infección: " + cubos + ")" + centro);
            }
        }
    }

    public void resolverEpidemia() {
        System.out.println("\n!!! ALERTA DE EPIDEMIA !!!");
        if (hayDerrota() || hayVictoria()) return;
        posicionTasa = Math.min(posicionTasa + 1, PISTA_INFECCION.length - 1);
        System.out.println("1. Tasa de infección: " + obtenerTasaInfeccion());

        CartaInfeccion robadaDescarte = mazoInfeccion.robarDelFondo();
        if (robadaDescarte != null) {
            Ciudad ciudadEpidemia = robadaDescarte.obtenerCiudad();
            System.out.println("2. Ciudad infectada desde el fondo del mazo de infección: "
                    + ciudadEpidemia.obtenerNombre() + " (3 cubos).");
            infectarCiudad(ciudadEpidemia, 3);
            if (hayDerrota()) return;
        } else {
            System.out.println("2. El mazo de infección estaba vacío.");
        }

        int cartasRecicladas = mazoInfeccion.reciclarDescartesAlMazo();
        System.out.println("3. Intensificar: Se barajaron " + cartasRecicladas
                + " carta(s) del descarte y se colocaron sobre el mazo de infección.");
    }

    public MazoInfeccion obtenerMazoInfeccion() {
        return mazoInfeccion;
    }

    // Retorna la referencia única al arreglo maestro de ciudades almacenado en Ciudades
    public Ciudad[] obtenerTableroCiudades() {
        return tablero;
    }

    public Personaje[] obtenerJugadores() {
        return jugadores;
    }

    public int obtenerTasaInfeccion() {
        return PISTA_INFECCION[posicionTasa];
    }

    public Dificultad obtenerDificultad() { return dificultad; }

    public int obtenerPosicionTasa() { return posicionTasa; }

    public MazoJugador obtenerMazoJugador() { return mazoJugador; }

    public String obtenerMotivoFinal() {
        if (hayVictoria()) return "Se descubrieron las cuatro curas.";
        if (derrotaPorCubos) return "Se agotó la reserva de cubos de una enfermedad.";
        if (hayDerrotaPorBrotes()) return "Se alcanzaron ocho brotes.";
        if (derrotaPorMazo) return "No quedan dos cartas para completar el robo del jugador.";
        return "";
    }

    public MazoAuxiliarEvento obtenerMazoAuxiliarEvento() {
        return mazoAuxiliarEvento;
    }
}