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

## Prueba real del creador con ChatGPT

Se usó un chat nuevo y una sola solicitud de ejemplo, sin adjuntar documentos ni apuntes personales. En la compilación 2 se eligió «Enviar a la IA» con el tema Sistema solar. El selector de Android abrió ChatGPT con 3.929 caracteres de instrucciones, el tema correcto y un total de 20 preguntas. Al copiar el código completo y volver, el asistente se quedó en el paso 2. Pulsar «Pegar» y «Revisar mazo» sí funcionó.

La compilación 3 observa la ventana de la hoja del asistente, que recibe el foco al volver. Se instaló como actualización con la misma firma de prueba y se verificó que su SHA-256 coincide con el APK entregado. Se reutilizó el chat anterior para comparar las dos compilaciones con exactamente la misma respuesta.

| Operación en la compilación 3 | Resultado en el Redmi |
| --- | --- |
| Abrir +, elegir «Crear mazo con IA», escribir el tema y pulsar «Solo copiar» | Avanzó al paso de respuesta sin confundir las instrucciones con un mazo. |
| Volver al chat de prueba, pulsar «Copiar código» y regresar a Testudio | Mostró «Tomado del portapapeles» y el paso 3 sin pulsar «Pegar». El mazo aún no se había importado. |
| Pulsar «Pegar otra respuesta» | Volvió al campo vacío. No se volvió a cargar el texto que ya se había revisado. |
| Escribir un texto incompleto y revisarlo | Se bloqueó la importación y apareció el botón para pedir una corrección. No se envió una segunda consulta. |
| Pegar de nuevo el JSON y revisarlo | Coincidieron los 13.651 caracteres con la primera respuesta. El resumen contó 20 preguntas, 4 unidades y 4 introducciones. |
| Confirmar «Importar mazo» | El total pasó de dos a tres mazos. «El sistema solar» apareció en el grupo Astronomía. |
| Abrir el mazo y responder | Se vio la introducción de la primera unidad, la aplicación calificó «Una estrella activa» como correcta, mostró la explicación y avanzó a la segunda pregunta. Se salió antes de completar el test. |
| Cerrar la app por completo y abrirla de nuevo | Se conservaron el mazo de 20 preguntas, su grupo y los dos ejemplos originales de cuatro preguntas, ambos sin realizar. |

## Alcance

Se comprobó una respuesta real de ChatGPT en el Redmi. El JSON incluye 12 preguntas de opción única, 4 de selección múltiple y 4 de verdadero o falso. Las cuatro unidades tienen cinco preguntas cada una. Se revisó la estructura, la presencia de explicaciones y los índices de respuesta. La verificación del formato no certifica la exactitud de todas las explicaciones. No se probaron otros proveedores de IA, una sesión completa de este mazo ni la distribución a través de Play.

El rechazo del texto incompleto funciona. El mensaje muestra una orientación en español y un detalle técnico del lector de JSON en inglés. Conviene evaluar si ese detalle debe aparecer solo al copiar el error.
