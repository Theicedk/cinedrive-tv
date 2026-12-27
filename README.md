# CineDrive TV (4K HDR · Google Drive · Android TV)

App nativa estilo **Plex** para **TCL Android TV / Google TV** que reproduce tus películas y series **4K UHD / HDR10 / Dolby Vision / HEVC / AV1 / MKV** directamente desde tu almacenamiento de **Google Drive**, sin necesitar una PC encendida.

## Características principales

- **Direct Play 4K en Media3 ExoPlayer**: decodificación por hardware en tu TV TCL con soporte para peticiones HTTP Range (adelanto instantáneo en archivos remux de +50 GB) y renovación automática del token OAuth si expira durante una película larga.
- **Catálogo estilo Plex automático (TMDB)**: reconoce películas y series (`S01E01`, `1x01`, carpetas de temporadas), descarga carátulas, fondos, sinopsis, calificaciones y etiquetas técnicas (`4K UHD`, `Dolby Vision`, `HDR10`, `HEVC`, `Atmos`, `REMUX`).
- **Configuración sin escribir con el control remoto (Portal QR Wi-Fi)**: escanea el código QR desde tu celular o PC (en el mismo Wi-Fi) para vincular Google Drive y TMDB cómodamente.
- **Audio y Subtítulos**: cambio de pistas de audio integradas y carga automática de subtítulos internos y externos (`.srt`, `.vtt`, `.ass`, `.ssa`) guardados en la misma carpeta de Google Drive.
- **Explorador directo de Google Drive**: navega por *Mi unidad* y *Unidades compartidas*, reproduce cualquier video al instante o elige qué carpetas indexar.
- **Progreso guardado**: sección *Continuar viendo*, estado de visto/no visto y botón de *Siguiente episodio*.

---

## Instalación en tu TV Android TCL

### Opción 1: Por USB (sin PC cerca de la TV)
1. Copia el archivo `app/build/outputs/apk/debug/app-debug.apk` (o `CineDriveTV-v1.0.0.apk`) a un pendrive USB.
2. Conecta el pendrive a tu TV TCL.
3. En la TV, abre un gestor de archivos (como *Send Files to TV* o *FX File Explorer*), selecciona el `.apk` y activa **Permitir instalación desde orígenes desconocidos** si lo solicita.

### Opción 2: Por Wi-Fi con ADB desde tu PC
1. En tu TV TCL ve a **Ajustes → Preferencias del dispositivo → Información** y pulsa 7 veces en **Compilación** para activar las *Opciones de desarrollador*.
2. Activa **Depuración por USB / Depuración de red** y anota la IP de tu TV (ej. `192.168.1.50`).
3. En tu PC ejecuta:
   ```bash
   adb connect 192.168.1.50:5555
   adb install -r CineDriveTV-v1.0.0.apk
   ```

---

## Cómo vincular Google Drive (una sola vez)

1. Entra a [Google Cloud Console](https://console.cloud.google.com/) y crea un proyecto (ej. `CineDriveTV`).
2. Ve a **APIs y servicios → Biblioteca** y habilita **Google Drive API**.
3. Ve a **Pantalla de consentimiento OAuth** (tipo *Externo*) y en **Usuarios de prueba** añade tu correo de Google.
4. Ve a **Credenciales → Crear credenciales → ID de cliente OAuth → Aplicación de escritorio (Desktop app)** y copia tu **Client ID** y **Client Secret**.
5. Abre **CineDrive TV** en tu televisor TCL, escanea el **código QR** con tu celular o PC, pega tu Client ID / Secret y completa la autorización.
6. *(Opcional)* Crea una clave gratuita en [TMDB API](https://www.themoviedb.org/settings/api) y pégala en el mismo portal QR para tener carátulas y sinopsis en español.

## Controles en el reproductor 4K

- **OK / Play-Pausa**: pausar / reanudar y mostrar controles.
- **Izquierda / Derecha**: retroceder o adelantar 10 segundos.
- **Arriba / Abajo**: abrir menú de **Audio**, **Subtítulos**, **Velocidad** e **Info 4K** (resolución, códec, HDR, FPS y buffer en vivo).
- **Atrás**: cerrar menú / salir guardando tu progreso.
