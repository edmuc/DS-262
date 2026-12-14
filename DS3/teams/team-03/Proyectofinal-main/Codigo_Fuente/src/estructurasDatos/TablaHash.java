package estructurasDatos;

/**
 * Tabla hash genérica con resolución de colisiones mediante encadenamiento
 * separado (listas enlazadas simples) y función hash polinómica.
 */
public class TablaHash<K, V> {

    // Nodo de la lista enlazada almacenada en cada cubeta de la tabla
    private static class NodoHash<K, V> {
        final K clave;
        V valor;
        NodoHash<K, V> siguiente;

        NodoHash(K clave, V valor, NodoHash<K, V> siguiente) {
            this.clave = clave;
            this.valor = valor;
            this.siguiente = siguiente;
        }
    }

    private final NodoHash<K, V>[] tabla;
    private final int capacidad;
    private int tamano;

    /**
     * Inicializa la tabla hash con la capacidad de cubetas indicada.
     */
    @SuppressWarnings("unchecked")
    public TablaHash(int capacidad) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad de la tabla hash debe ser mayor que cero.");
        }
        this.capacidad = capacidad;
        this.tabla = (NodoHash<K, V>[]) new NodoHash[capacidad];
        this.tamano = 0;
    }

    /**
     * Transforma la clave en un índice válido [0, capacidad - 1] mediante
     * un hash polinómico acumulador sobre sus caracteres (base 31).
     */
    private int calcularIndice(K clave) {
        String texto = clave.toString();
        int hash = 0;
        for (int i = 0; i < texto.length(); i++) {
            hash = 31 * hash + texto.charAt(i);
        }
        // Limpia el bit de signo para evitar índices negativos por desbordamiento entero
        return (hash & 0x7fffffff) % capacidad;
    }

    /**
     * Inserta un par clave-valor en la tabla. Si la clave ya existe en la
     * lista enlazada de la cubeta, actualiza su valor asociado.
     */
    public void insertar(K clave, V valor) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser nula.");
        }

        int indice = calcularIndice(clave);
        NodoHash<K, V> actual = tabla[indice];

        while (actual != null) {
            if (actual.clave.equals(clave)) {
                actual.valor = valor;
                return;
            }
            actual = actual.siguiente;
        }

        // Inserta el nodo al inicio de la lista enlazada de la cubeta
        tabla[indice] = new NodoHash<>(clave, valor, tabla[indice]);
        tamano++;
    }

    /**
     * Busca la clave calculando su índice directo y recorriendo únicamente
     * la lista enlazada de esa cubeta. Retorna null si no existe.
     */
    public V buscar(K clave) {
        if (clave == null) {
            return null;
        }

        int indice = calcularIndice(clave);
        NodoHash<K, V> actual = tabla[indice];

        while (actual != null) {
            if (actual.clave.equals(clave)) {
                return actual.valor;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    /**
     * Elimina la entrada asociada a la clave indicada y retorna true si existía.
     */
    public boolean eliminar(K clave) {
        if (clave == null) {
            return false;
        }

        int indice = calcularIndice(clave);
        NodoHash<K, V> actual = tabla[indice];
        NodoHash<K, V> anterior = null;

        while (actual != null) {
            if (actual.clave.equals(clave)) {
                if (anterior == null) {
                    tabla[indice] = actual.siguiente;
                } else {
                    anterior.siguiente = actual.siguiente;
                }
                tamano--;
                return true;
            }
            anterior = actual;
            actual = actual.siguiente;
        }
        return false;
    }

    public int obtenerTamano() {
        return tamano;
    }

    public boolean estaVacia() {
        return tamano == 0;
    }
}