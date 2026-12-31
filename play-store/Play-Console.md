# Testudio · Primera publicación

Usa Testudio-1.0-3.aab. La compilación 3 corrige la detección automática de la respuesta al volver de una IA externa. Las primeras tres capturas corresponden a la interfaz de la compilación 2, que se conserva en la 3. Ejemplo-revision.json es un recurso de prueba local. Puedes pegar su contenido en el paso de respuesta o importarlo mediante el selector de archivos.

## 1. Identidad y distribución

- Crea una aplicación con idioma predeterminado español (Latinoamérica). Confirma antes de publicar los países, el precio y el público real. Elige Educación si coincide con el uso previsto.
- El paquete del primer AAB es `io.github.yeiner00.testudio`. Conserva ese identificador en las actualizaciones. Play requiere un código de versión nuevo para cada subida posterior.
- Comprueba la identidad de desarrollador y el estado del [registro del nombre del paquete](https://support.google.com/googleplay/android-developer/answer/16984799). Google intenta registrar las aplicaciones automáticamente. Si aparece como registrado, puedes continuar. Si queda pendiente, sigue el aviso de Play Console antes del lanzamiento.
- La aplicación de prueba y el prototipo anterior usan otros identificadores. Instalar desde Play crea un espacio de datos independiente. Si quieres llevar mazos del prototipo, expórtalos antes. El JSON no incluye estadísticas ni historial.
- En la primera entrega configura [Play App Signing](https://developer.android.com/studio/publish/app-signing). La clave local firma la subida. Se recomienda que Google genere y proteja la clave de distribución.
- Usa el AAB de publicación. No subas el APK de prueba, el almacén de claves, la contraseña ni el proyecto completo.

## 2. Contenido de la aplicación

Respuestas sugeridas para esta versión según el código y el manifiesto. Comprueba que coincidan con la versión que se suba y responde los formularios que aparezcan en tu cuenta.

| Apartado | Respuesta sugerida |
| --- | --- |
| Política de privacidad | https://yeiner00.github.io/testudio/privacidad.html |
| Anuncios | No contiene anuncios. |
| Acceso de revisión | Testudio no requiere inicio de sesión. Toca «Ir a mis mazos» y abre un ejemplo, o pulsa + y «Crear mazo con IA». El asistente copia o comparte instrucciones con una app externa que el usuario elige. Se puede probar la revisión pegando un JSON sin cuenta externa. |
| Seguridad de los datos | Sin permiso de Internet, anuncios, SDK de IA ni analítica. El usuario decide cuándo copiar o compartir tema y apuntes con otra aplicación mediante el selector de Android. El asistente lee el portapapeles en el paso de respuesta al recuperar el foco. Revisa en el formulario vigente los envíos iniciados por el usuario, las exportaciones y el soporte por correo. |
| Cuentas | Testudio no crea cuentas. Las aplicaciones externas tienen sus propias condiciones. No se necesita una página de eliminación de cuentas. La política explica cómo borrar los datos locales. |
| Clasificación de contenido | Completa el cuestionario IARC según los ejemplos incluidos y las funciones reales. No hay chat, red social ni publicación de mazos a otros usuarios desde Testudio. |
| Público objetivo | Elige las edades a las que realmente diriges la ficha y el producto. Si incluye niños, revisa las políticas de Familias antes del envío. La categoría Educación por sí sola no determina la edad. |
| Salud, finanzas y gobierno | La app permite estudiar. No presta servicios médicos, financieros ni gubernamentales. Responde las declaraciones correspondientes si aparecen. |
| Permisos sensibles | Sin acceso general a archivos. La selección y creación de documentos utilizan el selector de Android. |

La política publicada indica que el correo de soporte se elimina al resolver la consulta salvo obligación legal. Mantén esa práctica o actualiza el texto antes de publicar.

## 3. Ficha y revisión

1. Copia los textos de ficha.md, añade el contacto, el icono, el gráfico de funciones y las capturas de teléfono.
2. Prueba primero en una pista interna. Revisa las advertencias de integridad, los resultados del informe previo al lanzamiento y las pruebas de instalación desde Play.
3. Si la cuenta es personal y fue creada después del 13 de noviembre de 2023, revisa el requisito de prueba cerrada para esta aplicación. Google señala un mínimo de 12 participantes inscritos de forma continua durante 14 días antes de solicitar acceso a producción. Conserva la retroalimentación y los cambios realizados. Comprueba qué exige el panel de Testudio aunque ya hayas publicado Rolendario.
4. Prueba en otro tamaño de pantalla y con fuente grande. Importa también un mazo propio, expórtalo y vuelve a abrirlo. Revisa la restauración en otro dispositivo si usas copias de Android.
5. Resuelve los avisos de Play Console antes de solicitar la revisión. No se ha enviado esta app a revisión.

## Documentación oficial consultada

- [Configuración y ficha](https://support.google.com/googleplay/android-developer/answer/9859152) y [recursos gráficos](https://support.google.com/googleplay/android-developer/answer/9866151).
- [Contenido de la aplicación](https://support.google.com/googleplay/android-developer/answer/9859455), [datos de usuario](https://support.google.com/googleplay/android-developer/answer/10144311) y [Seguridad de los datos](https://support.google.com/googleplay/android-developer/answer/10787469).
- [Nivel de API objetivo](https://support.google.com/googleplay/android-developer/answer/11926878), [páginas de 16 KB](https://developer.android.com/guide/practices/page-sizes) y [pruebas de cuentas personales](https://support.google.com/googleplay/android-developer/answer/14151465).
