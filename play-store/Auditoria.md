# Testudio 1.0 (3) · Revisión de publicación

30 de diciembre de 2026 · io.github.yeiner00.testudio · Android 7.0 o posterior · API objetivo 36

## Origen de la diferencia

La versión 1.0 (1) se había construido desde una copia que precede al nuevo asistente. El APK instalado y el AAB antiguo carecían de sus accesos. La rama local release/google-play integra el flujo de creación de mazos de la PR 11 y la corrección de navegación 5652228 con la bienvenida, Acerca de, la política y la configuración de publicación. Las variantes de prueba y publicación comparten las pantallas y la optimización. Cambian el identificador, el nombre que se ve en el teléfono y la firma.

La compilación 3 corrige la detección de mazos al regresar de otra app. La ventana del asistente recibe el foco mientras la biblioteca queda detrás. El pegado manual sigue disponible.

## Verificaciones locales

- 63 pruebas automáticas superadas, sin errores ni omisiones. Incluyen navegación, creación con IA mediante respuesta simulada, pegado y revisión, importación, grupos, práctica, progreso y control de entradas no válidas.
- Android Lint terminó con cero errores y 20 advertencias. Detalle por categoría al final.
- Se verificaron el AAB original y el de entrega con la clave local de subida. El contenido de la aplicación coincide con el original de Gradle. Bundletool validó la estructura del paquete.
- El manifiesto de publicación desactiva la depuración y no pide permiso de Internet ni acceso general al almacenamiento. Se comprobaron las licencias de las fuentes y la alineación de las bibliotecas nativas para páginas de 16 KiB.
- Se comprobaron el código de versión y los controles del asistente en el APK de prueba, el APK de publicación y el AAB. Consulta Pruebas-telefono.md para ver el alcance de la prueba física.

## Antes de distribuir

1. Se verificó el aviso «Crear con IA» en la URL pública. Comprueba que los formularios de Play Console reflejen el uso del portapapeles, las copias y las acciones iniciadas por el usuario.
2. Prueba el AAB en una pista interna. Comprueba el primer inicio con una instalación limpia, la ida y vuelta con la aplicación de IA que elijas y las funciones de estudio. Revisa el informe previo al lanzamiento y las pruebas que exija la cuenta.
3. Conserva la clave de subida y su respaldo fuera del proyecto. Los datos del prototipo y la versión de prueba están en espacios independientes. Los mazos exportados no contienen el historial.

## Huellas SHA-256

- Testudio-1.0-3.aab · 9ea35b013569b16628d49abe8f9edf9c7ad8d74446b14e63f87173c8bf75bde3
- Testudio-Prueba-1.0-3.apk · 23402303beb7c8f415c044e05c43467c9211d9aca429ffcccd5869dc26004896

## Avisos de Lint

- GradleDependency · 4
- NewerVersionAvailable · 1
- OldTargetApi · 1
- PluralsCandidate · 7
- UnusedResources · 5
- UseKtx · 2

El aviso sobre la API compara el destino con el SDK más reciente. La app apunta a Android 16. Consulta los [requisitos de Google Play](https://support.google.com/googleplay/android-developer/answer/11926878?hl=es) al hacer la subida. Revisa las actualizaciones de dependencias y los avisos de textos plurales en el siguiente ciclo.
