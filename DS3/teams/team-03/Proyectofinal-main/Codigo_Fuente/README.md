# Pandemic — Entrega final

Adaptación académica para **2 o 3 jugadores locales**, con motor Java e interfaz Python/Tkinter. Versión **3.0, 13 de diciembre de 2026**.

**Autores:** Samuel Sierra Garrido, Suly Tatiana Ortiz Bucuru y Jesús Eduardo Murillo. Universidad Nacional de Colombia, Estructuras de Datos, docente Sebastián Yepes García, semestre 2026-2.

**Repositorio final:** <https://github.com/Allobatess/Proyectofinal>.
Base revisada: commit `4a9ec0b92f074fa43b2ec19dfe91c88894e8a0c2`, coincidente en contenido textual con el ZIP suministrado. Las correcciones de este paquete deben copiarse a `Codigo_Fuente` y publicarse para que GitHub coincida con el informe. `SHA256SUMS.txt` identifica las fuentes evaluadas.

## Abrir el juego

En Windows de 64 bits abre **Pandemic-Final.exe** del paquete de entrega. Incluye Python, Tk, Java, el motor y los audios; no exige instalaciones adicionales. Elige jugadores y dificultad y pulsa **Nueva partida**.

Selecciona una acción y pulsa **Ejecutar**. Cada turno ofrece cuatro acciones. **Terminar acciones** resuelve el robo y la infección. Selecciona ciudades para consultar sus conexiones; puedes filtrar, abrir la lista por color y ampliar el mapa. **Mano, equipo y registro** permite consultar cartas y roles; **Historial** conserva hasta 300 avisos. El registro detallado limita su tamaño a unas 3000 líneas.

Las tarjetas muestran reserva, cura y erradicación por color. Una reserva de tres cubos o menos se destaca. Se muestran dificultad, cartas restantes, pista de infección, brotes y centros. El final explica su causa.

**Sonido** permite ajustar música, silenciarla y activar los avisos independientemente. Hay quince melodías distintas; los ajustes se guardan en `%LOCALAPPDATA%\Pandemic\preferencias.json`. Las infecciones y los brotes activan halos en ambos mapas.

## Estructuras y reglas

- 48 ciudades y 93 conexiones no dirigidas; matriz de adyacencia de 48 × 48.
- Tabla hash propia de 67 cubetas, base 31 y encadenamiento separado. Las claves eliminan espacios exteriores y usan minúsculas independientes del idioma; conservan las tildes.
- Arreglo fijo alfabético con las mismas referencias que el hash. `AVL.java` se conserva como alternativa histórica y experimental; no se utiliza en la partida final.
- Pilas fijas para mazos, cola enlazada y marcas por ID para brotes.
- Cuatro contadores por ciudad, reserva de 24 por color, curas y erradicación. Victoria con cuatro curas; derrota por ocho brotes, reserva insuficiente o falta de dos cartas para robar.
- Dificultades introductoria, estándar y heroica: 4, 5 y 6 epidemias distribuidas en bloques. Pista de infección: `2, 2, 2, 3, 3, 4, 4`.
- Epidemia: avanzar pista, robar del fondo, infectar e intensificar el descarte sobre el mazo.

## Desarrollar y compilar

Usa Python 3.12 de 64 bits con Tkinter y un **JDK 21 o posterior** con `javac`, `jar` y `jlink`. Solo el empaquetado exige PyInstaller. Las pruebas usan bibliotecas estándar; Pillow es opcional para guardar capturas.

```powershell
python -m pip install -r requirements-build.txt
.\Compilar.ps1 -Jdk 'C:\ruta\al\jdk-21'
```

El EXE queda en `dist\Pandemic.exe`. Para probar las fuentes:

```powershell
.\Compilar.ps1 -Jdk 'C:\ruta\al\jdk-21' -SoloMotor
python .\pandemic.py
```

