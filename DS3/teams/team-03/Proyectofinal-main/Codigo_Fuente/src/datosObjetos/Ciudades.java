package datosObjetos;

import mundo.Ciudad;

/**
 * Fábrica de objetos para la creación de las 48 ciudades del tablero.
 * Configura las conexiones del mapa original de Pandemic mediante una matriz
 * de adyacencia estática (grafo no dirigido: 1 indica conexión, 0 ausencia).
 */
public class Ciudades {

    // Matriz de adyacencia estática de 48x48 indexada por el ID de cada ciudad
    private static int[][] matrizAdyacencia;

    // Arreglo maestro de ciudades indexado de 0 a 47 en orden alfabético
    private static Ciudad[] tablero;

    // Pares de conexión del tablero original
    private static final String[][] CONEXIONES = {
        // ---------- AZUL ----------
        {"San Francisco", "Chicago"},
        {"San Francisco", "Los Angeles"},
        {"San Francisco", "Tokio"},
        {"San Francisco", "Manila"},
        {"Chicago", "Montreal"},
        {"Chicago", "Atlanta"},
        {"Chicago", "Los Angeles"},
        {"Chicago", "Ciudad de Mexico"},
        {"Montreal", "Nueva York"},
        {"Montreal", "Washington"},
        {"Nueva York", "Washington"},
        {"Nueva York", "Londres"},
        {"Nueva York", "Madrid"},
        {"Washington", "Atlanta"},
        {"Washington", "Miami"},
        {"Atlanta", "Miami"},
        {"Londres", "Madrid"},
        {"Londres", "Paris"},
        {"Londres", "Essen"},
        {"Madrid", "Paris"},
        {"Madrid", "Argel"},
        {"Madrid", "Sao Paulo"},
        {"Paris", "Essen"},
        {"Paris", "Milan"},
        {"Paris", "Argel"},
        {"Essen", "Milan"},
        {"Essen", "San Petersburgo"},
        {"Milan", "Estambul"},
        {"San Petersburgo", "Estambul"},
        {"San Petersburgo", "Moscú"},

        // ---------- AMARILLO ----------
        {"Los Angeles", "Ciudad de Mexico"},
        {"Los Angeles", "Sídney"},
        {"Ciudad de Mexico", "Miami"},
        {"Ciudad de Mexico", "Bogota"},
        {"Ciudad de Mexico", "Lima"},
        {"Miami", "Bogota"},
        {"Bogota", "Lima"},
        {"Bogota", "Buenos Aires"},
        {"Bogota", "Sao Paulo"},
        {"Lima", "Santiago"},
        {"Buenos Aires", "Sao Paulo"},
        {"Sao Paulo", "Lagos"},
        {"Lagos", "Kinsasa"},
        {"Lagos", "Jartum"},
        {"Kinsasa", "Jartum"},
        {"Kinsasa", "Johannesburgo"},
        {"Jartum", "Johannesburgo"},
        {"Jartum", "El Cairo"},

        // ---------- NEGRO ----------
        {"Argel", "Estambul"},
        {"Argel", "El Cairo"},
        {"El Cairo", "Estambul"},
        {"El Cairo", "Bagdad"},
        {"El Cairo", "Riad"},
        {"Estambul", "Moscú"},
        {"Estambul", "Bagdad"},
        {"Moscú", "Teheran"},
        {"Bagdad", "Teheran"},
        {"Bagdad", "Karachi"},
        {"Bagdad", "Riad"},
        {"Riad", "Karachi"},
        {"Teheran", "Karachi"},
        {"Teheran", "Nueva Delhi"},
        {"Karachi", "Bombay"},
        {"Karachi", "Nueva Delhi"},
        {"Bombay", "Nueva Delhi"},
        {"Bombay", "Chennai"},
        {"Nueva Delhi", "Chennai"},
        {"Nueva Delhi", "Calcuta"},
        {"Calcuta", "Chennai"},
        {"Calcuta", "Bangkok"},
        {"Calcuta", "Hong Kong"},
        {"Chennai", "Bangkok"},
        {"Chennai", "Yakarta"},

        // ---------- ROJO ----------
        {"Pekin", "Seul"},
        {"Pekin", "Shangai"},
        {"Seul", "Shangai"},
        {"Seul", "Tokio"},
        {"Tokio", "Shangai"},
        {"Tokio", "Osaka"},
        {"Shangai", "Taipéi"},
        {"Shangai", "Hong Kong"},
        {"Hong Kong", "Taipéi"},
        {"Hong Kong", "Manila"},
        {"Hong Kong", "Ho Chi Minh"},
        {"Hong Kong", "Bangkok"},
        {"Taipéi", "Osaka"},
        {"Taipéi", "Manila"},
        {"Bangkok", "Ho Chi Minh"},
        {"Bangkok", "Yakarta"},
        {"Manila", "Ho Chi Minh"},
        {"Manila", "Sídney"},
        {"Ho Chi Minh", "Yakarta"},
        {"Yakarta", "Sídney"}
    };

