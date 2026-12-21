# JustSipIt

App Android para apuntar el agua que bebes y que te recuerde beber. Hecha a medida y sin internet: todo se guarda en el móvil.

## Qué hace (versión 1.0)
- **Hoy**: círculo con lo que llevas bebido frente a tu objetivo (por defecto 2500 mL).
  - **Elegir el día**: arriba, **Hoy / Ayer / 📅 Otro día**. Sirve, por ejemplo, para que un vaso bebido a las 0:30 cuente en el día anterior. Con otro día elegido, el círculo y la lista muestran ese día. Al salir de la app vuelve sola a "Hoy". No se puede elegir un día futuro.
  - De 1 a 4 botones rápidos (por defecto **+100**, **+300** y **+750 mL**), los mismos que en el widget.
  - **Otra cantidad**: escribe los mL y pulsa **Sumar** o **Restar** (restar nunca baja de 0).
  - Lista de los registros de hoy con su hora. La papelera borra uno concreto.
  - Después de cada cambio sale abajo **Deshacer** durante unos segundos, por si fue un toque sin querer.
- **Historial**: un día por tarjeta, con el total y una barra de progreso (✔ si cumpliste). Toca un día para ver y borrar sus registros.
  - Arriba, un **gráfico de columnas** de los últimos **7 o 30 días**, con una línea discontinua en el objetivo, la media diaria y cuántos días lo cumpliste. Toca una columna para ver ese día exacto.
- **Ajustes**: apariencia (tema **Oscuro** por defecto, Claro o Sistema; **idioma**: Sistema, Español o English; **unidades**: mL u onzas de EE. UU.; y **fecha y hora**: Sistema, Europeo (24 h, semana en lunes) o EE. UU. (12 h AM/PM, semana en domingo); todo esto cambia también el widget y los avisos), objetivo diario, **botones rápidos** (de 1 a 4, cada uno con su cantidad, en la app y el widget; cada unidad guarda las suyas y su objetivo, con botón para volver a los valores por defecto), activar o desactivar avisos, cada cuántos minutos (por defecto 30) y horario (por defecto de 8:00 a 0:00). Fuera de ese horario no avisa. Hay un botón **Probar notificación**.
- **Calculadora del objetivo** (Ajustes → Objetivo → **Calcular**): con edad, peso (kg o lb), sexo, actividad y clima, propone cuánto beber al día, en mL u oz. Se puede usar como objetivo con un toque y deshacerlo.
  - Los datos personales no se guardan ni salen del móvil (la app no tiene permiso de Internet). Solo se guarda el objetivo, si lo aceptas.
  - Es una aproximación para adultos sanos. JustSipIt no es una herramienta médica.
- **Widget "Agua de hoy" (3×2)**: arriba lo que llevas, con barra de progreso (al tocarlo se abre la app). Abajo, de 1 a 4 botones (por defecto **+100 / +300 / +750**; con 4, en cuadrícula 2×2), que suman con **doble toque**:
  - 1er toque: el botón cambia de color y pone `¿+300?`.
  - 2º toque en menos de 1 segundo: suma y muestra `✓`.
  - Si no tocas otra vez, vuelve solo a la normalidad sin sumar nada.
  - Se actualiza al apuntar desde la app y vuelve a 0 al empezar el día (como muy tarde, en cuanto enciendes la pantalla).
- **Copia de seguridad** (en Ajustes):
  - **Exportar**: guarda un `.json` con todos tus registros y ajustes donde elijas (Descargas, Drive…).
  - **Importar**: elige el archivo. Antes de cambiar nada te enseña lo que trae y te deja elegir: registros, ajustes o ambos, y si **añadir** a los que ya tienes (sin duplicar) o **sustituirlos**. Luego sale **Deshacer** por si acaso.
  - Para pasar los datos a otro móvil: exporta en el viejo, lleva el archivo al nuevo (Drive, cable, Telegram…) e importa allí.
- **Avisos**: "¡Hora de beber agua! 💧 Llevas X de Y mL hoy". Si tocas el aviso, se abre la app. Nunca se acumulan: cada aviso nuevo sustituye al anterior.
  - Si vas por detrás de lo que "deberías llevar", lo dice: "Vas 250 mL por detrás - llevas 1000 de 2500 mL." Lo que deberías llevar es proporcional al horario (de 8:00 a 23:00, a las 15:30 ha pasado la mitad del horario, así que la mitad del objetivo). Si vas al día o por delante, sale el texto normal. En un horario que cruza la medianoche, después de las 0:00 no se calcula, porque los registros nuevos ya cuentan para el día siguiente.

