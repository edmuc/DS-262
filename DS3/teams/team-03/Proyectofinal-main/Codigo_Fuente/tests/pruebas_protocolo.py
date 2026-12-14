"""Tres partidas completas sin gastar acciones: valida el protocolo real y los finales."""
from pathlib import Path
import json
import queue
import subprocess
import threading

BASE = Path(__file__).resolve().parents[1]
for epidemias in (4, 5, 6):
    proceso = subprocess.Popen(
        [str(BASE / 'runtime/bin/java.exe'), '-cp', str(BASE / 'motor.jar'),
         'juego.Main', '--grafico', '3', str(epidemias)],
        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        encoding='utf-8', creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
    cola = queue.Queue()
    def leer():
        for linea in proceso.stdout:
            cola.put(linea)
        cola.put(None)
    lector = threading.Thread(target=leer, daemon=True)
    lector.start()
    final = None
    preguntas = 0
    try:
        while True:
            linea = cola.get(timeout=10)
            if linea is None:
                break
            if not linea.startswith('@P '):
                continue
            mensaje = json.loads(linea[3:])
            estado = mensaje.get('estado', {})
            assert estado['epidemias'] == epidemias
            for color, cura in enumerate(estado['curas']):
                assert cura['reserva'] + sum(c['porColor'][color] for c in estado['ciudades']) == 24
                assert all(0 <= c['porColor'][color] <= 3 for c in estado['ciudades'])
            if mensaje['evento'] == 'fin':
                final = mensaje
                break
            assert mensaje['evento'] == 'pregunta'
            preguntas += 1
            assert preguntas < 250, 'Partida no termina'
            tipo = mensaje['tipo']
            respuesta = 's' if tipo == 'turno' else '0'
            proceso.stdin.write(respuesta + '\n')
            proceso.stdin.flush()
        assert final is not None and final['resultado'] == 'Derrota'
        assert final['estado']['motivo'], 'No comunica motivo final'
        assert final['estado']['brotes'] <= 8, 'Continuó después de ocho brotes'
        print(f"OK {epidemias} epidemias: turno {final['estado']['turno']}; "
              f"{final['estado']['motivo']} ({preguntas} preguntas)")
    finally:
        proceso.stdin.close()
        if proceso.poll() is None:
            try:
                proceso.wait(timeout=3)
            except subprocess.TimeoutExpired:
                proceso.terminate()
                proceso.wait(timeout=3)
        proceso.stdout.close()
    assert proceso.returncode == 0
print('RESULTADO protocolo: 3/3 partidas completas')
