# Contribuir a Foxtro

Este es un repositorio privado de operación interna. Antes de abrir un cambio:

1. Crea una rama descriptiva: `feat/ocr-borroso`, `fix/bulk-mixto`.
2. Ejecuta las pruebas:

   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

3. Verifica el APK en un dispositivo o emulador Android 8+.
4. Abre un Pull Request con:
   - qué cambia,
   - evidencia de prueba (comando, captura o resultado),
   - riesgo operativo,
   - si afecta cálculos GSE, adjunta el caso LIR y los totales esperados.

## Convenciones

- Kotlin oficial, Compose y Material 3.
- Commits semánticos: `feat:`, `fix:`, `perf:`, `docs:`, `test:`.
- No commitear claves, keystores, `local.properties`, APKs ni archivos de build.
- Toda regla de negocio nueva debe tener prueba unitaria y actualizar `docs/DOMAIN_SPEC.md`.
