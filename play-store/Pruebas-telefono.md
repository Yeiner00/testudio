# Testudio 1.0 (3) en el Redmi

30 de diciembre de 2026 · Android 16 · 25062RN2DL · 1080 × 2340 px

## Historial de actualización

La versión anterior de Testudio Prueba coincidía por SHA-256 con el APK 1.0 (1). Faltaban el acceso al asistente, el campo de tema, la revisión y el acceso directo para pegar. El AAB anterior tenía la misma carencia. La aplicación de desarrollo se mantiene separada.

Antes de actualizar se ensayó el paso de la base de datos 4 a 7 en una copia temporal con las operaciones de migración del proyecto. Se conservaron los valores previos de mazos, preguntas y sesiones. La integridad y las claves foráneas pasaron la comprobación.

El paquete io.github.yeiner00.testudio.prueba se actualizó sobre la instalación anterior con la misma firma, sin desinstalar ni borrar datos. La huella SHA-256 del APK instalado coincidió con el archivo de la entrega. El arranque en frío llevó a la biblioteca con los dos ejemplos originales de cuatro preguntas cada uno.

## Interfaz verificada en la compilación 2

- La biblioteca muestra el logotipo actualizado, el buscador y el acceso a Acerca de Testudio.
- El botón + abre Nuevo mazo con tres opciones. Crear mazo con IA figura en primer lugar como opción recomendada. También aparecen Tengo un archivo y Pegar o escribir JSON.
- El asistente muestra el paso 1 de 3, el tema, las cantidades 20, 40, 60 y 80, la opción de agregar apuntes, el aviso de privacidad y las dos acciones para enviar o copiar.
- Las tres primeras capturas proceden de la versión actualizada en el teléfono.

## Importación desde el portapapeles

En la compilación 2, al volver desde otra aplicación había que pegar la respuesta manualmente. La compilación 3 corrigió la detección automática al recuperar el foco. Se probaron ambas versiones con el mismo mazo sobre el sistema solar.

Resultados de la compilación 3 en el Redmi con una aplicación externa y un único mazo de prueba.

- Al volver a Testudio, se abrió la revisión sin importar el mazo hasta recibir confirmación.
- Al elegir «Pegar otra respuesta», el campo quedó vacío y no volvió a cargar la respuesta anterior.
- El asistente rechazó un JSON incompleto y permitió corregirlo.
- El mazo importado conservó las 20 preguntas, las cuatro unidades y sus introducciones. Se respondió la primera pregunta y se comprobó el avance a la segunda.
- Tras cerrar y abrir Testudio, se conservaron el mazo, su grupo y los dos ejemplos originales.

El rechazo del texto incompleto funciona. El mensaje muestra una orientación en español y un detalle técnico del lector de JSON en inglés. Conviene evaluar si ese detalle debe aparecer solo al copiar el error.
