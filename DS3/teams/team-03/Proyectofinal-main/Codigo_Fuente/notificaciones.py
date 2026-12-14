"""Avisos de la partida, historial y adaptación del registro actual de Java."""

from collections import deque
from datetime import datetime
import re
import tkinter as tk
import unicodedata


TIPOS = {
    "movimiento": ("Movimiento", "➜", "#9acfff", "#14273a"),
    "carta": ("Cartas", "▤", "#c8beff", "#241f37"),
    "tratamiento": ("Tratamiento", "+", "#a3e1c1", "#163027"),
    "centro": ("Estación de investigación", "⌂", "#e7d1a3", "#302a1e"),
    "infeccion": ("Infección", "●", "#f1c47d", "#352b1d"),
    "proteccion": ("Protección", "◇", "#a6e4e4", "#173032"),
    "brote": ("¡Brote!", "!", "#ffb1a4", "#3a2024"),
    "epidemia": ("¡Epidemia!", "!", "#ff959f", "#401e2d"),
    "cura": ("Cura descubierta", "+", "#a4edc4", "#17372d"),
    "erradicacion": ("Enfermedad erradicada", "✓", "#c5f0a7", "#24351d"),
    "error": ("Revisa la acción", "!", "#ffd999", "#352b1e"),
    "turno": ("Nuevo turno", "➜", "#c2d7f1", "#1b2b3c"),
    "victoria": ("¡Victoria!", "★", "#ffe3a1", "#332d1e"),
    "derrota": ("Partida terminada", "!", "#ffb7bb", "#382027"),
    "info": ("Partida", "i", "#c4d6eb", "#1d2a3a"),
}


def localizar_ciudad(texto, nombres):
    for nombre in sorted(nombres, key=len, reverse=True):
        patron = r"(?<!\w)" + re.escape(nombre) + r"(?!\w)"
        if re.search(patron, texto, re.IGNORECASE):
            return nombre
    return None


def clasificar_registro(texto):
    """Reconoce resultados del motor existente y excluye menús y listados."""
    normal = "".join(
        c for c in unicodedata.normalize("NFD", texto.casefold())
        if unicodedata.category(c) != "Mn"
    ).strip()
    if "ha sido erradicada" in normal:
        return "erradicacion"
    if "esta erradicada:" in normal:
        return "proteccion"
    if normal.startswith("no quedan cubos"):
        return "error"
    if "alerta de epidemia" in normal:
        return "epidemia"
    if re.match(r"^\*+\s*[¡!]*brote en\b", normal):
        return "brote"
    if "cura descubierta" in normal:
        return "cura"
    if " se ha movido a " in normal:
        return "movimiento"
    if normal.startswith("turno de:"):
        return "turno"
    if normal.startswith("carta robada:"):
        return None if "[epidemia]" in normal else "carta"
    if " recibio la carta " in normal or normal.startswith(("carta descartada:", "descartaste:")):
        return "carta"
    if normal.startswith("[proteccion activa]"):
        return "proteccion"
    if "se ha construido un centro" in normal or "centro de investigacion reposicionado" in normal:
        return "centro"
    if re.search(r"se (removio|removieron|retiraron)\b", normal):
        return "tratamiento"
    if normal.startswith("¡infeccion!") or re.search(r" recibe 1 cubo (?:azul|amarillo|negro|rojo)?\s*\(ahora tiene ", normal):
        return "infeccion"
    if "noche tranquila activada" in normal:
        return "proteccion"
    if re.match(
        r"^(entrada invalida|movimiento invalido|carta invalida|color invalido|"
        r"opcion invalida|opcion fuera|indice invalido|indice de .+ invalido|"
        r"seleccion de .+ invalida|ciudad no encontrada|como cientifica, necesitas\b|necesitas\b|debes\b|"
        r"no (hay|posees|tienes|puedes)\b|ambos jugadores deben|"
        r"elige una carta|la carta debe|ya se descubrio la cura)",
        normal,
    ):
        return "error"
    return None


