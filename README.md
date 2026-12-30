<div align="center">

# Journal

**Tu diario personal privado, offline-first y con diseño Material 3 Expressive para Android.**

![Plataforma](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.12.00-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Expressive%201.5.0-6750A4)
![Licencia](https://img.shields.io/badge/Licencia-GPL--3.0-blue.svg)
![Releases](https://img.shields.io/github/v/release/ChJulian13/Journal?label=Release&color=informational)

</div>

---

## Descripción general

**Journal** es una aplicación nativa de diario personal para Android pensada para escribir, dibujar, registrar hábitos y conservar recuerdos en un entorno **100% local, cifrado y sin rastreo**. No requiere servidores propios, no incluye telemetría ni publicidad, y todos los datos permanecen bajo tu control en el dispositivo.

---

## Capturas de pantalla

Las capturas de pantalla de la aplicación se organizan en [`docs/screenshots/`](docs/screenshots/README.md).

<!-- Descomenta esta tabla cuando agregues las imágenes en docs/screenshots/
<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01-entradas.png" width="220" alt="Pantalla principal de entradas" /><br />
      <sub><b>Entradas</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02-editor.png" width="220" alt="Editor multimedia" /><br />
      <sub><b>Editor</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/03-dibujo.png" width="220" alt="Lienzo de dibujo" /><br />
      <sub><b>Dibujo libre</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/04-habitos.png" width="220" alt="Seguimiento de hábitos" /><br />
      <sub><b>Hábitos</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/05-recuerdos.png" width="220" alt="Recuerdos y cápsulas" /><br />
      <sub><b>Recuerdos</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/06-ajustes.png" width="220" alt="Ajustes y privacidad" /><br />
      <sub><b>Ajustes</b></sub>
    </td>
  </tr>
</table>
-->

---

## Características principales

- **Diario multimedia completo**
  - Entradas con texto enriquecido, listas, diseños alineables, colores, fondos ilustrados y tipografías personalizables.
  - Captura de fotos con **CameraX** (con opción para guardarlas también en el dispositivo) y galería integrada.
  - Grabación y reproducción de notas de voz con **Media3**.
  - Lienzo de dibujo a mano alzada con **Jetpack Ink** (pinceles, borrador y deshacer/rehacer).
  - Ubicación opcional en mapas interactivos con **MapLibre** y contexto de actividad opcional mediante **Health Connect**.
- **Vistas personalizables y accesos rápidos**
  - Elige cómo visualizar tus entradas en la pantalla principal: tarjetas, listado o cuadrícula escalonada.
  - Botón flotante con atajos rápidos para crear entradas de texto, audio, lista, foto o dibujo, además de la opción de abrir directamente una entrada nueva al iniciar la app.
- **Seguimiento de hábitos**
  - Hábitos de completar o por cantidad diaria, con edición de horario que preserva el historial de rachas.
  - Detalle de constancia de los últimos 28 días, mejor racha y plan de acción opcional.
- **Recuerdos, cápsulas y progreso**
  - Cápsulas del tiempo, recuerdos destacados y métricas de progreso para revisar tu evolución.
- **Reflexiones asistidas en el dispositivo**
  - Generación de sugerencias y apoyo de reflexión ejecutada localmente con **LiteRT-LM**, sin enviar tus entradas a servicios externos.
- **Privacidad y seguridad**
  - Base de datos local cifrada con **Room + SQLCipher**.
  - Bloqueo de la aplicación mediante **PIN** y **autenticación biométrica**.
  - Exportación e importación de copias de seguridad completas en formato **ZIP cifrado**.
- **Widget adaptable**
  - Widget para la pantalla de inicio construido con **Jetpack Glance** y adaptable al tamaño elegido.
- **Actualizaciones integradas**
  - Comprobación y descarga de nuevas versiones desde **GitHub Releases**, respetando la variante instalada (`public` o `personal`).

---

## Arquitectura

El proyecto sigue **Clean Architecture** en una estructura multimódulo con separación clara entre dominio puro, capa de datos, sistema de diseño y funcionalidades independientes:

| Módulo | Responsabilidad |
| :--- | :--- |
| `:app` | Punto de entrada, shell de navegación (Navigation 3), inyección de dependencias global y configuración de variantes (`public` / `personal`). |
| `:core` | Primitivas compartidas, resultados, despacho de corrutinas, reloj y banderas de configuración. |
| `:domain` | Modelos de dominio, contratos de repositorios y casos de uso en Kotlin puro. |
| `:data` | Base de datos local cifrada (Room + SQLCipher), DataStore, repositorios, exportación/importación ZIP, copias programadas y actualizador. |
| `:design-system` | Tema Material 3 Expressive, tipografías, fondos, componentes reutilizables y utilidades visuales. |
| `:feature:entries` | Pantalla principal del diario, vistas personalizables, selección múltiple y búsqueda. |
| `:feature:editor` | Editor multimedia de entradas (texto, listas, fotos, audio, ubicación, estilo y fondos). |
| `:feature:ink` | Superficie de dibujo libre y selección de pinceles con Jetpack Ink. |
| `:feature:habits` | Gestión de hábitos, progreso diario, historial de rachas y plan de acción. |
| `:feature:memories` | Recuerdos y cápsulas del tiempo. |
| `:feature:progress` | Estadísticas y resumen de progreso del usuario. |
| `:feature:profile` | Perfil local y resumen de actividad. |
| `:feature:ai` | Reflexiones y asistencia local en el dispositivo con LiteRT-LM. |
| `:feature:security` | Bloqueo por PIN, biometría y manejo de sesiones bloqueadas. |
| `:feature:settings` | Ajustes de personalización, privacidad, copias de seguridad y actualizaciones integradas. |
| `:feature:widget` | Widget adaptable de pantalla de inicio con Jetpack Glance. |

---

## Stack tecnológico

| Área | Tecnologías y versiones |
| :--- | :--- |
| **Lenguaje y build** | Kotlin `2.4.20`, AGP `9.4.0`, KSP `2.3.12`, JDK 17 |
| **SDK Android** | `minSdk 29` (Android 10), `compileSdk 37.2`, `targetSdk 37` |
| **Interfaz** | Jetpack Compose (BOM `2026.12.00`), Material 3 Expressive `1.5.0`, Adaptive `1.3.0` |
| **Navegación** | Navigation 3 `1.2.2`, Navigation Event `1.0.0` |
| **DI** | Hilt `2.61` |
| **Persistencia y cifrado** | Room `2.8.5`, SQLCipher `4.22.0`, DataStore Preferences `1.2.0` |
| **Seguridad** | AndroidX Biometric `1.4.0`, Credential Manager `1.6.0` |
| **Multimedia y contexto** | CameraX `1.7.0`, Media3 `1.11.2`, Coil `3.7.0`, MapLibre `13.8.1`, Health Connect `1.1.0` |
| **Dibujo y widgets** | Jetpack Ink `1.0.0`, Jetpack Glance `1.2.0` |
| **IA local y tareas** | LiteRT-LM `0.20.0`, WorkManager `2.11.0` |

---

## Instalación y compilación

### Descarga directa (APK)

Puedes descargar la versión más reciente desde la sección de lanzamientos:

- [Último Release en GitHub](https://github.com/ChJulian13/Journal/releases/latest)

### Compilación desde el código fuente

#### Requisitos
- **Android Studio** reciente con soporte para AGP `9.4.0`
- **JDK 17**
- **Android SDK** con `compileSdk 37.2`

#### Variantes disponibles
- `public` *(por defecto)*: compilación completamente local, sin integración de copia en la nube (`CLOUD_BACKUP_ENABLED = false`).
- `personal`: habilita la integración opcional de copias cifradas en la nube (`CLOUD_BACKUP_ENABLED = true`).

#### Comandos útiles

```bash
# Compilar APK debug (variante public)
./gradlew :app:assemblePublicDebug

# Compilar APK release (variante public)
./gradlew :app:assemblePublicRelease

# Ejecutar pruebas unitarias de dominio y datos
./gradlew :domain:test :data:testDebugUnitTest
```

#### Firma de release (opcional)

Para generar binarios `release` firmados localmente, define las siguientes propiedades en tu archivo local `local.properties` (ignorado por Git) o como variables de entorno:

```properties
RELEASE_STORE_FILE=/ruta/a/tu/keystore.jks
RELEASE_STORE_PASSWORD=tu_contraseña
RELEASE_KEY_ALIAS=tu_alias
RELEASE_KEY_PASSWORD=tu_contraseña_de_clave
```

> Nunca subas archivos `.jks`, `.keystore` ni credenciales al repositorio.

---

## Licencia

Este proyecto se distribuye bajo la licencia **GNU General Public License v3.0 (GPL-3.0)**. Consulta el archivo [LICENSE](LICENSE) para conocer el texto completo.
