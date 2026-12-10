# Foxtro

**Copiloto de rampa para leer LIR de llegada y calcular el equipo GSE exacto en LIM.**

Foxtro es una app Android offline-first para supervisores y agentes de rampa de **Talma / LAP** en el Aeropuerto Internacional Jorge Chávez (LIM). Interpreta LIR, CPM/LDM, CARGO BRD y descargas de Air Canada, KLM, Air France y Delta, y traduce cada documento a porta-palets, dollys y carretas bulk listos para posicionar en la PEA.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Release](https://img.shields.io/badge/release-v2.1.1-38BDF8)](../../releases/tag/v2.1.1)
[![Offline](https://img.shields.io/badge/OCR-100%25%20offline-22C55E)](#privacidad)

## Capturas

| Inicio | Resultado AC0088 |
| :---: | :---: |
| ![Inicio](docs/screenshots/home.png) | ![AC0088](docs/screenshots/result-ac0088.png) |

| Equipos y stock | Historial |
| :---: | :---: |
| ![Equipos](docs/screenshots/equipment.png) | ![Historial](docs/screenshots/history.png) |

## Qué resuelve

- **Lectura de LIR de llegada** desde PDF nativo, foto de cámara, galería o texto pegado.
- **OCR ML Kit empaquetado** dentro del APK: no descarga modelos ni requiere internet.
- **Modo reforzado para fotos borrosas**: contraste, escala y enfoque automáticos; se queda con la lectura de mayor señal operativa.
- **Cálculo GSE exacto** con reglas de estación Talma / LAP.
- **Pestaña PJ** para controlar al personal de rampa por turno: presencia, descanso, código de refrigerío con hora elegida, vuelo, PEA/carga, mandados y notas con historial diario local.
- **Consulta SIATA** del tablero público de Talma: vincula cada integrante por DNI o apellidos y trae su turno, situación (presente, tarde, falta o descanso) y marca de ingreso del día. Los datos se guardan solo en el dispositivo.
- **Historial local** con Room, reapertura, PDF y borrado.
- **Inventario de plataforma** y alertas de déficit.
- **Avisos operativos**: AKE/AKY impar, correo en dolly, bulk mixto, STROLLER, WCHR/WCMP, DGR, pharma, COMAT.
- **Ajustes de accesibilidad**: tamaño de texto y póster de fondo.
- **Actualizaciones OTA desde GitHub (`Dreftian/Foxtro`)**: verificación automática y manual contra GitHub Releases, descarga con verificación SHA-256 e instalación directa (con soporte opcional de token cifrado para repositorios privados).
- **Asistente IA opcional**: detecta automáticamente los modelos disponibles de la clave del proveedor, recomienda el mejor para LIR y permite una **segunda opinión** de pallets, dollys y carretas. El parser y los cálculos nunca dependen de la IA.

## Reglas de cálculo verificadas

Los vuelos de referencia se validaron contra la guía operativa 2026 y los documentos originales.

| Vuelo | Porta-palets estándar | Porta-palets c/ seguros | Total PP | Dollys | Carretas bulk |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **AF500** | 1 (PMC) | 2 (4 AKE carga) | **3** | **24** | **1–2** |
| **KL743** | 8 (6 PMC + 2 PAG) | 3 (6 AKE carga) | **11** | **14** | **1–2** |
| **AC0088** | 1 (PMC) | 2 (2 PLA) | **3** | **7** | **1–2** |
| **DL0151 16SEP** | 5 (PMC) | 1 (2 LD3 carga) | **6** | **9** | **1** |
| **DL0151 28SEP** | 7 (6 PMC + 1 PAG) | 1 (1 AKY carga) | **8** | **8** | **1–2** |

Reglas clave:

- `PMC` / `PAG` completos → **1 porta-palets estándar** cada uno.
- `FULL DPL` / `2DPL` de KLM/Air France → **2 pallets completos equivalentes en 1 dolly grande** (1 porta-palets estándar, no 2).
- `PLA` → **1 porta-palets con seguros** cada uno.
- Pares de `AKE`/`AKY` de carga → **1 porta-palets con seguros** por cada 2; si es impar, alerta y full-lock propio.
- `M`, `POSTALES`, `LM` en AKE/AKY → **dolly**, nunca porta-palets.
- Bulk solo equipaje → **1 carreta**; mezcla con carga/correo → **1–2** y recomendación de segregación.
- `C`, `C.` y `C.<SHC>` significan **carga**; un AKE/AKY de carga nunca se va a dolly.

La especificación completa está en [`docs/DOMAIN_SPEC.md`](docs/DOMAIN_SPEC.md).

## Formatos soportados

| Aerolínea | Formato | Detección |
| :--- | :--- | :--- |
| Air Canada | `OFFLOAD INSTRUCTIONS` / EDNO | Gráfico PDF de 2 páginas, `FIN`, `AC0088`, `BLK 0AC` |
| Delta Air Lines | `CARGO BRD` / JLCC | Tabla de 2 columnas, pie `MAIL/CARGO/BAGS` |
| KLM | CPM + LDM | Cabecera `KL`, CPM Altéa, LDM |
| Air France | CPM + LDM | Cabecera `AF`, CPM Altéa, LDM |

## Requisitos

- Android 8.0 (API 26) o superior.
- JDK 17.
- Android SDK 35.
- Android Studio Ladybug o superior (opcional; también se puede compilar por consola).

## Compilar

```bash
git clone https://github.com/Dreftian/Foxtro.git
cd Foxtro

# Windows
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug

# macOS / Linux
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

El APK de depuración queda en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Para release:

```bash
./gradlew :app:assembleRelease
```

La configuración de firma no se versiona. Los APK publicados en GitHub Releases desde `v2.0.0` están firmados con la keystore de release `foxtro-release.jks` (guardada fuera del repositorio) para instalación directa por USB/sideload y actualizable vía OTA desde la app.

> **Nota de firma:** `v2.0.0` estrenó una keystore de release nueva. Si vienes de `v1.0.1`, desinstala Foxtro una vez antes de instalar `v2.0.0` o posterior. A partir de `v2.0.0`, las actualizaciones futuras se instalan directamente encima.

## Instalar el APK

1. Descarga `Foxtro-v2.1.1.apk` desde [Releases](../../releases/tag/v2.1.1) (o actualiza directamente desde **Ajustes → Actualizaciones desde GitHub** si ya tienes Foxtro instalado).
2. Habilita “Instalar apps desconocidas” para el explorador de archivos o para Foxtro.
3. Instala y abre Foxtro.
4. Opcional: en **Ajustes → Asistente IA**, guarda una clave de Google Gemini. Foxtro detectará los modelos disponibles y seleccionará el mejor para LIR.

## Arquitectura

```text
app/src/main/kotlin/com/ventario/lir/
├── data/
│   ├── ai/          # prueba de claves y descubrimiento de modelos
│   ├── local/       # Room: historial e inventario
│   ├── ocr/         # ML Kit + reconstrucción espacial + modo borroso
│   ├── pdf/         # PdfRenderer + OCR por página
│   ├── prefs/       # ajustes, Keystore (IA y token GitHub) y modelos seleccionados
│   ├── siata/       # consulta del tablero público de Talma (DNI, turno y asistencia)
│   ├── update/      # OTA desde GitHub Releases (Dreftian/Foxtro) + SHA-256
│   └── export/      # PDF y texto para WhatsApp
├── domain/          # parser, modelos, GSE, cálculos y muestras
└── ui/              # Compose, chat, historial, equipos y ajustes
```

- **Kotlin + Jetpack Compose + Material 3**.
- **Room** para historial e inventario.
- **ML Kit Text Recognition** empaquetado (sin Play Services).
- **Android Keystore AES/GCM** para claves de IA.
- **R8 + shrinkResources** en release.
- **Sin backend, sin analytics, sin anuncios.**

## Asistente IA y privacidad

- Las claves de IA son **opcionales**.
- Se cifran con Android Keystore y solo se descifran para probar la conexión, descubrir modelos o ejecutar una segunda opinión solicitada.
- Foxtro consulta el endpoint de modelos del proveedor para mostrar las opciones y elegir la mejor.
- La **segunda opinión IA** se ejecuta solo al pulsar **Consultar IA**; recibe el LIR y el resumen local, y devuelve un JSON con pallets estándar, full-lock, dollys y carretas. La app compara ambos resultados y avisa si difieren.
- El LIR, el OCR y el cálculo GSE funcionan **100 % offline**; nunca se envían a un servidor de Ventario.
- Foxtro no manda un LIR a una IA por su cuenta.
- La consulta SIATA usa el tablero público de Talma, no credenciales ni sesiones privadas. El DNI, turno, descanso y marca de ingreso se guardan solo en la base local del teléfono y no se envían a Ventario ni a terceros.

## Pruebas

```bash
.\gradlew.bat :app:testDebugUnitTest
```

Cobertura actual: **62 pruebas unitarias**, incluyendo:

- pestaña PJ: roster, turnos, mandados, descanso y código manual de 1 hora,
- vinculación SIATA por DNI y apellidos, asistencia y descanso,
- coincidencia de los 11 nombres reales del área RCOO con el tablero SIATA,
- vuelos de referencia y desglose estándar/full-lock,
- FULL DPL / 2DPL de KLM/Air France como 2 pallets en 1 dolly grande,
- AKE/AKY impar,
- `C.` como carga,
- correo en dolly,
- bulk 1–2,
- ETA de Delta,
- calidad de OCR borroso,
- exportación y serialización.

## Documentación

- [Especificación de dominio](docs/DOMAIN_SPEC.md)
- [Changelog](CHANGELOG.md)
- [Seguridad](SECURITY.md)

## Licencia y marcas

**Creado por: Dreftian.** Código y APK: **propiedad de Dreftian / Ventario**. Todos los derechos reservados; no se concede permiso de redistribución sin autorización.

Talma, LAP, Air France, KLM, Air Canada y Delta son marcas de sus respectivos titulares. Los logos se incluyen únicamente para identificación operativa de la aerolínea en la app.