class PanelNotificaciones(tk.Frame):
    DURACION_MS = 2700

    def __init__(self, parent, sonidos, al_mostrar=None):
        super().__init__(parent, bg="#1d2a3a", highlightthickness=1,
                         highlightbackground="#3e536b")
        self.sonidos = sonidos
        self.al_mostrar = al_mostrar
        self.pendientes = deque()
        self.historial = deque(maxlen=300)
        self.actual = None
        self.temporizador = None
        self.terminal = False
        self.ventana_historial = None
        self.columna = tk.Frame(self, bg=self.cget("bg"), padx=11, pady=7)
        self.columna.pack(side="left", fill="both", expand=True)
        self.titulo = tk.Label(self.columna, text="ÚLTIMO EVENTO", anchor="w",
                               font=("Segoe UI", 9, "bold"), bg=self.cget("bg"), fg="#c4d6eb")
        self.titulo.pack(fill="x")
        self.mensaje = tk.Label(self.columna, text="Esperando el inicio de la partida…",
                                anchor="w", justify="left", font=("Segoe UI", 10),
                                bg=self.cget("bg"), fg="#eef3fa", wraplength=650)
        self.mensaje.pack(fill="x", pady=(2, 0))
        self.lateral = tk.Frame(self, bg=self.cget("bg"), padx=10)
        self.lateral.pack(side="right", fill="y")
        self.contador = tk.Label(self.lateral, text="", font=("Segoe UI", 8),
                                 bg=self.cget("bg"), fg="#bdc9d6")
        self.contador.pack(pady=(5, 2))
        tk.Button(self.lateral, text="Historial", command=self.abrir_historial,
                  font=("Segoe UI", 9), bg="#23354a", fg="#f1f4f8",
                  activebackground="#304761", activeforeground="#ffffff",
                  relief="flat", cursor="hand2", padx=10).pack()
        self.columna.bind("<Configure>", self.ajustar_ancho)

    def ajustar_ancho(self, event):
        self.mensaje.configure(wraplength=max(160, event.width - 22))

    def agregar(self, tipo, mensaje, terminal=False, ciudad=None):
        if self.terminal or not mensaje.strip():
            return
        tipo = tipo if tipo in TIPOS else "info"
        aviso = {"tipo": tipo, "texto": mensaje.strip(), "cantidad": 1,
                 "ciudades": [ciudad] if ciudad else [],
                 "hora": datetime.now().strftime("%H:%M:%S")}
        self.historial.append({**aviso, "ciudades": aviso["ciudades"].copy()})
        self.actualizar_historial()
        if terminal:
            self.terminal = True
            self.pendientes.clear()
            self.cancelar_temporizador()
            self.presentar(aviso)
            self.actualizar_contador()
            return

        # Una fase puede producir muchas infecciones. Se conserva el detalle en
        # el historial y se muestra un solo resumen para cada grupo consecutivo.
        if self.pendientes and tipo in ("infeccion", "carta"):
            ultimo = self.pendientes[-1]
            if ultimo["tipo"] == tipo:
                ultimo["cantidad"] += 1
                ultimo["texto"] = aviso["texto"]
                for nombre in aviso["ciudades"]:
                    if nombre not in ultimo["ciudades"]:
                        ultimo["ciudades"].append(nombre)
                self.actualizar_contador()
                return
        self.pendientes.append(aviso)
        if self.temporizador is None:
            self.siguiente()
        self.actualizar_contador()

    def siguiente(self):
        self.temporizador = None
        if self.pendientes:
            self.presentar(self.pendientes.popleft())
            self.temporizador = self.after(self.DURACION_MS, self.siguiente)
        self.actualizar_contador()

    def presentar(self, aviso):
        self.actual = aviso
        titulo, icono, color, fondo = TIPOS[aviso["tipo"]]
        mensaje = aviso["texto"]
        if aviso["cantidad"] > 1:
            mensaje = f"{aviso['cantidad']} avisos de {titulo.lower()}. Último: {mensaje}"
        self.configure(bg=fondo, highlightbackground=color)
        for widget in (self.columna, self.lateral, self.titulo, self.mensaje, self.contador):
            widget.configure(bg=fondo)
        self.titulo.configure(text=f"{icono}  {titulo.upper()}", fg=color)
        self.mensaje.configure(text=mensaje)
        self.sonidos.reproducir(aviso["tipo"])
        if self.al_mostrar is not None:
            self.al_mostrar(aviso)

    def actualizar_contador(self):
        cantidad = len(self.pendientes)
        self.contador.configure(text=f"Avisos pendientes: {cantidad}" if cantidad else "")

    def abrir_historial(self):
        if self.ventana_historial is not None and self.ventana_historial.winfo_exists():
            self.ventana_historial.lift()
            return
        self.ventana_historial = tk.Toplevel(self)
        self.ventana_historial.title("Pandemic · Historial de avisos")
        self.ventana_historial.geometry("640x380")
        self.ventana_historial.transient(self.winfo_toplevel())
        self.texto_historial = tk.Text(self.ventana_historial, bg="#131820", fg="#f1f4f8",
                                       font=("Segoe UI", 10), wrap="word", padx=14, pady=12,
                                       relief="flat", state="disabled")
        scroll = tk.Scrollbar(self.ventana_historial, command=self.texto_historial.yview)
        self.texto_historial.configure(yscrollcommand=scroll.set)
        scroll.pack(side="right", fill="y")
        self.texto_historial.pack(fill="both", expand=True)
        for tipo, (_, _, color, _) in TIPOS.items():
            self.texto_historial.tag_configure(tipo, foreground=color)
        self.actualizar_historial()

    def actualizar_historial(self):
        if self.ventana_historial is None or not self.ventana_historial.winfo_exists():
            return
        self.texto_historial.configure(state="normal")
        self.texto_historial.delete("1.0", "end")
        for aviso in self.historial:
            titulo = TIPOS[aviso["tipo"]][0]
            self.texto_historial.insert(
                "end", f"{aviso['hora']} · {titulo}\n{aviso['texto']}\n\n", aviso["tipo"],
            )
        self.texto_historial.see("end")
        self.texto_historial.configure(state="disabled")

    def cancelar_temporizador(self):
        if self.temporizador is not None:
            self.after_cancel(self.temporizador)
            self.temporizador = None

    def destroy(self):
        self.cancelar_temporizador()
        self.sonidos.detener()
        if self.ventana_historial is not None and self.ventana_historial.winfo_exists():
            self.ventana_historial.destroy()
        super().destroy()
