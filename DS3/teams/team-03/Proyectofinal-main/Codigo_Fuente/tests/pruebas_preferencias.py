"""Prueba de persistencia, controles reales de Tkinter y ciclo de las animaciones."""

from pathlib import Path
import sys
import tempfile
import time
import tkinter as tk
from tkinter import ttk


BASE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(BASE))
from pandemic import Pandemic
from preferencias import Preferencias, PREDETERMINADAS
from tablero import Mapa


with tempfile.TemporaryDirectory(dir=BASE.parent) as temporal:
    ruta = Path(temporal) / "preferencias.json"
    preferencias = Preferencias(ruta)
    assert preferencias.cargar() == PREDETERMINADAS
    assert preferencias.guardar({**PREDETERMINADAS, "volumen_musica": 0})
    assert preferencias.cargar()["volumen_musica"] == 0
    ruta.write_text("{archivo incompleto", encoding="utf-8")
    assert preferencias.cargar() == PREDETERMINADAS
    ruta.write_text('{"volumen_musica":true,"musica_silenciada":"no","sonidos_avisos":false}')
    assert preferencias.cargar() == {**PREDETERMINADAS, "sonidos_avisos": False}
    bloqueada = Preferencias(ruta / "archivo.json")
    assert not bloqueada.guardar(PREDETERMINADAS)
    assert preferencias.guardar({**PREDETERMINADAS, "volumen_musica": 0})
    assert not list(Path(temporal).glob("*.tmp"))

    root = tk.Tk()
    app = Pandemic(root, ruta)
    errores = []
    root.report_callback_exception = lambda *error: errores.append(error)
    app.configurar_sonido()
    root.update()
    panel = app.ventana_audio.winfo_children()[0]
    escala = next(w for w in panel.winfo_children() if isinstance(w, ttk.Scale))
    controles = {w.cget("text"): w for w in panel.winfo_children() if isinstance(w, ttk.Checkbutton)}
    escala.set(37)
    controles["Silenciar música"].invoke()
    controles["Sonidos de notificaciones"].invoke()
    assert app.musica.volumen == 37 and app.musica.silenciada
    assert not app.sonidos.habilitados
    assert app.guardado_preferencias is not None
    app.salir()  # Cierra antes del guardado diferido y debe conservar los cambios.
    assert not errores, errores

    root = tk.Tk()
    app = Pandemic(root, ruta)
    root.report_callback_exception = lambda *error: errores.append(error)
    assert app.musica.volumen == 37 and app.musica.silenciada
    assert not app.sonidos.habilitados
    assert not app.musica.ultimo_error

    ventana = tk.Toplevel(root)
    ventana.geometry("600x360")
    mapa = Mapa(ventana, lambda _: None)
    mapa.pack(fill="both", expand=True)
    estado = {
        "ciudades": [
            {"nombre": "Atlanta", "color": "Azul", "cubos": 1, "centro": True,
             "porColor": [1, 0, 0, 0], "vecinos": ["Chicago"]},
            {"nombre": "Chicago", "color": "Azul", "cubos": 0, "centro": False,
             "porColor": [0, 0, 0, 0], "vecinos": ["Atlanta"]},
        ],
        "jugadores": [{"ciudad": "Atlanta"}],
    }
    mapa.mostrar(estado, ["Atlanta", "Chicago"], "Atlanta")
    root.update()
    mapa.resaltar_ciudades(["Atlanta"], "infeccion")
    assert mapa.temporizador_efectos is not None
    assert len(mapa.find_withtag("efectos")) == 1
    mapa.resaltar_ciudades(["Atlanta"], "brote")
    mapa.mostrar(estado, ["Atlanta", "Chicago"], "Chicago")
    assert len(mapa.find_withtag("efectos")) == 2
    mapa.resaltar_ciudades(["Atlanta"], "infeccion")
    assert mapa.efectos["Atlanta"]["tipo"] == "brote"

    ventana.geometry("760x420")
    root.update()
    assert len(mapa.find_withtag("efectos")) == 2
    mapa.efectos["Atlanta"]["inicio"] -= 2
    limite = time.monotonic() + 1
    while mapa.temporizador_efectos is not None and time.monotonic() < limite:
        root.update()
        time.sleep(.02)
    assert not mapa.efectos and not mapa.find_withtag("efectos")

    mapa.resaltar_ciudades(["Chicago"], "infeccion")
    ventana.destroy()
    assert mapa.temporizador_efectos is None
    root.update()
    app.salir()
    assert not errores, errores
    print("Preferencias entre aperturas, archivo inválido, guardado al cerrar y animaciones: correctos.")
