# CineDriveTV — Guía de Diseño e Integración de Assets SVG

Este documento define el sistema de diseño (modo oscuro natural/fungi) y el catálogo exacto de archivos SVG ubicados en `./assets/` para integrarlos correctamente en el frontend de **CineDriveTV**.

---

## 1. Dirección de Arte y Tokens de Diseño

La interfaz utiliza una estética **oscura, orgánica y botánica** (sin elementos neón ni mágicos), inspirada en un bosque nocturno con acentos cálidos en terracota.

### Paleta de Colores (CSS Variables recomendadas)
```css
:root {
  --bg-base: #121B15;          /* Fondo principal de la app */
  --bg-surface: #18241D;       /* Tarjetas, modales y contenedores */
  --bg-elevated: #1B2B21;      /* Inputs, pills, elementos interactivos */
  --border-subtle: #2D4234;    /* Bordes de tarjetas y divisores */
  --accent-moss: #456247;      /* Acentos secundarios, badges, hovers suaves */
  --accent-sage: #6C8B6E;      /* Detalles botánicos, íconos secundarios */
  --accent-terracotta: #D4653B;/* CTA principal, estados activos, barra de progreso */
  --text-primary: #E2EAE4;     /* Títulos y texto principal */
  --text-warm: #E8D8C3;        /* Detalles claros y acentos suaves */
}
```

### Tipografía
- **Títulos / Encabezados:** `Quicksand` (pesos 600, 700)
- **Cuerpo / UI / Metadatos:** `Inter` (pesos 400, 500, 600, 700)

---

## 2. Reglas Técnicas de Integración para el Agente

1. **Íconos con `currentColor`:** Los archivos marcados como `currentColor` **NO deben cargarse con `<img src="...">`** si se requiere cambiar su color en hover/activo. Deben renderizarse **inline** (componente SVG, `vite-plugin-svgr`, o inyección directa) para que hereden la propiedad `color` de CSS (`#E2EAE4` por defecto, `#D4653B` en estado activo/foco).
2. **Assets con colores fijos:** Las ilustraciones, badges, logo, avatar, placeholder y loader ya traen la paleta incrustada. Pueden usarse con `<img>` o inline.
3. **Capas decorativas de fondo:** Los archivos `6.fondo_repetible.svg` y `7.decoracion_esquina_botanica.svg` deben llevar siempre `pointer-events: none; user-select: none;` para no bloquear clics ni navegación.
4. **Aclaración importante sobre dos nombres de archivo:**
   - `2.iconos_interfaz.svg` **NO es un sprite sheet**; contiene únicamente el ícono individual de **Inicio / Biblioteca (hongo minimalista)**.
   - `11.controles_reproductor_video.svg` **NO es un sprite sheet**; contiene únicamente el ícono individual de **Pausa**.

---

## 3. Catálogo de Assets (`./assets/`)

### Identidad y Perfil
| Archivo | Qué es | Color | `viewBox` | Dónde y cómo integrarlo |
| :--- | :--- | :--- | :--- | :--- |
| `1.logo_principal.svg` | Logo oficial (sombrero de hongo terracota + triángulo Play). | Fijo | `0 0 64 64` | Navbar superior izquierdo (32–40px), pantalla de login y favicon. |
| `20.avatar_usuario_defecto.svg` | Avatar circular con silueta de hongo. | Fijo | `0 0 48 48` | Esquina superior derecha (perfil de usuario) como fallback si la cuenta de Google no devuelve foto. |

### Íconos de Navegación y UI (`24x24` — usar inline)
| Archivo | Qué es | Color | `viewBox` | Dónde y cómo integrarlo |
| :--- | :--- | :--- | :--- | :--- |
| `2.iconos_interfaz.svg` | Ícono de **Inicio / Biblioteca** (hongo minimalista). | `currentColor` | `0 0 24 24` | Barra de navegación (tab principal "Biblioteca" / "Inicio"). |
| `3.carpeta_drive_organica.svg` | Ícono de **Carpeta con hoja**. | `currentColor` | `0 0 24 24` | Sección de carpetas de Google Drive y pestaña "Drive" / "Mis Carpetas". |
| `4.reproducir_anillo_esporas.svg` | Ícono **Play** rodeado de anillo punteado de esporas. | `currentColor` | `0 0 24 24` | Botón principal de reproducción en tarjetas hero ("Continuar viendo") y controles del player. |
| `5.buscar_en_bosque.svg` | Ícono de **Búsqueda** (lupa con brote). | `currentColor` | `0 0 24 24` | Input de búsqueda de películas/carpetas y tab "Buscar". |

