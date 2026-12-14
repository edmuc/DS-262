package pruebas;

import estructurasDatos.AVL;
import estructurasDatos.TablaHash;
import datosObjetos.Ciudades;
import mundo.Ciudad;
import java.util.*;
import java.io.*;

/** Microexperimento local: mediana, Q1 y Q3 de siete lotes tras tres calentamientos. */
public class MedicionesEntrega3 {
    static volatile long sumidero;
    static final int CONSULTAS = 10000, REPETICIONES = 7;
    static int lineal(String[] claves, String consulta) {
        for(int i=0;i<claves.length;i++)if(claves[i].equals(consulta))return i;
        return -1;
    }
    static int primo(int n) {
        while(true) {
            boolean primo=true;
            for(int i=2;i*i<=n;i++)if(n%i==0){primo=false;break;}
            if(primo)return n;
            n++;
        }
    }
    static void resultado(PrintWriter csv, String grupo, int n, String metodo, double[] tiempos) {
        Arrays.sort(tiempos);
        csv.printf(Locale.ROOT,"%s,%d,%s,%.3f,%.3f,%.3f%n",grupo,n,metodo,tiempos[3],tiempos[1],tiempos[5]);
        csv.flush();
    }
    public static void main(String[] args) throws Exception {
        String salida=args.length==0?"evidencias/mediciones.csv":args[0];
        try(PrintWriter csv=new PrintWriter(salida,java.nio.charset.StandardCharsets.UTF_8)) {
            csv.println("grupo,n,metodo,mediana_ns_por_operacion,q1_ns,q3_ns");
            for(int n:new int[]{48,1000,10000}) {
                String[] claves=new String[n];
                Ciudad[] reales=Ciudades.crearCiudades();
                for(int i=0;i<n;i++)claves[i]=n==48?reales[i].obtenerNombre().toLowerCase(Locale.ROOT):String.format(Locale.ROOT,"Ciudad-%05d",i);
                AVL<String,Integer> avl=new AVL<>();
                TablaHash<String,Integer> hash=new TablaHash<>(primo((int)Math.ceil(n/.75)));
                for(int i=0;i<n;i++){avl.insertar(claves[i],i);hash.insertar(claves[i],i);}
                String[] consultas=new String[CONSULTAS]; Random random=new Random(20261213L+n);
                for(int i=0;i<CONSULTAS;i++) {
                    String clave=claves[random.nextInt(n)];
                    consultas[i]=i%2==0?new String(clave):clave+"!";
                }
                double[][] tiempos=new double[3][REPETICIONES];
                for(int vuelta=-3;vuelta<REPETICIONES;vuelta++) {
                    // Rotar el orden limita el sesgo de medir siempre el mismo método primero.
                    for(int orden=0;orden<3;orden++) {
                        int metodo=Math.floorMod(vuelta+orden,3); long suma=0,inicio=System.nanoTime();
                        for(String consulta:consultas) {
                            if(metodo==0)suma+=lineal(claves,consulta);
                            else {Integer v=metodo==1?avl.buscar(consulta):hash.buscar(consulta);suma+=v==null?-1:v;}
                        }
                        long fin=System.nanoTime();sumidero=suma;
                        if(vuelta>=0)tiempos[metodo][vuelta]=(fin-inicio)/(double)CONSULTAS;
                    }
                }
                for(int i=0;i<3;i++)resultado(csv,"busqueda",n,new String[]{"Lineal","AVL","Hash"}[i],tiempos[i]);
            }
            Ciudad[] ciudades=Ciudades.crearCiudades(); int[][] matriz=Ciudades.obtenerMatrizAdyacencia();
            int[][] vecinos=new int[ciudades.length][];
            for(int i=0;i<ciudades.length;i++)vecinos[i]=Arrays.stream(ciudades[i].obtenerVecinos()).mapToInt(Ciudad::obtenerId).toArray();
            Random r=new Random(42); int[] a=new int[100000],b=new int[100000];
            for(int i=0;i<a.length;i++){a[i]=r.nextInt(48);b[i]=r.nextInt(48);}
            for(int metodo=0;metodo<4;metodo++) {
                double[] tiempos=new double[REPETICIONES];
                for(int vuelta=-3;vuelta<REPETICIONES;vuelta++) {
                    long suma=0,inicio=System.nanoTime();
                    for(int i=0;i<a.length;i++) {
                        int u=a[i],v=b[i];
                        if(metodo==0)suma+=matriz[u][v];
                        if(metodo==1)for(int w:vecinos[u])if(w==v){suma++;break;}
                        if(metodo==2)for(int w=0;w<48;w++)if(matriz[u][w]==1)suma+=w;
                        if(metodo==3)for(int w:vecinos[u])suma+=w;
                    }
                    long fin=System.nanoTime();sumidero=suma;
                    if(vuelta>=0)tiempos[vuelta]=(fin-inicio)/(double)a.length;
                }
                resultado(csv,"grafo",48,new String[]{"Adyacencia-matriz","Adyacencia-vecinos","Enumerar-matriz","Enumerar-vecinos"}[metodo],tiempos);
            }
        }
        System.out.println("Mediciones guardadas en " + salida);
    }
}
