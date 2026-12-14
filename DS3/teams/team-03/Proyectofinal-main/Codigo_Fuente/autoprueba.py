"""Prueba de humo de la aplicación empaquetada, sin dependencias de desarrollo."""
import json
import tempfile
import time
from pathlib import Path


def ejecutar(clase, root, ruta_resultado):
    errores = []
    root.report_callback_exception = lambda tipo, valor, traza: errores.append(str(valor))
    with tempfile.TemporaryDirectory(prefix='pandemic-autoprueba-') as temporal:
        app = clase(root, Path(temporal) / 'preferencias.json')
        app.musica.silenciar(True)
        app.sonidos.habilitar(False)
        app.dificultad.set('Heroica · 6 epidemias')
        app.cantidad.set(2)
        etapa = 0
        inicio = time.monotonic()
        resultado = {'correcta': False, 'pasos': [], 'errores': errores}

        def terminar(error=None):
            if error:
                errores.append(error)
            resultado['correcta'] = not errores and etapa == 4
            resultado['segundos'] = round(time.monotonic() - inicio, 3)
            ruta = Path(ruta_resultado)
            ruta.parent.mkdir(parents=True, exist_ok=True)
            ruta.write_text(json.dumps(resultado, ensure_ascii=False, indent=2), encoding='utf-8')
            app.terminada = True
            app.salir()

        def avanzar():
            nonlocal etapa
            try:
                if errores or time.monotonic() - inicio > 20:
                    terminar('La prueba no completó la comunicación con el motor.')
                    return
                if etapa == 0:
                    assert app.musica.abierta and not app.musica.ultimo_error
                    app.iniciar()
                    resultado['pasos'].append('Menú y música abiertos')
                    etapa = 1
                elif etapa == 1 and app.espera:
                    assert app.valores['epidemias'] == 6
                    assert len(app.valores['jugadores']) == 2
                    assert len(app.valores['ciudades']) == 48
                    assert len(app.enfermedades) == 4
                    app.responder('1')
                    resultado['pasos'].append('Motor Java y tablero por color cargados')
                    etapa = 2
                elif etapa == 2 and app.espera:
                    app.responder('0')
                    etapa = 3
                elif etapa == 3 and app.espera:
                    assert app.valores['acciones'] == 3
                    assert any(a['tipo'] == 'movimiento' for a in app.avisos.historial)
                    app.ampliar_mapa()
                    app.configurar_sonido()
                    assert app.mapa_grande.winfo_exists() and app.ventana_audio.winfo_exists()
                    resultado['pasos'].append('Movimiento, notificación, mapa ampliado y ajustes correctos')
                    app.ventana_audio.destroy()
                    app.ampliada.destroy()
                    app.terminada = True
                    app.regresar()
                    assert app.motor is None and app.musica.abierta
                    resultado['pasos'].append('Motor cerrado y regreso al menú')
                    etapa = 4
                    terminar()
                    return
                root.after(40, avanzar)
            except Exception as exc:
                terminar(repr(exc))

        root.after(100, avanzar)
        root.mainloop()
        return 0 if resultado['correcta'] else 1
