"""Comprobación de integración con el motor real y de la cola de avisos."""

import ctypes
from pathlib import Path
import sys
import time
import tkinter as tk
import wave

try:
    from PIL import ImageGrab
except ImportError:
    ImageGrab = None

BASE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(BASE))
from notificaciones import TIPOS, clasificar_registro
from pandemic import Pandemic


ejemplos = {
    "Médico se ha movido a Chicago": "movimiento",
    "Carta robada: París [Ciudad]": "carta",
    "¡Éxito! Se removió 1 cubo en París.": "tratamiento",
    "¡Infección! Tokio ahora tiene 2 cubo(s).": "infeccion",
    "*** ¡BROTE en París! ***": "brote",
    "!!! ALERTA DE EPIDEMIA !!!": "epidemia",
    "¡Cura descubierta por la Científica! Color: Azul.": "cura",
    "Necesitas cinco cartas de ciudad del mismo color.": "error",
    "TURNO DE: Médico": "turno",
    "   Miami recibe 1 cubo Azul (ahora tiene 1).": "infeccion",
    "¡La enfermedad Azul ha sido ERRADICADA!": "erradicacion",
    "La enfermedad Azul está erradicada: Chicago no recibe cubos.": "proteccion",
    "No quedan cubos de color Azul en la reserva.": "error",
    "Seleccione una acción (Médico):": None,
    "Marcador de brotes: [0] 1 2 3 4 5 6 7 8": None,
    "París (Cubos de infección: 3)": None,
    "Carta robada: Epidemia [Epidemia]": None,
}
for mensaje, esperado in ejemplos.items():
    assert clasificar_registro(mensaje) == esperado, mensaje

for tipo in TIPOS:
    with wave.open(str(BASE / "sonidos" / f"{tipo}.wav")) as archivo:
        assert 0 < archivo.getnframes() / archivo.getframerate() < 1

root = tk.Tk()
app = Pandemic(root, BASE.parent / "preferencias-prueba-avisos.json")
errores = []
root.report_callback_exception = lambda *error: errores.append(error)
app.sonidos.habilitar(False)
app.musica.silenciar(True)
assert app.musica.abierta and not app.musica.ultimo_error
app.dificultad.set("Heroica · 6 epidemias")
app.cantidad.set(2)
app.iniciar()


def esperar(condicion, limite=8):
    fin = time.monotonic() + limite
    while time.monotonic() < fin:
        root.update()
        if condicion():
            assert not errores, errores
            return
        time.sleep(.015)
    raise AssertionError("No llegó la respuesta esperada del motor.")


def responder(valor):
    assert app.espera
    app.responder(valor)
    esperar(lambda: app.espera or app.terminada)


try:
    esperar(lambda: app.espera)
    assert app.valores["epidemias"] == 6 and len(app.valores["jugadores"]) == 2
    assert "Heroica" in app.contexto.cget("text")
    assert len(app.enfermedades) == 4
    assert len(app.ciudades["columns"]) == 8
    for cura in app.valores["curas"]:
        assert app.enfermedades[cura["color"]][0].cget("text").startswith(str(cura["reserva"]))
    # La cura requiere cinco cartas y el jugador solo recibe tres inicialmente.
    responder("7")
    responder("Azul")
    assert any(a["tipo"] == "error" for a in app.avisos.historial)
    # Mover al primer vecino debe reducir las acciones y generar el aviso.
    responder("1")
    responder("0")
    assert any(a["tipo"] == "movimiento" for a in app.avisos.historial)
    assert app.valores["acciones"] == 3
    assert app.musica.abierta

    if ImageGrab is not None:
        root.update()
        hwnd = ctypes.windll.user32.GetParent(root.winfo_id())
        ImageGrab.grab(window=hwnd).save(BASE / "evidencias" / "interfaz.png")

    app.anotar("¡Infección! Atlanta ahora tiene 1 cubo(s).")
    infeccion = app.avisos.historial[-1]
    assert infeccion["ciudades"] == ["Atlanta"]
    app.avisos.presentar(infeccion)
    assert app.mapa.efectos["Atlanta"]["tipo"] == "infeccion"
    app.ampliar_mapa()
    root.update()
    app.anotar("*** ¡BROTE en Atlanta! ***")
    app.avisos.presentar(app.avisos.historial[-1])
    assert app.mapa.efectos["Atlanta"]["tipo"] == "brote"
    assert app.mapa_grande.efectos["Atlanta"]["tipo"] == "brote"
    app.ampliada.destroy()

    app.configurar_sonido()
    root.update()
    assert app.ventana_audio.winfo_exists()
    assert app.ventana_audio.winfo_reqheight() <= app.ventana_audio.winfo_height()
    app.ventana_audio.destroy()

    app.avisos.cancelar_temporizador()
    movimiento = next(a for a in reversed(app.avisos.historial) if a["tipo"] == "movimiento")
    app.avisos.presentar(movimiento)
    root.update()
    hwnd = ctypes.windll.user32.GetParent(root.winfo_id())


    # Los avisos de una fase se agrupan sin perder los mensajes del historial.
    for i in range(5):
        app.avisos.agregar("infeccion", f"Infección de muestra {i}")
    assert any(a["cantidad"] >= 4 for a in app.avisos.pendientes)
    assert sum(a["tipo"] == "infeccion" for a in app.avisos.historial) >= 6
    app.avisos.abrir_historial()
    root.update()
    app.avisos.ventana_historial.destroy()
    app.avisos.agregar("epidemia", "¡Epidemia! Se intensificó la infección.", terminal=True)
    assert not app.avisos.pendientes and app.avisos.temporizador is None
    assert app.avisos.contador.cget("text") == ""

    # Al volver al menú se destruye la cola y se conserva la pista abierta.
    app.terminada = True
    app.regresar()
    root.update()
    assert app.avisos is None and app.musica.abierta
    app.sonidos.habilitar(True)
    app.sonidos.reproducir("movimiento")
    assert not app.sonidos.ultimo_error
    print("Motor real, movimiento, error de cura, cola, historial, audio y regreso al menú: correctos.")
finally:
    app.terminada = True
    app.salir()
assert not errores, errores
