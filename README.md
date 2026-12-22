# Libreta de hábitos

**Autor: Mosqueteroweb.** Licencia [GPLv3](LICENSE).

Registrador de hábitos semanal para Android con aspecto de libreta de cuadros: una fila por hábito, una columna por día (de lunes a domingo), ✓ o ✗ a mano en cada casilla, los días perfectos se resaltan en amarillo y cada semana tiene su nota.

- Widget para el escritorio que se adapta al tamaño: resumen del día, lista de hoy o semana completa, y se marca tocando.
- Estadísticas detrás de un icono: rachas, porcentajes y las últimas 12 semanas.
- Letra ajustable: manuscrita (Caveat), muy legible (Atkinson Hyperlegible) o la del móvil, en varios tamaños y con negrita.
- Papel nocturno con el modo oscuro.
- Balance de la semana: al marcar el domingo, los hábitos de 5 días o más llevan un recuadro verde y los de 3 o menos, un subrayado naranja discontinuo.
- En español y en inglés: la bandera de arriba cambia de idioma (también en Ajustes → Idioma).
- Recordatorio diario opcional, solo si queda algún hábito del día sin marcar.
- Sin red ni cuentas: los datos están solo en el móvil. Copia de seguridad en Ajustes → Guardar copia / Recuperar copia.

<p align="center"><a href="https://libreta-de-habitos.en.uptodown.com/android"><img src="https://img.shields.io/badge/Uptodown-Descargar-2BA6E1?style=for-the-badge" alt="Uptodown"></a> <a href="https://github.com/mosqueteroweb/fdroid"><img src="https://img.shields.io/badge/F--Droid-repo_Mosqueteroweb-1976D2?style=for-the-badge&logo=fdroid&logoColor=white" alt="F-Droid"></a></p>

<p align="center">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/1.png" width="200" alt="Libreta semanal">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/2.png" width="200" alt="Estadísticas">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/3.png" width="200" alt="Ajustes">
</p>

## Instalar

- **Uptodown:** [libreta-de-habitos.en.uptodown.com/android](https://libreta-de-habitos.en.uptodown.com/android).
- **F-Droid:** añade el repositorio de Mosqueteroweb, `https://mosqueteroweb.github.io/fdroid/repo` ([cómo](https://github.com/mosqueteroweb/fdroid)), y las actualizaciones llegan solas.
- **APK:** descarga el de la [última release](https://github.com/mosqueteroweb/libreta-habitos/releases/latest) e instálalo. Android 8.0 o superior.

## Compilar

Requiere JDK 17 y el SDK de Android.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Las versiones publicadas se firman con una clave que no está en el repositorio. Versión: `scripts/bump-version.sh patch|minor`.

## Licencia

Libreta de hábitos es software libre bajo la licencia GNU GPLv3 (ver `LICENSE`). Las bibliotecas y tipos de letra que incluye, y sus licencias, se pueden consultar en la propia app: Ajustes → Autoría y licencias.
