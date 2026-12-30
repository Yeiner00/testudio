# Testudio 1.0 (2) en el Redmi

30 de diciembre de 2026 · Android 16 · 25062RN2DL · 1080 × 2340 px

## Actualización y datos

La versión anterior de Testudio Prueba coincidía por SHA-256 con el APK 1.0 (1). Faltaban el acceso al asistente, el campo de tema, la revisión y el acceso directo para pegar. El AAB anterior tenía la misma carencia. La aplicación de desarrollo se mantiene separada.

Antes de actualizar se ensayó el paso de la base de datos 4 a 7 en una copia temporal con las operaciones de migración del proyecto. Se conservaron los valores previos de mazos, preguntas y sesiones. La integridad y las claves foráneas pasaron la comprobación.

El paquete io.github.yeiner00.testudio.prueba se actualizó sobre la instalación anterior con la misma firma, sin desinstalar ni borrar datos. La huella SHA-256 del APK instalado coincidió con el archivo de la entrega. El arranque en frío llevó a la biblioteca con los dos ejemplos originales de cuatro preguntas cada uno.

## Interfaz verificada en el dispositivo

- La biblioteca muestra el logotipo actualizado, el buscador y el acceso a Acerca de Testudio.
- El botón + abre Nuevo mazo con tres opciones. Crear mazo con IA figura en primer lugar como opción recomendada. También aparecen Tengo un archivo y Pegar o escribir JSON.
- El asistente muestra el paso 1 de 3, el tema, las cantidades 20, 40, 60 y 80, la opción de agregar apuntes, el aviso de privacidad y las dos acciones para enviar o copiar.
- Las tres primeras capturas proceden de la versión actualizada en el teléfono.

## Alcance

En las pruebas automáticas con Android simulado se completaron los pasos de copiar instrucciones, pegar una respuesta de ejemplo, revisar e importar. También se probó el pegado directo. No se enviaron mensajes a una IA externa. Queda probar el intercambio completo con una aplicación de IA y una instalación desde una pista interna de Google Play.
