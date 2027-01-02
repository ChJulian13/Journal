<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.png" />
  <img src="docs/assets/banner-light.png" alt="Journal" width="100%" />
</picture>

## Acerca de

**Journal** es un diario personal privado para Android, diseñado con **Material 3 Expressive**. Reúne tus notas, fotos, voz, dibujos, hábitos y recuerdos en un solo lugar cifrado en tu propio teléfono.

<br />

<a href="https://github.com/ChJulian13/Journal/releases/latest">
  <img src="https://img.shields.io/github/v/release/ChJulian13/Journal?logo=github&label=Release&labelColor=1a1a1a&color=468BFF" alt="Release" />
</a>
<a href="LICENSE">
  <img src="https://img.shields.io/github/license/ChJulian13/Journal?logo=gnu&label=Licencia&labelColor=1a1a1a&color=6C63FF" alt="Licencia GPL-3.0" />
</a>
<img src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white&labelColor=1a1a1a" alt="Android 10+" />
<img src="https://img.shields.io/badge/Material%203-Expressive-A694FF?logo=materialdesign&logoColor=white&labelColor=1a1a1a" alt="Material 3 Expressive" />

</div>

---

## Capturas de pantalla

<p align="center" width="100%">
  <img src="docs/screenshots/01-bienvenida.jpg" width="24%" alt="Bienvenida: Tu espacio privado, sin distracciones" />
  <img src="docs/screenshots/02-entradas.jpg" width="24%" alt="Entradas: Tu diario, a tu manera" />
  <img src="docs/screenshots/03-accesos-rapidos.jpg" width="24%" alt="Accesos rápidos: Crea en un solo toque" />
  <img src="docs/screenshots/04-editor.jpg" width="24%" alt="Editor multimedia: Texto, fotos y voz en cada nota" />
</p>
<p align="center" width="100%">
  <img src="docs/screenshots/05-herramientas.jpg" width="24%" alt="Herramientas del editor: Todo lo que necesitas para expresarte" />
  <img src="docs/screenshots/06-fondos-estilos.jpg" width="24%" alt="Fondos y estilos de nota: Dale vida con fondos y estilos" />
  <img src="docs/screenshots/07-dibujo.jpg" width="24%" alt="Dibujo libre: Dibuja y escribe a mano alzada" />
  <img src="docs/screenshots/08-habitos.jpg" width="24%" alt="Hábitos: Construye hábitos día a día" />
</p>
<p align="center" width="100%">
  <img src="docs/screenshots/09-detalle-habito.jpg" width="24%" alt="Detalle de hábito: Visualiza tu constancia y rachas" />
  <img src="docs/screenshots/10-recuerdos.jpg" width="24%" alt="Recuerdos y cápsulas: Revive tus recuerdos y cápsulas" />
  <img src="docs/screenshots/11-perfil.jpg" width="24%" alt="Perfil: Tu espacio y tu progreso en un vistazo" />
  <img src="docs/screenshots/12-privacidad.jpg" width="24%" alt="Privacidad: Cifrado, privado y a tu estilo" />
</p>

## Características

- Interfaz moderna basada en **Material 3 Expressive**, con temas, tipografías y fondos ilustrados personalizables.
- **Entradas multimedia**: texto enriquecido, listas, fotos, notas de voz, dibujo a mano alzada, ubicación en mapa y contexto de actividad opcional.
- **Vistas configurables del diario** (tarjetas, listado o cuadrícula), accesos rápidos desde el botón flotante y **dos widgets adaptables** para la pantalla de inicio: accesos rápidos de captura y **Hábitos de hoy** interactivo con progreso, rachas y check-in directo.
- **Seguimiento de hábitos** con pantalla dedicada de creación/edición, metas diarias o por cantidad, recordatorios personalizables por día, rachas con historial de calendario, mapa de constancia de 28 días y plan de acción opcional.
- **Multilenguaje completo en 6 idiomas** (Español, English, Português, Français, 日本語 y العربية con soporte RTL), con selector interno e integración con el idioma por aplicación de Android.
- **Recuerdos, cápsulas del tiempo y estadísticas** de progreso para revisar tu recorrido.
- **Reflexiones asistidas 100% en el dispositivo**, sin conexión ni envío de tus entradas a servidores externos.
- **Privacidad y seguridad**: base de datos local cifrada, bloqueo con PIN y biometría, y copias de seguridad completas en ZIP cifrado.
- **Actualizaciones integradas** directamente desde GitHub Releases.

## Descarga

Puedes descargar la versión más reciente desde **[GitHub Releases](https://github.com/ChJulian13/Journal/releases/latest)**.

1. Descarga el archivo **`Journal-public-vX.Y.Z.apk`** de la última versión.
2. Ábrelo en tu teléfono Android para instalarlo.
3. Una vez instalado, podrás comprobar e instalar nuevas versiones directamente desde **Ajustes → Actualizaciones**.

## Privacidad

- **100% en tu dispositivo**: tus entradas, hábitos, recuerdos y archivos viven en tu teléfono.
- **Cifrado local**: la base de datos y las copias exportadas están protegidas mediante cifrado.
- **Sin anuncios ni rastreo**: no incluye publicidad, analíticas ni servidores propios.

## Hecho con

- [Jetpack Compose & Material 3](https://developer.android.com/compose) — Interfaz declarativa y diseño expresivo
- [Room](https://developer.android.com/training/data-storage/room) & [SQLCipher](https://www.zetetic.net/sqlcipher/) — Persistencia local cifrada
- [Jetpack Ink](https://developer.android.com/jetpack/androidx/releases/ink) — Dibujo y escritura a mano alzada
- [Jetpack Glance](https://developer.android.com/develop/ui/compose/glance) — Widget adaptable de pantalla de inicio
- [CameraX](https://developer.android.com/media/camera/camerax) & [Media3](https://developer.android.com/media/media3) — Captura de fotos y notas de voz
- [MapLibre](https://maplibre.org/) — Mapas interactivos para ubicaciones opcionales
- [LiteRT-LM](https://ai.google.dev/edge/litert) — Reflexiones asistidas ejecutadas localmente

<details>
<summary><b>Compilar desde el código fuente</b></summary>

<br />

Requisitos: **Android Studio** reciente (soporte AGP 9.4) y **JDK 17**.

Variantes disponibles:
- `public` *(por defecto)*: compilación completamente local, sin integración de copia en la nube.
- `personal`: habilita la integración opcional de copias cifradas en la nube.

```bash
# Compilar APK debug (variante public)
./gradlew :app:assemblePublicDebug

# Ejecutar pruebas unitarias de dominio y datos
./gradlew :domain:test :data:testDebugUnitTest
```

Para firmar compilaciones `release` en local, puedes definir tus propiedades de firma en `local.properties` (ignorado por Git) o como variables de entorno.

</details>

## Licencia

Este proyecto se distribuye bajo la licencia **GNU General Public License v3.0 (GPL-3.0)**. Consulta el archivo [LICENSE](LICENSE) para más detalles.
