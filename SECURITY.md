# Seguridad

## Reportar una vulnerabilidad

No abras un issue público con detalles sensibles. Envía un reporte privado al mantenedor del repositorio con:

- versión de Foxtro,
- dispositivo y versión de Android,
- pasos de reproducción,
- impacto esperado,
- evidencia o captura si aplica.

## Modelo de seguridad

- El procesamiento de LIR, OCR, PDF y cálculos es local.
- Foxtro no envía documentos, imágenes, historial ni inventario a un backend.
- Las claves opcionales de IA se cifran con Android Keystore AES/GCM.
- La app solo muestra valores enmascarados de las claves.
- La clave se descifra únicamente para probar el proveedor, descubrir modelos o ejecutar una consulta asistida solicitada por el usuario.
- No se versionan claves, keystores, `local.properties` ni artefactos de build.

## Buenas prácticas para usuarios

- Usa una clave de IA con permisos mínimos y restricciones de API.
- No compartas capturas con claves visibles.
- Mantén el teléfono y Android actualizados.
- Para distribución interna, conserva el keystore de firma en un gestor de secretos.
