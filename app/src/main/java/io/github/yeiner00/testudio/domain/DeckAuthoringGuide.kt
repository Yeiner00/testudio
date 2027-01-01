package io.github.yeiner00.testudio.domain

/**
 * Instructions the user can paste into an AI chat to get a deck that works as a short course:
 * units in teaching order, three levels per unit, and options that cannot be guessed by
 * their length or wording. Kept in one place so the in-app guide and any deck written by
 * hand follow the same rules.
 */
object DeckAuthoringGuide {

    const val DEFAULT_QUESTION_COUNT = 40
    val QUESTION_COUNT_OPTIONS = listOf(20, 40, 60, 80)

    /** Prompt with the blanks left for the user to fill in, as copied from the guide. */
    val AI_PROMPT: String get() = promptBody() + """

TEMA: [escribe aquí el tema]
CANTIDAD DE PREGUNTAS: [por ejemplo 60]
MATERIAL DE APOYO (opcional): [pega aquí apuntes o un texto base]
    """.trimEnd()

    /**
     * Prompt with the topic, question count and optional study material already filled in,
     * so the user only has to paste it into the AI chat.
     */
    fun buildPrompt(topic: String, questionCount: Int, material: String = ""): String = buildString {
        append(promptBody())
        append("\n\nTEMA: ").append(topic.trim())
        append("\nCANTIDAD DE PREGUNTAS: ").append(questionCount)
        val notes = material.trim()
        if (notes.isNotEmpty()) {
            append("\nMATERIAL DE APOYO (basa las preguntas en este texto):\n").append(notes)
        }
    }

    /**
     * Follow-up for the same AI chat: lists what is wrong with the deck it wrote and asks for
     * the whole corrected JSON. The chat still has the JSON, so it is not pasted again.
     */
    fun buildFixPrompt(problems: List<String>): String = buildString {
        append("El JSON que me diste para Testudio tiene estos problemas:\n")
        problems.forEach { append("- ").append(it).append('\n') }
        append("\nCorrígelos siguiendo las mismas reglas de antes y responde solo con el JSON completo corregido, dentro de un único bloque de código ```json.")
    }

    private fun promptBody(): String = """
Actúa como diseñador instruccional. Crea un mazo de preguntas para la app Testudio sobre el tema indicado al final. El mazo debe funcionar como un curso corto de repaso: primero los conceptos base, luego cómo se relacionan y al final su uso en situaciones reales.

ESTRUCTURA
- Divide el tema en 4 a 8 unidades ("unit"), de lo más básico a lo más avanzado. Cada unidad se apoya en las anteriores.
- Marca cada pregunta con su nivel ("level"):
  1 = Concepto: qué es, para qué sirve, cómo se llama.
  2 = Relación: diferencias, causas, consecuencias, comparación entre conceptos.
  3 = Aplicación: un caso breve, un diagnóstico o una decisión que exige usar lo aprendido.
- Dentro de cada unidad ordena las preguntas por nivel: 1, luego 2, luego 3. En total, cerca de 40% nivel 1, 35% nivel 2 y 25% nivel 3.
- Puedes cerrar con una unidad "Integración" que mezcle conceptos de varias unidades en casos de nivel 3.
- Escribe una introducción por unidad en "units": 2 o 3 ideas clave, una frase corta cada una (máximo ~120 caracteres). La app la muestra antes de la primera pregunta de la unidad. Usa solo datos que luego se pregunten.
- Pregunta cada concepto importante al menos dos veces desde ángulos distintos (definición, contraste, caso).

TIPOS (solo estos tres)
- "single_choice": 4 opciones y una correcta ("correctIndex", empieza en 0).
- "multiple_choice": 4 o 5 opciones con 2 o 3 correctas ("correctIndices"). Varía cuántas son correctas.
- "true_false": una afirmación ("correctAnswer": true o false). Mitad verdaderas y mitad falsas; las falsas son errores comunes y creíbles, no negaciones artificiales.
- Proporción sugerida: 60% single_choice, 20% multiple_choice, 20% true_false.

REGLAS PARA QUE NO SE ADIVINE
- Todas las opciones de una pregunta tienen largo parecido (máximo ~20% de diferencia) y la misma forma gramatical.
- La correcta NO es la más larga, la más técnica ni la más detallada.
- Los distractores son conceptos reales del mismo tema que se confunden con la respuesta (errores típicos), nunca opciones absurdas.
- Prohibido: "todas las anteriores", "ninguna de las anteriores", "A y B" u opciones que dependan de su posición (la app las baraja).
- No pongas palabras absolutas (siempre, nunca, solo) únicamente en las incorrectas.
- No repitas en la correcta palabras clave del enunciado que no aparezcan en las demás.

LARGO
- Enunciado: máximo ~120 caracteres (casos de nivel 3: máximo ~200).
- Opciones: máximo ~70 caracteres.
- Explicación: 2 o 3 frases cortas, máximo ~250 caracteres.

EXPLICACIÓN ("explanation")
Es el texto que enseña y se muestra al responder. Di por qué la respuesta es correcta (la idea o regla de fondo) y por qué falla la opción incorrecta más tentadora. No repitas el enunciado.

PRECISIÓN
No inventes datos, cifras, leyes ni artículos. Si no estás seguro de un dato, no hagas esa pregunta.

FORMATO DE SALIDA
Entrega el mazo como JSON válido dentro de UN SOLO bloque de código que empiece con ```json y termine con ```, para que se pueda copiar con el botón "Copiar código" del chat. No escribas nada fuera del bloque y no lo dividas en varios bloques. Usa solo comillas rectas ("), sin comentarios ni comas sobrantes. Estructura:
{
  "title": "...",
  "description": "Una frase con lo que cubre el curso",
  "group": "opcional, por ejemplo Redes",
  "units": [
    { "name": "...", "intro": ["Idea clave 1", "Idea clave 2", "Idea clave 3"] }
  ],
  "questions": [
    { "type": "single_choice", "unit": "...", "level": 1, "prompt": "...", "options": ["...", "...", "...", "..."], "correctIndex": 2, "explanation": "..." },
    { "type": "multiple_choice", "unit": "...", "level": 2, "prompt": "...", "options": ["...", "...", "...", "..."], "correctIndices": [0, 3], "explanation": "..." },
    { "type": "true_false", "unit": "...", "level": 1, "prompt": "...", "correctAnswer": false, "explanation": "..." }
  ]
}
    """.trimIndent()
}