## Abrir y probar en el móvil
1. En Android Studio: **File → Open** y elige esta carpeta (`just-sip-it`). Si pregunta, pulsa **Trust project**.
2. Espera a que termine el *Gradle sync* (barra de abajo). La primera vez descarga cosas y tarda unos minutos.
   - Si propone actualizar el *Android Gradle Plugin*, de momento puedes ignorarlo: el proyecto ya compila tal cual.
3. En el móvil, activa las opciones de desarrollador (Ajustes → Información del teléfono → toca 7 veces "Número de compilación"). Después, en Opciones de desarrollador, activa **Depuración USB**.
4. Conecta el móvil por USB y acepta el aviso de depuración en el móvil.
5. Elige tu móvil arriba en Android Studio y pulsa ▶ (**Run**).
6. Al abrirse, la app pide permiso para notificaciones: acéptalo.
7. Para poner el widget: mantén pulsado un hueco de la pantalla de inicio → **Widgets** → **JustSipIt** → arrastra **Agua de hoy**.

## Si Android Studio marca en rojo algo que sí compila
Es su índice interno, que se ha quedado desfasado (pasa al crear carpetas o renombrar con el proyecto abierto). Usa **File → Invalidate Caches… → Invalidate and Restart**, y si sigue, **File → Sync Project with Gradle Files**.

## Si los avisos no llegan
- En la app, **Ajustes → Probar notificación**. Si no sale, las notificaciones están bloqueadas: la propia app muestra un botón para ir a activarlas.
- Algunos móviles cortan las apps en segundo plano para ahorrar batería. Ve a Ajustes del móvil → Apps → JustSipIt → Batería → **Sin restricciones**.
- Android no permite repetir avisos más a menudo que cada **15 minutos**, y con el móvil en reposo puede retrasarlos unos minutos. Es normal.

## Dónde están los datos
- Registros: `registros.json`, dentro de la app. Cada registro guarda la hora, el día al que cuenta y los mL. Ese mismo formato servirá para exportar e importar.
- Ajustes: en las preferencias internas de la app.
- La copia exportada tiene el mismo formato que `registros.json`, más los ajustes. También se puede importar directamente un `registros.json`.
- Si `registros.json` se dañara, no se borra: se aparta como `registros-danado-<fecha>.json` y la app empieza de cero.

## Código (`app/src/main/java/com/justsipit/`)
- `datos/Registros.kt`: guardar, borrar y leer registros.
- `datos/Ajustes.kt`: configuración.
- `datos/Copias.kt`: exportar e importar (pantalla en `ui/SeccionCopias.kt`).
- `avisos/Recordatorios.kt`: notificaciones, horario y el trabajo periódico (WorkManager).
- `widget/WidgetAgua.kt`: el widget y su doble toque. Diseño en `res/layout/widget_agua.xml` y colores en `res/values*/colores_widget.xml`.
- `datos/Unidades.kt`: mL ↔ onzas (1 fl oz = 29,5735 mL) y cómo se escriben las cantidades. Todo se guarda siempre en mL; la unidad solo cambia lo que se ve. Valores por defecto: 2500 mL con 100/300/750 mL, y 64 oz (la regla "8×8") con 4/8/16 oz (8 oz = el vaso estándar allí). Cada unidad guarda su objetivo y sus botones (`PerfilUnidad` en `Ajustes.kt`), en su propia unidad.
- `datos/Calculadora.kt`: la fórmula de la calculadora, con sus fuentes y supuestos explicados (pantalla en `ui/DialogoCalculadora.kt`).
- `ui/Formatos.kt`: horas de 24 h o de 12 h con AM/PM y si la semana empieza en lunes o domingo.
- `Idioma.kt`: aplica el idioma elegido. **Todos los textos** están en `res/values/strings.xml` (español) y `res/values-en/strings.xml` (inglés): para cambiar o añadir una frase, hay que tocar los dos.
- `ui/`: pantallas (`PantallaHoy`, `PantallaHistorial` + `GraficoHistorial`, `PantallaAjustes`), el círculo (`Comunes.kt`) y los colores (`Tema.kt`).

## Cosas por solucionar
- **Revisar el tamaño de la app**: en el móvil ocupa 42 MB (versión de depuración). El APK son 12,4 MB y casi todo es código de librerías (29,7 MB sin comprimir: Compose, Material 3, WorkManager…).
  - Propuesta: crear una versión *release* firmada con `isMinifyEnabled = true` (y `isShrinkResources = true`) en `app/build.gradle.kts`, medir cuánto baja y volver a probar la app entera (widget, avisos, copias).
  - Ojo: al pasar de la versión de depuración a la *release* seguramente haya que desinstalar, y eso borra los datos. Antes, exportar una copia desde Ajustes. Guardar bien la clave de firma: sin ella no se puede actualizar la app.
