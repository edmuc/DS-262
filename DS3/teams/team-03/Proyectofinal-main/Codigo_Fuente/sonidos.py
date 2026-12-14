"""Sonidos breves de notificación. La reproducción de Windows es asíncrona."""

from pathlib import Path

try:
    import winsound
except ImportError:
    winsound = None


class SonidosAvisos:
    def __init__(self, carpeta):
        self.carpeta = Path(carpeta)
        self.habilitados = True
        self.ultimo_error = ""

    def reproducir(self, tipo):
        if not self.habilitados or winsound is None:
            return
        archivo = self.carpeta / f"{tipo}.wav"
        if not archivo.is_file():
            self.ultimo_error = f"Falta el sonido {archivo.name}."
            return
        try:
            winsound.PlaySound(
                str(archivo),
                winsound.SND_FILENAME | winsound.SND_ASYNC | winsound.SND_NODEFAULT,
            )
            self.ultimo_error = ""
        except RuntimeError:
            self.ultimo_error = "Windows no pudo reproducir el aviso."

    def habilitar(self, valor):
        self.habilitados = bool(valor)
        if not self.habilitados:
            self.detener()

    def detener(self):
        if winsound is not None:
            try:
                winsound.PlaySound(None, 0)
            except RuntimeError:
                pass
