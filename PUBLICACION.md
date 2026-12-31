# Testudio para Google Play

La rama de publicación es `main`. Parte del último asistente de mazos (PR 11) y la corrección de navegación 5652228. La copia antigua de Descargas llamada noctisquiz no incluye ese asistente. Usa esta rama como base para los próximos cambios y comprueba los cambios pendientes en el repositorio de desarrollo antes de generar otra entrega.

## Compilar en Windows

1. Usa JDK 21, el SDK de Android configurado en local.properties, Python 3.10 o superior y PowerShell 7. Conserva la clave existente de subida en el perfil de Windows. Para una copia protegida en otro almacenamiento ejecuta .\tools\Play.ps1 -Backup. No publiques la clave, su contraseña ni los archivos de configuración locales.
2. Incrementa versionCode en app/build.gradle.kts al preparar una actualización. Comprueba las novedades en la ficha y la política de privacidad. Si cambia el texto en privacy.xml, ejecuta .\tools\Privacy.ps1 y publica docs/privacidad.html junto con los cambios en main. GitHub Pages sirve la portada y la política desde docs/. El mapa del sitio se encuentra en https://yeiner00.github.io/testudio/sitemap.xml.
3. Ejecuta estos comandos en la raíz del proyecto. Verifica la ruta de bundletool si cambias de carpeta.

~~~powershell
.\tools\Play.ps1
.\tools\PackagePlay.ps1 -Bundletool ..\output\bundletool-all-1.18.3.jar
~~~

El primer comando genera las variantes optimizadas, ejecuta las pruebas y analiza la versión de publicación con Lint. El segundo verifica las firmas y valida la estructura, el manifiesto, los permisos, las licencias, la alineación y la presencia del asistente en los tres archivos. Revisa la salida antes de distribuir. Las comprobaciones de presencia complementan las pruebas de interacción.

## Probar y entregar

- En el teléfono de prueba actualiza app/build/outputs/apk/prueba/app-prueba.apk mediante adb install -r. La variante tiene el sufijo .prueba y la firma de pruebas de este equipo. Si el certificado no coincide, detente para evitar la pérdida de datos.
- En la biblioteca toca +, abre Crear mazo con IA, completa el tema y la cantidad, revisa el texto de privacidad, copia las instrucciones y prueba una respuesta JSON. Comprueba la revisión antes de importar y prueba la navegación Atrás. Revisa también la guía, los mazos anteriores y una sesión de práctica.
- Para Play Console usa únicamente el AAB producido en build/play. Prueba la instalación desde una pista interna y revisa el informe previo al lanzamiento antes de producción. Mantén los informes y las capturas correspondientes a esa versión en play-store.
