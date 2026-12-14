"""Ejecuta el EXE fuera del proyecto, sin Python/Java en PATH."""
from pathlib import Path
import json
import os
import shutil
import subprocess
import sys
import tempfile

BASE = Path(__file__).resolve().parents[1]
original = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else BASE / 'dist/Pandemic.exe'
resultado = BASE / 'evidencias/ejecutable.json'
resultado.parent.mkdir(exist_ok=True)
with tempfile.TemporaryDirectory(prefix='Pandemic independiente ') as temporal:
    destino = Path(temporal) / 'Pandemic.exe'
    shutil.copy2(original, destino)
    entorno = os.environ.copy()
    entorno['PATH'] = str(Path(entorno.get('SystemRoot', 'C:/Windows')) / 'System32')
    proceso = subprocess.run([str(destino), '--autoprueba', str(resultado)], cwd=temporal,
                             env=entorno, timeout=45)
    assert proceso.returncode == 0
    datos = json.loads(resultado.read_text(encoding='utf-8'))
    assert datos['correcta'] and not datos['errores'], datos
    print('OK EXE independiente: menú, música, motor, movimiento, avisos, mapa, ajustes y cierre.')