    public static Ciudad[] crearCiudades() {
        tablero = new Ciudad[48];
        matrizAdyacencia = new int[48][48];

        // Contador secuencial que asigna IDs de 0 a 47 en orden alfabético,
        // manteniendo correspondencia directa entre el índice en tablero, el ID y la matriz
        int id = 0;

        tablero[id] = new Ciudad(id++, "Argel", "Negro");
        tablero[id] = new Ciudad(id++, "Atlanta", "Azul");
        tablero[id] = new Ciudad(id++, "Bagdad", "Negro");
        tablero[id] = new Ciudad(id++, "Bangkok", "Rojo");
        tablero[id] = new Ciudad(id++, "Bogota", "Amarillo");
        tablero[id] = new Ciudad(id++, "Bombay", "Negro");
        tablero[id] = new Ciudad(id++, "Buenos Aires", "Amarillo");
        tablero[id] = new Ciudad(id++, "Calcuta", "Negro");
        tablero[id] = new Ciudad(id++, "Chennai", "Negro");
        tablero[id] = new Ciudad(id++, "Chicago", "Azul");
        tablero[id] = new Ciudad(id++, "Ciudad de Mexico", "Amarillo");
        tablero[id] = new Ciudad(id++, "El Cairo", "Negro");
        tablero[id] = new Ciudad(id++, "Essen", "Azul");
        tablero[id] = new Ciudad(id++, "Estambul", "Negro");
        tablero[id] = new Ciudad(id++, "Ho Chi Minh", "Rojo");
        tablero[id] = new Ciudad(id++, "Hong Kong", "Rojo");
        tablero[id] = new Ciudad(id++, "Jartum", "Amarillo");
        tablero[id] = new Ciudad(id++, "Johannesburgo", "Amarillo");
        tablero[id] = new Ciudad(id++, "Karachi", "Negro");
        tablero[id] = new Ciudad(id++, "Kinsasa", "Amarillo");
        tablero[id] = new Ciudad(id++, "Lagos", "Amarillo");
        tablero[id] = new Ciudad(id++, "Lima", "Amarillo");
        tablero[id] = new Ciudad(id++, "Londres", "Azul");
        tablero[id] = new Ciudad(id++, "Los Angeles", "Amarillo");
        tablero[id] = new Ciudad(id++, "Madrid", "Azul");
        tablero[id] = new Ciudad(id++, "Manila", "Rojo");
        tablero[id] = new Ciudad(id++, "Miami", "Amarillo");
        tablero[id] = new Ciudad(id++, "Milan", "Azul");
        tablero[id] = new Ciudad(id++, "Montreal", "Azul");
        tablero[id] = new Ciudad(id++, "Moscú", "Negro");
        tablero[id] = new Ciudad(id++, "Nueva Delhi", "Negro");
        tablero[id] = new Ciudad(id++, "Nueva York", "Azul");
        tablero[id] = new Ciudad(id++, "Osaka", "Rojo");
        tablero[id] = new Ciudad(id++, "Paris", "Azul");
        tablero[id] = new Ciudad(id++, "Pekin", "Rojo");
        tablero[id] = new Ciudad(id++, "Riad", "Negro");
        tablero[id] = new Ciudad(id++, "San Francisco", "Azul");
        tablero[id] = new Ciudad(id++, "San Petersburgo", "Azul");
        tablero[id] = new Ciudad(id++, "Santiago", "Amarillo");
        tablero[id] = new Ciudad(id++, "Sao Paulo", "Amarillo");
        tablero[id] = new Ciudad(id++, "Seul", "Rojo");
        tablero[id] = new Ciudad(id++, "Shangai", "Rojo");
        tablero[id] = new Ciudad(id++, "Sídney", "Rojo");
        tablero[id] = new Ciudad(id++, "Taipéi", "Rojo");
        tablero[id] = new Ciudad(id++, "Teheran", "Negro");
        tablero[id] = new Ciudad(id++, "Tokio", "Rojo");
        tablero[id] = new Ciudad(id++, "Washington", "Azul");
        tablero[id] = new Ciudad(id++, "Yakarta", "Rojo");

        // Traduce los pares de conexión a valores 1 en la matriz de adyacencia
        for (String[] conexion : CONEXIONES) {
            conectar(tablero, conexion[0], conexion[1]);
        }

        for (Ciudad ciudad : tablero) ciudad.establecerMapa(matrizAdyacencia, tablero);
        return tablero;
    }

    /**
     * Retorna la matriz de adyacencia (48x48) del tablero.
     */
    public static int[][] obtenerMatrizAdyacencia() {
        return matrizAdyacencia;
    }

    /**
     * Retorna el arreglo maestro de ciudades ordenado por ID alfabético.
     */
    public static Ciudad[] obtenerTablero() {
        return tablero;
    }

    /**
     * Registra una conexión bidireccional entre dos ciudades marcando 1 en ambas direcciones
     * de la matriz de adyacencia.
     */
    private static void conectar(Ciudad[] tablero, String nombreA, String nombreB) {
        Ciudad a = buscar(tablero, nombreA);
        Ciudad b = buscar(tablero, nombreB);

        if (a == null || b == null) {
            throw new IllegalArgumentException("Conexión inválida: " + nombreA + " - " + nombreB
                    + " (revise que el nombre esté escrito igual que en el listado de ciudades).");
        }
        matrizAdyacencia[a.obtenerId()][b.obtenerId()] = 1;
        matrizAdyacencia[b.obtenerId()][a.obtenerId()] = 1;
    }

    private static Ciudad buscar(Ciudad[] tablero, String nombre) {
        for (Ciudad c : tablero) {
            if (c != null && c.obtenerNombre().equals(nombre)) {
                return c;
            }
        }
        return null;
    }
}
