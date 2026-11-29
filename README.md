# Hábitos

Registrador de hábitos semanal para Android con aspecto de libreta de cuadros: una fila por hábito, una columna por día (de lunes a domingo), ✓ o ✗ a mano en cada casilla, los días perfectos se resaltan en amarillo y cada semana tiene su nota.

- Kotlin + Jetpack Compose, minSdk 26. Sin red ni cuentas: los datos están en un JSON en la memoria interna (`habitos.json`).
- Copia de seguridad: Ajustes → Guardar copia / Recuperar copia.
- Recordatorio diario opcional, solo si queda algún hábito del día sin marcar.

## Compilar

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./gradlew testDebugUnitTest assembleRelease
```

La clave de firma está en `~/.config/habitos/` (creada una sola vez con `scripts/setup-signing.sh`). Envío por Telegram: `scripts/send-apk-telegram.sh -m "resumen"`. Versión: `scripts/bump-version.sh patch|minor`.

Letras: Caveat y Atkinson Hyperlegible (SIL Open Font License).
