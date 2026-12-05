# Changelog

Todas las versiones relevantes de Foxtro se documentan aquí.

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y el versionado semántico.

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