### Fondos, Decoración y Estructura
| Archivo | Qué es | Color | `viewBox` / Tamaño | Dónde y cómo integrarlo |
| :--- | :--- | :--- | :--- | :--- |
| `6.fondo_repetible.svg` | Patrón *seamless* oscuro (`#121B15`) con hongos, helechos y esporas sutiles. | Fijo | `100% x 100%` (pattern `140x140`) | Fondo global fijo de la app (`position: fixed; inset: 0; z-index: -1; pointer-events: none;`). |
| `7.decoracion_esquina_botanica.svg` | Ilustración *line-art* de helecho y hongo en baja opacidad. | Fijo | `0 0 200 200` | Decoración fija en esquina inferior izquierda o derecha (`position: fixed; bottom: 0; left: 0; z-index: 0; pointer-events: none;`). Puede espejarse con `transform: scaleX(-1)` para la esquina opuesta. |
| `8.ilustracion_editorial.svg` | Ilustración botánica de grupo de hongos y musgo. | Fijo | `0 0 220 150` | *Empty states* (carpeta de Drive vacía, sin resultados de búsqueda, sin conexión) o cabecera de bienvenida. |
| `9.separador_de_secciones.svg` | Divisor horizontal con nodo central tipo micelio. | Fijo | `0 0 400 24` | Reemplazo de `<hr>` entre secciones principales (ej. entre "Continuar viendo" y "Carpetas de Drive"). Usar con `width: 100%; height: 24px;`. |

### Estados de Carga y Reproductor de Video
| Archivo | Qué es | Color | `viewBox` | Dónde y cómo integrarlo |
| :--- | :--- | :--- | :--- | :--- |
| `10.loader_animado_anillo_esporas.svg` | **Loader animado nativo** (esporas giratorias + hongo con pulso). | Fijo | `0 0 64 64` | *Buffering* del reproductor de video y carga inicial de carpetas de Drive. **No requiere CSS extra** (usa `<animateTransform>` y `<animate>`). |
| `11.controles_reproductor_video.svg` | Ícono de **Pausa** (barras con bordes redondeados). | `currentColor` | `0 0 24 24` | Botón central Play/Pause del reproductor cuando el video está reproduciéndose. |
| `12.retroceder_10s.svg` | Ícono **Retroceder 10 segundos**. | `currentColor` | `0 0 24 24` | Controles del reproductor (a la izquierda del botón Play/Pause). |
| `13.adelantar_10s.svg` | Ícono **Adelantar 10 segundos**. | `currentColor` | `0 0 24 24` | Controles del reproductor (a la derecha del botón Play/Pause). |
| `14.subtitulos_cc.svg` | Ícono de **Subtítulos (CC)**. | `currentColor` | `0 0 24 24` | Barra de controles del reproductor y botón de selección de pistas de subtítulos (`.srt` / `.vtt`). |
| `15.audio_volumen.svg` | Ícono de **Audio / Volumen**. | `currentColor` | `0 0 24 24` | Control de volumen y selector de pistas de audio del reproductor. |
| `16.pantalla_completa.svg` | Ícono de **Pantalla completa**. | `currentColor` | `0 0 24 24` | Extremo derecho de la barra de controles del reproductor. |

### Metadatos, Badges y Fallbacks de Películas
| Archivo | Qué es | Color | `viewBox` | Dónde y cómo integrarlo |
| :--- | :--- | :--- | :--- | :--- |
| `17.insignia_calidad_4k_mkv.svg` | Badge pill con texto `4K • MKV` y punto terracota. | Fijo | `0 0 96 26` | Ficha de detalles de la película o barra superior del reproductor para indicar calidad/formato del archivo. |
| `18.badge_drive_sync.svg` | Badge pill `Drive Activo` con ícono minimalista de Drive. | Fijo | `0 0 116 26` | Header principal o vista de perfil para confirmar que la sesión con Google Drive está conectada. |
| `19.placeholder_caratula.svg` | Póster genérico oscuro con hongo y Play (**ratio 2:3**). | Fijo | `0 0 200 300` | Imagen fallback (`onError` o mientras carga) en las tarjetas de películas cuando un archivo de Drive no tiene carátula asociada. |

---

## 4. Checklist de Implementación Sugerido

- [ ] Definir las variables CSS de la sección 1 en el archivo de estilos global.
- [ ] Montar `6.fondo_repetible.svg` como fondo base fijo y `7.decoracion_esquina_botanica.svg` en la esquina inferior con `pointer-events: none`.
- [ ] Crear un componente reutilizable `<Icon />` (o importar inline) para los 10 íconos que dependen de `currentColor` (`2`, `3`, `4`, `5`, `11`, `12`, `13`, `14`, `15`, `16`).
- [ ] Aplicar `19.placeholder_caratula.svg` como fallback en todas las tarjetas de películas y `10.loader_animado_anillo_esporas.svg` en los estados de *loading* / *buffering*.
- [ ] Usar `8.ilustracion_editorial.svg` en los *empty states* y `9.separador_de_secciones.svg` para dividir bloques de contenido.