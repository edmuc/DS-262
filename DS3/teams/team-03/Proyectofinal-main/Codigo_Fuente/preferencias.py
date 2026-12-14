"""Preferencias de audio del usuario, compartidas por el código y el ejecutable."""

import json
import os
from pathlib import Path
import tempfile


PREDETERMINADAS = {
    "volumen_musica": 25,
    "musica_silenciada": False,
    "sonidos_avisos": True,
}


class Preferencias:
    def __init__(self, ruta=None):
        if ruta is None:
            carpeta = Path(os.environ.get("LOCALAPPDATA") or Path.home() / ".config")
            ruta = carpeta / "Pandemic" / "preferencias.json"
        self.ruta = Path(ruta)
        self.ultimo_error = ""

    def cargar(self):
        self.ultimo_error = ""
        resultado = PREDETERMINADAS.copy()
        try:
            datos = json.loads(self.ruta.read_text(encoding="utf-8"))
        except FileNotFoundError:
            return resultado
        except (OSError, UnicodeError, json.JSONDecodeError):
            self.ultimo_error = "Se usaron los ajustes iniciales porque no se pudo leer la configuración."
            return resultado
        if not isinstance(datos, dict):
            return resultado
        volumen = datos.get("volumen_musica")
        if type(volumen) is int and 0 <= volumen <= 100:
            resultado["volumen_musica"] = volumen
        for clave in ("musica_silenciada", "sonidos_avisos"):
            if type(datos.get(clave)) is bool:
                resultado[clave] = datos[clave]
        return resultado

    def guardar(self, valores):
        temporal = None
        try:
            self.ruta.parent.mkdir(parents=True, exist_ok=True)
            with tempfile.NamedTemporaryFile(
                mode="w", encoding="utf-8", dir=self.ruta.parent,
                prefix="preferencias-", suffix=".tmp", delete=False,
            ) as archivo:
                temporal = Path(archivo.name)
                json.dump(valores, archivo, ensure_ascii=False, indent=2)
                archivo.flush()
                os.fsync(archivo.fileno())
            os.replace(temporal, self.ruta)
            self.ultimo_error = ""
            return True
        except OSError:
            self.ultimo_error = "Los ajustes se aplicaron, pero no se pudieron guardar en este equipo."
            return False
        finally:
            if temporal is not None:
                try:
                    temporal.unlink(missing_ok=True)
                except OSError:
                    pass
