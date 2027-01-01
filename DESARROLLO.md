# Desarrollo de Testudio

Testudio es una aplicación Android de un solo módulo, escrita en Kotlin. La interfaz usa Jetpack Compose y la biblioteca se guarda localmente con Room. Para preparar el entorno y ejecutar las pruebas, consulta el [README](README.md#compilar-y-ejecutar-las-pruebas).

## Cómo se procesa una respuesta

1. [TestudioApplication](app/src/main/java/io/github/yeiner00/testudio/TestudioApplication.kt) mantiene una instancia del repositorio durante la vida del proceso. [TestudioActivity](app/src/main/java/io/github/yeiner00/testudio/TestudioActivity.kt) define la navegación entre la biblioteca, los detalles del mazo y el test.
2. La pantalla envía la respuesta a [QuizSessionViewModel](app/src/main/java/io/github/yeiner00/testudio/ui/screens/QuizSessionViewModel.kt). [QuizEvaluator](app/src/main/java/io/github/yeiner00/testudio/domain/QuizEvaluator.kt) comprueba la respuesta según el tipo de pregunta.
3. [SpacedRepetitionEngine](app/src/main/java/io/github/yeiner00/testudio/domain/SpacedRepetitionEngine.kt) calcula el siguiente repaso. [QuizRepository](app/src/main/java/io/github/yeiner00/testudio/data/repository/QuizRepository.kt) coordina la lectura y escritura de datos. Las pantallas observan los cambios mediante flujos de Kotlin.

## Dónde buscar en el código

Las rutas parten de [io.github.yeiner00.testudio](app/src/main/java/io/github/yeiner00/testudio).

| Carpeta | Responsabilidad |
| --- | --- |
| `ui/screens` | Pantallas y modelos de vista de biblioteca, edición, práctica y resultados. |
| `ui/components` y `ui/theme` | Controles de respuesta, importación, colores y tipografía. |
| `domain` | Validación de mazos, búsqueda, unidades, evaluación y selección de preguntas. |
| `data/model` | Tipos de pregunta, opciones y respuestas del usuario. |
| `data/local` | Entidades, consultas y migraciones de Room. |
| `data/repository` | Acceso a datos, estadísticas y organización de grupos. |

## Datos y compatibilidad con instalaciones existentes

[TestudioDatabase](app/src/main/java/io/github/yeiner00/testudio/data/local/TestudioDatabase.kt) usa el esquema 7. Las tablas `decks`, `questions` y `study_sessions` guardan los mazos, las preguntas con su progreso y las sesiones. Las preferencias `testudio_prefs` conservan, entre otros datos, el orden de los grupos y cuáles están plegados.

Tres identificadores se mantienen desde la versión 1.0 por compatibilidad.

- `io.github.yeiner00.testudio` identifica la aplicación en Google Play.
- [`com.example.MainActivity`](app/src/main/java/com/example/MainActivity.kt) conserva el nombre del componente que los lanzadores de Android pueden haber guardado. La implementación está en `TestudioActivity`.
- `noctis_quiz.db` es el archivo que ya contiene los datos de estudio. Las reglas de copia de seguridad y transferencia de Android usan ese mismo nombre.

Al cambiar el esquema, añade la migración correspondiente y comprueba que se conserven los mazos, las preguntas y las sesiones. Exportar un mazo en JSON solo guarda el material de estudio.

## Cuándo vuelve a aparecer una pregunta

| Resultado | Próximo repaso sugerido |
| --- | --- |
| Primer acierto de una serie | 12 horas |
| Segundo acierto cuando ya toca repasar | 48 horas |
| Aciertos posteriores a su debido tiempo | Intervalo anterior multiplicado por el factor de facilidad, hasta 180 días |
| Error | 15 minutos y reinicio de la serie de aciertos |

Si aciertas antes de la fecha prevista una pregunta que ya habías acertado, se registra el intento y se conserva la fecha. Por ejemplo, si aciertas a las 8 y vuelves a acertar a las 10, el repaso sigue previsto para las 20.

La selección combina preguntas nuevas, errores y repasos pendientes. Los intervalos orientan la selección. Si faltan preguntas para completar un test, pueden aparecer otras antes de su fecha.

## Formato de un mazo

[JsonDeckImporter](app/src/main/java/io/github/yeiner00/testudio/domain/JsonDeckImporter.kt) lee un objeto JSON en UTF-8 con un título y al menos una pregunta. Los índices de las opciones empiezan en cero. En este ejemplo, la opción correcta es la segunda.

```json
{
  "title": "Astronomía",
  "questions": [
    {
      "type": "single_choice",
      "prompt": "¿Qué planeta está más cerca del Sol?",
      "options": ["Venus", "Mercurio", "Tierra"],
      "correctIndex": 1,
      "explanation": "La órbita de Mercurio es la más cercana al Sol."
    }
  ]
}
```

| `type` | Campos de la respuesta |
| --- | --- |
| `single_choice` | `options` con dos o más opciones y un `correctIndex` válido. |
| `multiple_choice` | `options` con dos o más opciones y `correctIndices` con uno o más índices válidos. |
| `true_false` | `correctAnswer` con el valor booleano `true` o `false`. |
| `matching` | `pairs` con al menos dos objetos que contengan `left` y `right`. |

Puedes añadir `description`, `group` y `units` al mazo. Cada unidad tiene un nombre (`name`) y una introducción (`intro`). Usa ese nombre en `unit` y un nivel de 1 a 3 en `level` para organizar las preguntas. Consulta el [ejemplo completo](play-store/sistema-solar.json) y las [pruebas del importador](app/src/test/java/io/github/yeiner00/testudio/TestudioCoreUnitTest.kt).
