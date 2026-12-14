"""Música de menú y partida mediante Windows Multimedia."""
import ctypes
import sys


class MusicaMenu:
    ALIAS = "pandemic_menu"
    INICIO_MS = 5000

    def __init__(self, root, archivo):
        self.root = root
        self.archivo = archivo
        self.abierta = False
        self.revision = None
        self.mci = None
        self.volumen = 25
        self.silenciada = False
        self.ultimo_error = ""
        if sys.platform == "win32":
            self.mci = ctypes.windll.winmm.mciSendStringW
            self.mci.argtypes = (ctypes.c_wchar_p, ctypes.c_wchar_p, ctypes.c_uint, ctypes.c_void_p)
            self.mci.restype = ctypes.c_uint

    def comando(self, instruccion):
        respuesta = ctypes.create_unicode_buffer(128)
        error = self.mci(instruccion, respuesta, len(respuesta), None)
        if error:
            raise OSError(f"Windows Multimedia ({error}): {instruccion}")
        return respuesta.value

    def iniciar(self):
        if self.abierta:
            return
        if self.mci is None:
            self.ultimo_error = "La música está disponible en Windows."
            return
        if not self.archivo.is_file():
            self.ultimo_error = "No se encontró musica_menu.mp3."
            return
        self.ultimo_error = ""
        try:
            self.comando(f'open "{self.archivo}" type mpegvideo alias {self.ALIAS}')
            self.abierta = True
            self.comando(f"set {self.ALIAS} time format milliseconds")
            self.aplicar_volumen()
            self.reproducir()
            self.revision = self.root.after(1000, self.repetir)
        except OSError as exc:
            self.ultimo_error = str(exc)
            self.detener()

    def cambiar_volumen(self, valor):
        self.volumen = max(0, min(100, round(float(valor))))
        self.aplicar_volumen()

    def silenciar(self, valor):
        self.silenciada = bool(valor)
        self.aplicar_volumen()

    def aplicar_volumen(self):
        if self.abierta:
            volumen = 0 if self.silenciada else self.volumen * 10
            try:
                self.comando(f"setaudio {self.ALIAS} volume to {volumen}")
            except OSError as exc:
                self.ultimo_error = str(exc)

    def reproducir(self):
        self.comando(f"play {self.ALIAS} from {self.INICIO_MS}")

    def repetir(self):
        self.revision = None
        try:
            if self.comando(f"status {self.ALIAS} mode") == "stopped":
                self.reproducir()
            self.revision = self.root.after(1000, self.repetir)
        except OSError as exc:
            self.ultimo_error = str(exc)
            self.detener()

    def detener(self):
        if self.revision is not None:
            self.root.after_cancel(self.revision)
            self.revision = None
        if self.abierta:
            self.abierta = False
            try:
                self.comando(f"close {self.ALIAS}")
            except OSError:
                pass
