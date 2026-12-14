package pruebas;

import datosObjetos.Ciudades;
import estructurasDatos.*;
import juego.*;
import juego.mazo.*;
import mundo.*;
import mundo.cartas.*;
import mundo.roles.*;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Escenarios deterministas; sin JUnit. Las entradas del menú son terminar acciones. */
public final class PruebasEntrega3 {
    static int total, aprobadas;
    static final PrintStream SALIDA = System.out;
    interface Caso { void ejecutar() throws Exception; }
    static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
    }
    static void caso(String nombre, Caso caso) {
        total++;
        ByteArrayOutputStream registro = new ByteArrayOutputStream();
        System.setOut(new PrintStream(registro, true, StandardCharsets.UTF_8));
        try {
            caso.ejecutar();
            aprobadas++;
            SALIDA.println("OK " + nombre);
        } catch (Throwable ex) {
            SALIDA.println("FALLO " + nombre + ": " + ex);
            SALIDA.println(registro.toString(StandardCharsets.UTF_8));
        } finally { System.setOut(SALIDA); }
    }
    static void campo(Object objeto, String nombre, Object valor) throws Exception {
        Field campo = objeto.getClass().getDeclaredField(nombre);
        campo.setAccessible(true);
        campo.set(objeto, valor);
    }
    static LogicaJuego limpio() { return limpio(3, Dificultad.INTRODUCTORIA); }
    static LogicaJuego limpio(int n, Dificultad d) {
        LogicaJuego g = new LogicaJuego(n, d);
        for (Ciudad c : g.obtenerTableroCiudades()) {
            for (int color = 0; color < 4; color++) g.retirarCubos(c, color, 3);
        }
        Personaje[] jugadores = g.obtenerJugadores();
        for (int i = 0; i < jugadores.length; i++) {
            Ciudad ciudad = jugadores[i].obtenerCiudadActual();
            ciudad.removerPersonaje(jugadores[i]);
            jugadores[i] = new Personaje(new Rol("Rol de prueba", "Sin protección pasiva"), ciudad);
            jugadores[i].establecerMazoAuxiliarEvento(g.obtenerMazoAuxiliarEvento());
            ciudad.agregarPersonaje(jugadores[i]);
        }
        return g;
    }
    static void conservar(LogicaJuego g) {
        for (int color = 0; color < 4; color++) {
            int total = g.obtenerReservaCubos(color);
            for (Ciudad c : g.obtenerTableroCiudades()) {
                int n = c.obtenerCubos(color);
                comprobar(n >= 0 && n <= 3, "Cubos fuera del límite");
                total += n;
            }
            comprobar(total == 24, "No se conservan los cubos de " + color);
        }
    }
    static Personaje personaje(LogicaJuego g, Rol rol) {
        return new Personaje(rol, g.buscarCiudad("Atlanta"));
    }
    static void darCartas(LogicaJuego g, Personaje p, String color, int cantidad) {
        for (Ciudad c : g.obtenerTableroCiudades()) {
            if (c.obtenerColor().equals(color) && cantidad-- > 0) p.agarrarCarta(new CartaCiudad(c));
        }
    }
    public static void main(String[] args) {
        System.setIn(new ByteArrayInputStream("0\n".repeat(100).getBytes(StandardCharsets.UTF_8)));
        caso("E01 Pila: LIFO, fondo, vacío y desbordamiento", () -> {
            FixedArrayStack<Integer> s = new FixedArrayStack<>(3);
            comprobar(s.pop() == null && s.extraerFondo() == null, "Vacío");
            s.push(1); s.push(2); s.push(3);
            try { s.push(4); throw new AssertionError("No detecta desbordamiento"); }
            catch (IllegalStateException esperado) { }
            comprobar(s.extraerFondo() == 1 && s.pop() == 3 && s.pop() == 2, "Orden");
        });
        caso("E02 Cola: FIFO y reutilización", () -> {
            SinglyLinkedListQueue<Integer> q = new SinglyLinkedListQueue<>();
            q.enqueue(1); q.enqueue(2);
            comprobar(q.dequeue() == 1 && q.dequeue() == 2 && q.estaVacia(), "Orden");
            q.enqueue(3); comprobar(q.dequeue() == 3, "Extremos");
        });
        caso("F01 Matriz: 48 ciudades, simetría, diagonal y 93 aristas", () -> {
            Ciudad[] tablero = Ciudades.crearCiudades();
            int[][] a = Ciudades.obtenerMatrizAdyacencia(); int aristas = 0;
            for (int i = 0; i < 48; i++) {
                comprobar(tablero[i].obtenerId() == i && a[i][i] == 0, "ID/diagonal");
                for (int j = 0; j < 48; j++) {
                    comprobar(a[i][j] == a[j][i], "Asimetría");
                    aristas += a[i][j];
                }
            }
            comprobar(aristas / 2 == 93, "Aristas: " + aristas / 2);
        });
        caso("F02 Conectividad completa del mapa", () -> {
            LogicaJuego g = limpio(); Set<Ciudad> vistos = new HashSet<>();
            ArrayDeque<Ciudad> cola = new ArrayDeque<>(); cola.add(g.buscarCiudad("Atlanta"));
            while (!cola.isEmpty()) {
                Ciudad c = cola.remove();
                if (vistos.add(c)) Collections.addAll(cola, c.obtenerVecinos());
            }
            comprobar(vistos.size() == 48, "Mapa desconectado");
        });
        caso("F03 Hash: colisiones, actualización y borrado", () -> {
            TablaHash<String,Integer> h = new TablaHash<>(1);
            h.insertar("A", 1); h.insertar("B", 2); h.insertar("C", 3); h.insertar("B", 20);
            comprobar(h.obtenerTamano() == 3 && h.buscar("A") == 1 && h.buscar("B") == 20, "Colisiones");
            comprobar(h.eliminar("B") && h.eliminar("C") && h.eliminar("A") && h.estaVacia(), "Borrado");
            comprobar(!h.eliminar("ausente") && h.buscar(null) == null, "Ausencia");
        });
        caso("F04 Nombres: espacios, mayúsculas, nulos y locale", () -> {
            Locale anterior = Locale.getDefault();
            try {
                Locale.setDefault(Locale.forLanguageTag("tr-TR"));
                LogicaJuego g = limpio();
                comprobar(g.buscarCiudad("  MIAMI ") == g.buscarCiudad("Miami"), "Locale");
                comprobar(g.buscarCiudad(null) == null && g.buscarCiudad("Atlantis") == null, "Ausencia");
                comprobar(g.indiceColor(null) == -1, "Color nulo");
            } finally { Locale.setDefault(anterior); }
        });
        caso("F05 Arreglo ordenado y referencias compartidas con hash", () -> {
            LogicaJuego g = limpio(); Ciudad[] ciudades = g.obtenerTableroCiudades();
            for (int i = 0; i < ciudades.length; i++) {
                comprobar(g.buscarCiudad(ciudades[i].obtenerNombre()) == ciudades[i], "Referencias");
                if (i > 0) comprobar(ciudades[i-1].obtenerNombre().compareTo(ciudades[i].obtenerNombre()) < 0, "Orden");
            }
        });
        caso("F06 Conservación de reservas por color", () -> {
            LogicaJuego g = limpio(); Ciudad c = g.buscarCiudad("Atlanta");
            for (int color = 0; color < 4; color++) { g.colocarCubo(c,color); g.colocarCubo(c,color); }
            conservar(g); g.retirarCubos(c, 2, 1); conservar(g);
            comprobar(c.obtenerCubosDeInfeccion() == 7 && g.obtenerReservaCubos(2) == 23, "Desglose");
        });
        caso("F07 Brote conserva color al cruzar regiones", () -> {
            LogicaJuego g = limpio(); Ciudad c = g.buscarCiudad("Atlanta");
            for (int i = 0; i < 3; i++) g.colocarCubo(c,0);
            g.infectarCiudad(c,1);
            comprobar(g.buscarCiudad("Miami").obtenerCubos(0) == 1 &&
                g.buscarCiudad("Miami").obtenerCubos(1) == 0, "Color de propagación"); conservar(g);
        });
        caso("F08 Cadena cíclica: cada ciudad brota una vez", () -> {
            LogicaJuego g = limpio();
            for (String nombre : new String[]{"Atlanta","Chicago","Washington"})
                for (int i=0;i<3;i++) g.colocarCubo(g.buscarCiudad(nombre),0);
            g.infectarCiudad(g.buscarCiudad("Atlanta"),1);
            comprobar(g.obtenerContadorBrotes() == 3 && !g.hayDerrota(), "Repetición"); conservar(g);
        });
        caso("F09 Cura: cinco cartas, rechazo atómico y centro obligatorio", () -> {
            LogicaJuego g = limpio(); Personaje p = personaje(g,new Rol("Prueba", ""));
            darCartas(g,p,"Azul",4);
            comprobar(!p.obtenerRol().descubrirCura(p,"Azul",g) && p.obtenerNumCartas()==4,"Rechazo");
            p.agarrarCarta(new CartaCiudad(g.buscarCiudad("Washington")));
            comprobar(p.obtenerRol().descubrirCura(p,"Azul",g) && p.obtenerNumCartas()==0,"Cura");
            p.establecerCiudadActual(g.buscarCiudad("Chicago")); darCartas(g,p,"Rojo",5);
            comprobar(!p.obtenerRol().descubrirCura(p,"Rojo",g) && p.obtenerNumCartas()==5,"Centro");
        });
        caso("F10 Cura y último tratamiento producen erradicación", () -> {
            LogicaJuego g = limpio(); Ciudad c=g.buscarCiudad("Chicago");
            g.colocarCubo(c,0); g.registrarCura(0);
            comprobar(!g.estaErradicada(0),"Erradicación prematura");
            g.retirarCubos(c,0,1); comprobar(g.estaErradicada(0),"No erradica"); conservar(g);
        });
        caso("F11 Enfermedad erradicada no reinfecta", () -> {
            LogicaJuego g=limpio(); g.registrarCura(0); g.infectarCiudad(g.buscarCiudad("Chicago"),3);
            comprobar(g.buscarCiudad("Chicago").obtenerCubos(0)==0 && g.obtenerReservaCubos(0)==24,"Reinfección");
        });
        caso("F12 Reserva agotada: derrota y detención", () -> {
            LogicaJuego g=limpio(); int n=0; Ciudad siguiente=null;
            for (Ciudad c:g.obtenerTableroCiudades()) if(c.obtenerColor().equals("Azul")) {
                if(n++<8) for(int i=0;i<3;i++)g.colocarCubo(c,0); else siguiente=c;
            }
            g.infectarCiudad(siguiente,1); comprobar(g.hayDerrotaPorCubos(),"Falta derrota");
            g.infectarCiudad(g.buscarCiudad("Miami"),1);
            comprobar(g.buscarCiudad("Miami").obtenerCubos(1)==0,"Sigue tras derrota"); conservar(g);
        });
        caso("F13 Cuatro curas y detención exacta en octavo brote", () -> {
            LogicaJuego g=limpio(); for(int i=0;i<4;i++)g.registrarCura(i);
            comprobar(g.hayVictoria(),"Falta victoria");
            g=limpio(); Ciudad atlanta=g.buscarCiudad("Atlanta");
            for(int i=0;i<3;i++)g.colocarCubo(atlanta,0);
            campo(g,"contadorBrotes",7); g.infectarCiudad(atlanta,1);
            comprobar(g.obtenerContadorBrotes()==8 && g.hayDerrotaPorBrotes(),"Falta derrota");
            comprobar(g.buscarCiudad("Miami").obtenerCubosDeInfeccion()==0,"Propaga tras derrota");
        });
        caso("F14 Una carta restante: derrota antes de robar", () -> {
            LogicaJuego g=limpio(); FixedArrayStack<Carta> mazo=new FixedArrayStack<>(1);
            mazo.push(new CartaCiudad(g.buscarCiudad("Miami"))); campo(g.obtenerMazoJugador(),"mazo",mazo);
            comprobar(!g.dinamicaTurno() && g.hayDerrota() && mazo.obtenerTamano()==1,"Robo parcial");
            comprobar(g.obtenerMotivoFinal().contains("dos cartas"),"Motivo");
        });
        caso("F15 Tres dificultades: epidemias repartidas por bloques", () -> {
            for(Dificultad d:Dificultad.values()) {
                LogicaJuego g=limpio(3,d); MazoJugador m=g.obtenerMazoJugador();
                int restantes=53-9, base=restantes/d.obtenerEpidemias(), extra=restantes%d.obtenerEpidemias();
                comprobar(m.obtenerTamano()==restantes+d.obtenerEpidemias(),"Tamaño");
                for(int bloque=0;bloque<d.obtenerEpidemias();bloque++) {
                    int epidemias=0, tam=base+(bloque<extra?1:0)+1;
                    for(int i=0;i<tam;i++)if(m.robarCarta() instanceof CartaEpidemia)epidemias++;
                    comprobar(epidemias==1,"Distribución");
                }
                comprobar(m.robarCarta()==null,"Sobrantes");
            }
        });
        caso("F16 Epidemia: fondo, pista e intensificación encima", () -> {
            LogicaJuego g=limpio(); MazoInfeccion m=g.obtenerMazoInfeccion();
            CartaInfeccion[] orden=m.extraerSuperiores(48); m.devolverAlTope(orden);
            Ciudad fondo=orden[orden.length-1].obtenerCiudad();
            Set<CartaInfeccion> descartes=new HashSet<>();
            for(int i=0;i<m.obtenerNumDescartes();i++)descartes.add(m.obtenerDescarte(i));
            descartes.add(orden[orden.length-1]); g.resolverEpidemia();
            comprobar(fondo.obtenerCubos(g.indiceColor(fondo.obtenerColor()))==3,"No roba fondo");
            comprobar(g.obtenerTasaInfeccion()==2 && g.obtenerPosicionTasa()==1,"Pista");
            comprobar(m.obtenerNumDescartes()==0,"Descarte");
            for(int i=0;i<10;i++)comprobar(descartes.remove(m.robarCarta()),"Capa superior");
            comprobar(descartes.isEmpty(),"Cartas perdidas"); conservar(g);
        });
        caso("R01 Preparación: 18 cubos y manos iniciales", () -> {
            for(int n:new int[]{2,3}) {
                LogicaJuego g=new LogicaJuego(n); int cubos=0; Set<String> roles=new HashSet<>();
                for(Ciudad c:g.obtenerTableroCiudades())cubos+=c.obtenerCubosDeInfeccion();
                comprobar(cubos==18,"Infección inicial"); conservar(g);
                for(Personaje p:g.obtenerJugadores()) {
                    comprobar(p.obtenerNumCartas()==(n==2?4:3),"Reparto"); roles.add(p.obtenerNombre());
                }
                comprobar(roles.size()==n,"Roles repetidos");
            }
        });
        caso("R02 Tratamiento de color curado retira todos sus cubos", () -> {
            LogicaJuego g=limpio(); Personaje p=personaje(g,new Rol("Prueba",""));
            for(int i=0;i<3;i++)g.colocarCubo(p.obtenerCiudadActual(),0); g.registrarCura(0);
            comprobar(p.obtenerRol().tratarEnfermedad(p,g) && g.obtenerReservaCubos(0)==24,"Tratamiento");
        });
        caso("R03 Científica descubre con cuatro cartas", () -> {
            LogicaJuego g=limpio(); Personaje p=personaje(g,new Cientifica()); darCartas(g,p,"Rojo",4);
            comprobar(p.obtenerRol().descubrirCura(p,"Rojo",g) && p.obtenerNumCartas()==0,"Científica");
        });
        caso("R04 Compartir: misma ciudad y carta correspondiente", () -> {
            LogicaJuego g=limpio(); Personaje a=personaje(g,new Rol("A","")),b=personaje(g,new Rol("B",""));
            a.agarrarCarta(new CartaCiudad(g.buscarCiudad("Atlanta")));
            comprobar(a.obtenerRol().compartirConocimiento(a,b,0) && a.obtenerNumCartas()==0 && b.obtenerNumCartas()==1,"Compartir");
            a.agarrarCarta(new CartaCiudad(g.buscarCiudad("Chicago")));
            comprobar(!a.obtenerRol().compartirConocimiento(a,b,0) && a.obtenerNumCartas()==1,"Carta incorrecta");
        });
        caso("R05 Médico y cuarentena impiden infección", () -> {
            LogicaJuego g=limpio(); Personaje[] p=g.obtenerJugadores();
            p[0]=personaje(g,new EspecialistaCuarentena());
            g.infectarCiudad(g.buscarCiudad("Miami"),3);
            comprobar(g.buscarCiudad("Miami").obtenerCubosDeInfeccion()==0,"Cuarentena");
            p[0]=personaje(g,new Medico()); g.colocarCubo(g.buscarCiudad("Atlanta"),0);g.registrarCura(0);
            comprobar(g.buscarCiudad("Atlanta").obtenerCubos(0)==0,"Médico pasivo");
        });
        caso("R06 Noche tranquila salta exactamente una fase", () -> {
            LogicaJuego g=limpio(); int antes=g.obtenerMazoInfeccion().obtenerNumDescartes();
            g.activarNocheTranquila(); g.ejecutarInfeccionAutomatica();
            comprobar(g.obtenerMazoInfeccion().obtenerNumDescartes()==antes,"No saltó");
            g.ejecutarInfeccionAutomatica();
            comprobar(g.obtenerMazoInfeccion().obtenerNumDescartes()==antes+2,"Salta dos fases");
        });
        caso("R07 Pista completa de infección y límite", () -> {
            LogicaJuego g=limpio(); int[] esperado={2,2,3,3,4,4,4};
            for(int valor:esperado) {
                g.resolverEpidemia(); comprobar(g.obtenerTasaInfeccion()==valor,"Pista");
                for(Ciudad c:g.obtenerTableroCiudades())for(int i=0;i<4;i++)g.retirarCubos(c,i,3);
            }
        });
        caso("R08 Partidas independientes mantienen sus referencias", () -> {
            LogicaJuego a=limpio(); Ciudad vecino=a.buscarCiudad("Atlanta").obtenerVecinos()[0];
            LogicaJuego b=limpio(); comprobar(a.obtenerTableroCiudades()!=b.obtenerTableroCiudades(),"Tablero compartido");
            comprobar(a.buscarCiudad("Atlanta").obtenerVecinos()[0]==vecino,"Vecinos sustituidos");
        });
        caso("R09 Límite de centros y traslado", () -> {
            LogicaJuego g=limpio();
            for(Ciudad c:g.obtenerTableroCiudades())if(g.puedeConstruirCentro())g.registrarCentroDeInvestigacion(c);
            comprobar(g.obtenerCentrosConstruidos()==6 && !g.puedeConstruirCentro(),"Límite");
            Ciudad origen=g.obtenerCiudadesConCentro()[0], destino=g.buscarCiudad("Tokio");
            comprobar(g.moverCentroDeInvestigacion(origen,destino) && g.obtenerCentrosConstruidos()==6,"Traslado");
        });
        caso("R10 Cantidad de jugadores y dificultad inválidas", () -> {
            for(int n:new int[]{0,1,4})try {new LogicaJuego(n);throw new AssertionError("Acepta jugadores");}
                catch(IllegalArgumentException esperado) { }
            try {Dificultad.desdeEpidemias(7);throw new AssertionError("Acepta dificultad");}
                catch(IllegalArgumentException esperado) { }
        });
        SALIDA.println("RESULTADO " + aprobadas + "/" + total);
        if(aprobadas!=total)System.exit(1);
    }
}