Consola: `.\runtime\bin\java.exe -cp motor.jar juego.Main`. El paquete incluye el runtime Temurin 21.0.13+9 y sus avisos en `runtime/legal`. Si no existe `runtime`, el script lo crea con `jlink`. El destino Java es `--release 17`. Ambos scripts admiten `-Python 'C:\ruta\python.exe'`.

`src/` contiene las reglas. `pandemic.py` gestiona ventana y comunicación; `tablero.py`, mapa; `notificaciones.py`, avisos; `musica.py` y `sonidos.py`, audio; `preferencias.py`, persistencia; `autoprueba.py`, comprobación del EXE. Java y Python intercambian líneas UTF-8 y mensajes JSON con prefijo `@P `.

## Reproducir pruebas y mediciones

```powershell
.\Pruebas.ps1 -Jdk 'C:\ruta\al\jdk-21' -Medir
python tests\pruebas_ejecutable.py '..\Pandemic-Final.exe'
```

`-SinInterfaz` omite las dos suites Tkinter cuando no hay escritorio. Las pruebas de preferencias usan rutas temporales y no modifican los ajustes habituales.

Resultado de la revisión: **28/28 casos Java**, **dos suites gráficas**, **3/3 partidas automáticas** por protocolo y **una autoprueba del EXE independiente** aprobados. Los registros y la captura están en `evidencias/`.

Los casos comprueban estructuras, colisiones, grafo, reservas, propagación por color, ciclos, curas, roles, centros, finales, dificultad, pista, fondo e intensificación. Las suites gráficas verifican movimiento real, rechazo de cura, avisos, música, historial, persistencia, archivos inválidos y animaciones. Las partidas automáticas terminan las acciones sin combatir infecciones: verifican protocolo e invariantes hasta la derrota, no la dificultad estadística.

`MedicionesEntrega3.java` genera `evidencias/mediciones.csv`: 10 000 búsquedas, 50 % presentes, semilla `20261213 + n`, tres calentamientos y siete lotes. El CSV registra mediana y cuartiles en ns/operación. La comparación de grafos usa 100 000 operaciones y semilla 42. La construcción queda fuera del tiempo medido.

## Correcciones de cierre

Se repararon seis declaraciones `List>` que impedían compilar, se recuperaron las mejoras de interfaz y se integraron los campos por color. Se corrigieron la extracción de epidemia desde el fondo, la pista de infección, la detención inmediata tras derrota, el robo de dos cartas y el tratamiento de colores curados. Se añadieron dificultad variable, normalización independiente del idioma, aislamiento de ciudades entre partidas y empaquetado de los sonidos. El informe detalla las pruebas y los costos del código final.

## Limitaciones y recursos

Partidas locales para dos o tres personas, sin red ni guardado/restauración. Los eventos se ofrecen durante la selección de acciones: no se implementan todas las ventanas de interrupción del juego físico. La condición de victoria se comprueba en Java; no se automatiza una victoria completa mediante la interfaz. La tabla hash no se redimensiona porque el directorio contiene 48 ciudades; las colisiones adversas conservan un peor caso lineal. El mapa es esquemático y puede ampliarse. El audio usa Windows.

Las mediciones corresponden a un equipo y una JVM, sin JMH ni procesos múltiples. Las partidas usan azar no fijado; los casos controlados sustituyen los estados necesarios.

La pista `musica_menu.mp3` fue suministrada por el equipo y figura en la documentación anterior como «Alexander Perls – STORM – toohappyy»; este paquete no acredita una licencia comercial de esa pista. Los quince avisos WAV son síntesis original. Pandemic y sus reglas pertenecen a sus titulares; este es un proyecto académico.

## Entrega al curso

La consigna exige incorporar las fuentes a <https://github.com/byepesg/DS-262> siguiendo `CONTRIBUTING.md`. El paquete no afirma que exista un pull request de la versión corregida. Publica la misma versión con README, pruebas, referencias e informe.

Se utilizó asistencia de IA (OpenAI Codex) en integración de interfaz, revisión, pruebas, empaquetado y redacción. Los integrantes deben revisar el código y conocer las decisiones para la sustentación.
