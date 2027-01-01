<p align="center">
  <img src="play-store/icono-512.png" width="88" alt="Icono de Testudio">
</p>

<h1 align="center">Testudio · Tests y repaso</h1>

<p align="center">
  Crea tests con tus apuntes, entiende tus errores y repasa las preguntas que más te cuestan.
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=io.github.yeiner00.testudio"><strong>Descargar en Google Play</strong></a> ·
  <a href="https://yeiner00.github.io/testudio/#demo">Probar un test en el navegador</a> ·
  <a href="https://yeiner00.github.io/testudio/privacidad.html">Privacidad</a>
</p>

<p align="center">Android 7.0 o posterior · En español · Sin cuenta · Sin anuncios</p>

<p align="center">
  <img src="play-store/capturas/01-biblioteca.png" width="30%" alt="Biblioteca de mazos de estudio">
  <img src="play-store/capturas/06-pregunta.png" width="30%" alt="Pregunta de un test con sus opciones">
  <img src="play-store/capturas/07-explicacion.png" width="30%" alt="Corrección y explicación de la respuesta">
</p>

## Tu primer test

1. Abre **Biología Celular** o **Fundamentos de Programación**, dos mazos de ejemplo incluidos en la app.
2. Elige cuántas preguntas quieres responder. Si tienes dudas, toca **No sé** para leer la explicación o marca la pregunta con la bandera para volver a ella.
3. Al terminar, consulta el resumen y vuelve a practicar las preguntas que fallaste.

En las siguientes sesiones, Testudio da prioridad a las preguntas nuevas y a las que necesitas reforzar. Cada acierto alarga el intervalo hasta el próximo repaso. También puedes practicar antes de la fecha sugerida.

## Estudia con tu propio material

Un **mazo** es una colección de preguntas, respuestas y explicaciones. Puedes combinar preguntas de opción única, selección múltiple, verdadero o falso y asociación de conceptos. Para estudiar por temas, organiza los mazos en grupos o usa mazos con unidades y niveles.

### Importar un archivo JSON

Prueba con el [mazo de ejemplo sobre el sistema solar](play-store/Ejemplo-revision.json). Abre el archivo en GitHub, copia el contenido y toca **+** en la biblioteca para pegarlo. También puedes importar varios archivos a la vez.

Cada mazo admite hasta 2.000 preguntas y 2 MiB, con un máximo de 16 MiB por lote. Al exportar un mazo puedes compartir las preguntas, respuestas y explicaciones sin incluir tu historial de práctica.

### Crear un mazo con ayuda de IA

En **+ → Crear mazo con IA**, indica el tema, el número de preguntas y, si quieres, añade tus apuntes. Testudio prepara las instrucciones para que las compartas con la aplicación de IA que elijas. Copia su respuesta, vuelve a Testudio y revisa las preguntas antes de guardar el mazo.

## Privacidad y uso sin conexión

Puedes estudiar sin conexión. Tus mazos y tu progreso se guardan en el dispositivo. Según tus ajustes, Android puede incluirlos en copias de seguridad o transferirlos a otro teléfono.

La IA es opcional y funciona fuera de Testudio. El servicio que elijas puede requerir conexión o una cuenta. Evita compartir información privada y comprueba las respuestas generadas.

## Compilar y ejecutar las pruebas

La app está escrita en Kotlin con Jetpack Compose y Room. Usa JDK 21 y el SDK de Android 37.2. Clona el repositorio y abre la carpeta `testudio` en Android Studio para sincronizar Gradle.

```sh
git clone https://github.com/Yeiner00/testudio.git
cd testudio
```

Desde la raíz del proyecto, ejecuta las pruebas unitarias y genera el APK de depuración.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

En Windows, usa `.\gradlew.bat` en lugar de `./gradlew`. El APK se genera en `app/build/outputs/apk/debug/`. La variante de depuración tiene un identificador propio y puede instalarse junto a la versión de Google Play.

## Informar de un problema

[Abre una incidencia en GitHub](https://github.com/Yeiner00/testudio/issues/new) e incluye la versión de Testudio, el modelo de teléfono, la versión de Android y los pasos para reproducir el problema. Si el fallo ocurre al importar un mazo, adjunta un ejemplo pequeño sin datos personales.
