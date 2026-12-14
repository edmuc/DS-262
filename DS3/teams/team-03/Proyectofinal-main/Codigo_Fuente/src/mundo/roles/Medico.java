package mundo.roles;

import juego.LogicaJuego;
import mundo.Ciudad;
import mundo.Personaje;

public class Medico extends Rol {

    public Medico() {
        super(
            "Médico",
            "Retira todos los cubos de una enfermedad al tratarla. Si una enfermedad está curada, retira sus cubos automáticamente al entrar o estar en la ciudad y previene nuevos cubos."
        );
    }

    @Override
    public boolean tratarEnfermedad(Personaje personaje, LogicaJuego juego) {
        Ciudad ciudadActual = personaje.obtenerCiudadActual();
        int color = elegirColorATratar(personaje);
        if (color == -1) {
            return false;
        }
        int retirados = juego.retirarCubos(ciudadActual, color, ciudadActual.obtenerCubos(color));
        System.out.println("¡Habilidad de Médico! Se removieron TODOS los cubos " + LogicaJuego.COLORES[color]
                + " (" + retirados + ") en " + ciudadActual.obtenerNombre() + ".");
        return true;
    }

    @Override
    public void alEntrarACiudad(Personaje personaje, Ciudad ciudad, LogicaJuego juego) {
        limpiarSiEnfermedadCurada(ciudad, juego);
    }

    @Override
    public void alDescubrirCura(Personaje personaje, LogicaJuego juego) {
        limpiarSiEnfermedadCurada(personaje.obtenerCiudadActual(), juego);
    }

    @Override
    public boolean protegeCiudad(Personaje personaje, Ciudad ciudadObjetivo, int color, LogicaJuego juego) {
        return personaje.obtenerCiudadActual() == ciudadObjetivo && juego.estaCurada(color);
    }

    private void limpiarSiEnfermedadCurada(Ciudad ciudad, LogicaJuego juego) {
        if (ciudad == null) return;
        for (int color = 0; color < LogicaJuego.COLORES.length; color++) {
            if (juego.estaCurada(color) && ciudad.obtenerCubos(color) > 0) {
                int retirados = juego.retirarCubos(ciudad, color, ciudad.obtenerCubos(color));
                System.out.println("[Habilidad Pasiva - Médico] La cura " + LogicaJuego.COLORES[color]
                        + " ya fue descubierta: se eliminaron automáticamente " + retirados
                        + " cubo(s) en " + ciudad.obtenerNombre() + ".");
            }
        }
    }
}
