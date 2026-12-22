# Cambios

## 2.0.0 — 2026-12-22
La app es la misma que la 1.7.2: el número nuevo marca todo lo que ha crecido desde la 1.0. Resumen de la serie 1.x:
- Libreta semanal con ✓ y ✗, días perfectos en amarillo y nota de la semana.
- Balance al cerrar la semana: recuadro verde (5 días o más) y subrayado naranja discontinuo (3 o menos).
- Estadísticas con rachas, porcentajes e historial de notas.
- Widget en tres tamaños, que se marca desde la pantalla de inicio.
- Español e inglés con la bandera de arriba.
- Letra ajustable (tamaño, negrita, Muy legible) y papel nocturno.
- Datos seguros: respaldo diario, aviso si algo falla y copia de seguridad que se puede deshacer.
- Código libre (GPLv3) en GitHub e instalación desde F-Droid.

## 1.7.2 — 2026-12-22
- Balance de la semana con forma además de color: los hábitos de 5 días o más llevan un recuadro verde a bolígrafo, y los de 3 o menos, un subrayado naranja discontinuo. Debajo de la tabla, una leyenda lo explica.
- Los nombres en dos líneas van más juntos y salen algo más grandes.

## 1.7.1 — 2026-12-22
- Datos más seguros:
  - Si no se puede guardar (por ejemplo, con el móvil sin espacio), la app avisa y lo vuelve a intentar en vez de cerrarse.
  - Cada día se renueva un respaldo interno: si el archivo de datos se daña, se abre el respaldo y la app lo explica.
  - Después de recuperar una copia se puede volver a lo que había antes durante 7 días (Ajustes → Copia de seguridad).
  - No se aceptan copias de versiones más nuevas ni con fechas imposibles, y los hábitos repetidos se juntan.
- Un hábito nuevo a mitad de semana cuenta desde el día en que se crea: ya no quita días perfectos anteriores ni sale en naranja esa semana.
- Recuperar un hábito archivado ya no cambia las semanas pasadas; los días archivados tampoco bajan su porcentaje.
- El widget cambia de idioma, letra y papel en cuanto se cambian en la app.
- El recordatorio indica cuándo Android no le deja avisar y lleva a los ajustes del móvil.
- Más legible: los días que faltan y la pista de la nota tienen más contraste, y los números de los días caben enteros con la letra más grande.
- Lo elegido en Ajustes se marca con el amarillo de la libreta.

## 1.7.0 — 2026-12-17
- Balance de la semana: al marcar la última casilla del domingo, los nombres de los hábitos se subrayan con rotulador, en verde los de 5 días o más y en naranja los de 3 o menos (con 4, nada). Las semanas pasadas lo muestran siempre.

## 1.6.0 — 2026-12-09
- La app está también en inglés. La bandera de la barra de arriba cambia de idioma (español ⇄ inglés); también en Ajustes → Idioma. Sin elegir nada, sigue el idioma del móvil.
- El widget y el aviso diario salen en el idioma elegido.

## 1.5.1 — 2026-12-05
- Compilación reproducible, preparada para el catálogo oficial de F-Droid. Sin cambios visibles.
- Ficha de la app (textos, icono y capturas) en `fastlane/`.

## 1.5.0 — 2026-12-05
- La app pasa a llamarse «Libreta de hábitos» y su código se publica en GitHub con licencia GPLv3.
- Ajustes → Autoría: autor, versión, enlace al código y licencias de las bibliotecas y tipos de letra.
- Se puede instalar y actualizar desde el repositorio F-Droid de Mosqueteroweb.

## 1.4.0 — 2026-11-29
- Al completar el último hábito del día, el amarillo se pinta de arriba abajo y el móvil vibra.
- Estadísticas → Notas: todas las notas, de la más reciente a la más antigua; al tocar una se abre su semana.
- Papel nocturno (Ajustes → Papel, activado): más apagado cuando el móvil está en modo oscuro; también en el widget.
- Los iconos de la barra de estado se ven siempre oscuros sobre el papel.

## 1.3.0 — 2026-11-29
- Widget adaptable para la pantalla de inicio:
  - pequeño: el día y cuántos hábitos van hechos;
  - mediano: los hábitos de hoy, que se marcan tocándolos;
  - grande: la semana entera como en la libreta, con cada casilla tocable hasta hoy.
  Se pinta de amarillo en los días perfectos, cambia solo a medianoche y respeta el tamaño de letra y la negrita de Ajustes.
- «Nota de la semana» va subrayada a mano.

## 1.2.0 — 2026-11-29
- Estadísticas (icono de barras arriba): días perfectos del mes; por hábito, racha actual y mejor racha, % del mes y % desde el principio; historial de las últimas 12 semanas que abre la semana al tocarla.
- Ajustes → Letra → Tipo: Manuscrita, Muy legible (Atkinson Hyperlegible, pensada para baja visión) o Del móvil.
- Las flechas y los iconos pasan a una fila propia encima del título.
- Al volver de otra pantalla se sigue en la semana que se estaba viendo.

## 1.1.0 — 2026-11-29
- Las ✓ son verdes; las ✗ siguen rojas.
- La nota de la semana se escribe en negro.
- Ajustes → Letra: tamaño Normal, Grande o Muy grande (crece todo por igual, también títulos y tabla) y letra en negrita, activada por defecto.
- Gris de las explicaciones más oscuro para leerse mejor.

## 1.0.0 — 2026-11-29
- Tabla semanal de lunes a domingo; al tocar una casilla pasa de vacía a ✓, a ✗ y otra vez a vacía. Los días futuros no se pueden marcar.
- Los días perfectos se resaltan con subrayador amarillo y hoy va dentro de un círculo rojo.
- Se pasa de semana deslizando o con las flechas.
- Nota libre por semana.
- Mis hábitos: añadir, renombrar, ordenar, archivar (las semanas pasadas lo conservan) y borrar.
- Recordatorio diario a la hora elegida.
- Copia de seguridad en JSON.
- En pantallas anchas (Fold abierto, horizontal), la nota va al lado de la tabla.
