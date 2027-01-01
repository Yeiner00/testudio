<p align="center">
  <img src="play-store/icono-512.png" width="88" alt="Icono de Testudio">
</p>

<h1 align="center">Testudio · Tests y repaso</h1>

<p align="center">
  <a href="https://github.com/Yeiner00/testudio/actions/workflows/build-apk.yml"><img alt="Estado de la compilación y las pruebas de Android" src="https://github.com/Yeiner00/testudio/actions/workflows/build-apk.yml/badge.svg?branch=main"></a>
  <img alt="Android 7.0 o posterior" src="https://img.shields.io/badge/Android-7.0%2B-256C46?logo=android&amp;logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-6942B6?logo=kotlin&amp;logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack_Compose-2359A8?logo=jetpackcompose&amp;logoColor=white">
</p>

<p align="center">
  Crea tests con tus apuntes, entiende tus errores y repasa las preguntas que más te cuestan.
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=io.github.yeiner00.testudio"><strong>Descargar en Google Play</strong></a> ·
  <a href="https://yeiner00.github.io/testudio/#demo">Probar un test en el navegador</a> ·
  <a href="https://yeiner00.github.io/testudio/privacidad.html">Privacidad</a>
</p>

<p align="center">En español · Sin cuenta · Sin anuncios · <a href="CHANGELOG.md">Novedades</a></p>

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

Prueba **El sistema solar**, un mazo de 20 preguntas con explicaciones. Sus cuatro unidades cubren el Sol, los movimientos de la Tierra, los planetas y los cuerpos menores. Incluye los cuatro tipos de ejercicio.

[Descargar el mazo JSON](https://github.com/Yeiner00/testudio/raw/refs/heads/main/play-store/sistema-solar.json) · [Ver el contenido](play-store/sistema-solar.json)

En la biblioteca, toca **+ → Tengo un archivo** y selecciona el JSON. También puedes copiar el contenido y elegir **Pegar o escribir JSON**. Puedes usar este ejemplo para practicar en Testudio.

Cada mazo admite hasta 2.000 preguntas y 2 MiB, con un máximo de 16 MiB por lote. Al exportar un mazo puedes compartir las preguntas, respuestas y explicaciones sin incluir tu historial de práctica.

## Privacidad y uso sin conexión

Puedes estudiar sin conexión. Tus mazos y tu progreso se guardan en el dispositivo. Según tus ajustes, Android puede incluirlos en copias de seguridad o transferirlos a otro teléfono.

La opción **Crear mazo con IA** prepara instrucciones para una aplicación externa que tú eliges. Evita compartir datos privados y revisa las respuestas antes de importar el mazo.

## Compilar y ejecutar las pruebas

La [guía de desarrollo](DESARROLLO.md) explica la arquitectura, el almacenamiento, el repaso espaciado y el formato de los mazos. Para trabajar con el código, consulta la [licencia](LICENSE).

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

[Informa de un error o sugiere una mejora](https://github.com/Yeiner00/testudio/issues/new/choose). Si el problema afecta a la seguridad o a datos privados, usa el [canal de seguridad](SECURITY.md).

## Licencia

**© 2026 Yeiner Castro. Todos los derechos reservados.**

Puedes consultar el código de Testudio para aprender cómo funciona. Para modificarlo, redistribuirlo o usarlo comercialmente, [solicita autorización por escrito](mailto:yeiner00@gmail.com). Se respetan los permisos previstos por la ley y las condiciones de GitHub.

Los componentes de terceros conservan sus propias licencias. Consulta el [aviso completo](LICENSE).
