# Changelog

Todas las versiones relevantes de Foxtro se documentan aquí.

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y el versionado semántico.

## [2.1.1] - 2026-12-10

### Corregido

- La sincronización SIATA ahora consulta el área real del equipo (**RCOO**) y vincula a los **11 integrantes** con su DNI, turno, situación y marca de ingreso.
- Corregido el apellido de **Pinedo Perez, Tailer** (antes figuraba como "Parez"), que impedía su vinculación automática.
- La pestaña PJ actualiza SIATA automáticamente al abrirla, como máximo cada 15 minutos, para mantener DNI y horarios al día.
- Los integrantes que SIATA marca en **DESCANSO** se reflejan automáticamente en la casilla de descanso.

### Cambiado

- Versión de aplicación actualizada a `2.1.1` (`versionCode = 5`).

## [2.1.0] - 2026-12-10

### Añadido

- Casilla **Descanso** en cada integrante de PJ: no cuenta como presente, no genera código y se refleja en el resumen y en la cabecera de cada turno.
- **Código manual con hora elegida:** el operador programa la salida a refrigerio a la hora exacta que necesita; la app controla la hora, muestra el estado (programado, en código o cumplido) y devuelve al integrante a PEA al terminar.
- Consulta **SIATA** por DNI para traer nombre, área, cargo, turno, situación (presente, tarde, falta o descanso) y marca de ingreso del día.
- Sincronización del equipo de PJ contra el tablero público de SIATA, con vinculación automática por DNI o por apellidos y sin inventar datos cuando no hay coincidencia.

### Cambiado

- El código ya **no se inicia automáticamente** al marcar presencia; todos los turnos usan el mismo flujo manual.
- Base de datos Room v3 con migración 2→3 para conservar los registros PJ existentes.
- Versión de aplicación actualizada a `2.1.0` (`versionCode = 4`).

## [2.0.0] - 2026-12-10

### Añadido

- Pestaña **PJ** junto a Inicio para controlar al personal de rampa por turno.
- Roster fijo de 11 personas en los turnos 13:00–22:00, 14:30–23:30 y 03:00–12:00, con presencia y hora de llegada.
- Registro diario por persona de aerolínea (Delta, Air France, KLM, Air Canada), número de vuelo y área PEA o carga.
- Mandados rápidos ("Enviar a carga y frío aéreo", "Buscar portapalets", "Buscar dollys", etc.) y notas libres.
- Navegación por fecha para consultar o completar registros de días anteriores.
- **Código de refrigerío de 1 hora:** automático al marcar presente en el turno 13:00–22:00, manual para los demás turnos. Al cumplirse la hora del turno tarde, el integrante vuelve a PEA.
- Regla **FULL DPL / 2DPL** para KLM y Air France: 2 pallets completos equivalentes que viajan juntos en **1 dolly grande** (1 porta-palets estándar, no 2), con alerta informativa y manual actualizado.

### Cambiado

- Versión de aplicación actualizada a `2.0.0` (`versionCode = 3`).
- Base de datos Room v2 con la tabla `pj_duties` y migración 1→2 para conservar el historial existente.
- Guía visual GSE y prompt de la segunda opinión IA actualizados con la regla FULL DPL.
- APK firmado con una nueva keystore de release (`foxtro-release.jks`, fuera del repositorio). Por el cambio de firma, `v1.0.1` requiere desinstalar Foxtro una vez; las versiones posteriores se actualizan encima.

## [1.0.1] - 2026-12-06

### Añadido

- Actualizaciones OTA desde GitHub Releases (`Dreftian/Foxtro`) con verificación automática silenciosa cada 6 horas y búsqueda manual en Ajustes.
- Descarga de APK con barra de progreso, verificación SHA-256 e instalación directa desde la app (incluyendo gestión del permiso de instalación de apps desconocidas).
- Token opcional de GitHub cifrado con Android Keystore para acceder a releases en repositorios privados.
- Banner compacto y descartable en la pantalla de inicio cuando hay una nueva versión disponible.
- Apartado visible de autoría (`Creado por: Dreftian`) en Ajustes.

### Cambiado

- Versión de aplicación actualizada a `1.0.1` (`versionCode = 2`).

## [1.0.0] - 2026-12-05

### Añadido

- Lectura de LIR de llegada para Air Canada, Delta, KLM y Air France.
- OCR ML Kit empaquetado, 100 % offline, con reconstrucción espacial de tablas.
- Modo reforzado para fotos borrosas: contraste, escala, enfoque y selección de la mejor lectura.
- Cálculo GSE de porta-palets estándar, full-lock, dollys y carretas bulk.
- Regla de pares AKE/AKY de carga y alerta explícita de contenedor impar.
- Historial local con Room, exportación a PDF y copia para WhatsApp.
- Inventario de plataforma con alertas de déficit.
- Ajustes de apariencia: tamaño de texto y póster de fondo.
- Asistente IA opcional con claves cifradas, detección automática de modelos y selección manual del modelo.
- Segunda opinión IA de pallets, dollys y carretas por vuelo/aerolínea, con comparación contra el cálculo local.
- Logos reales de aerolíneas y Talma, mascota 3D y animaciones de resultado.

### Corregido

- AKE/AKY con `C.`, `C.<SHC>` o `- C.` se clasifican como carga y nunca como dolly.
- `PMC`/`PAG` completos usan porta-palets estándar; `PLA` usa full-lock.
- Bulk mixto muestra 1–2 carretas y recomendación de segregación.
- ETA de Delta se lee de la columna correcta.
- Orientación EXIF en Android 8/9.
- Reimportación de intent al rotar y duplicados de historial.
- Déficit de inventario y alertas de equipo de compañía (`E`/COMAT).
- OCR de imágenes con proveedores que solo permiten un stream de lectura.

### Rendimiento

- Mascota estática cuando no está procesando; CPU idle medida en 0 %.
- Un solo trabajo de análisis a la vez.
- R8 + shrinkResources y eliminación de dependencias no usadas.
- APK release de ~44.9 MB.

### Verificado

- 42 pruebas unitarias.
- Release instalado y probado en dispositivo Android.
- OCR de cámara y galería.
- AC0088, AF500, KL743 y DL0151.
