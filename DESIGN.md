---
name: Testudio
description: Repasa, practica. Tests de repaso espaciado para estudiar de noche.
colors:
  black-canvas: "#000000"
  carbon: "#0F1115"
  carbon-muted: "#181B22"
  carbon-elevated: "#1E222B"
  hairline: "#262A34"
  hairline-strong: "#3A4150"
  input-outline: "#626B7C"
  ink: "#F8FAFC"
  ink-muted: "#94A3B8"
  cobalt: "#60A5FA"
  cobalt-container: "#101D33"
  cobalt-border: "#2563EB"
  correct-green: "#4ADE80"
  correct-container: "#072115"
  correct-border: "#166534"
  wrong-red: "#F87171"
  wrong-container: "#260B0E"
  wrong-border: "#991B1B"
  warning-amber: "#FBBF24"
  warning-container: "#241A06"
  warning-border: "#92400E"
typography:
  display:
    fontFamily: "Plus Jakarta Sans"
    fontSize: "34sp"
    fontWeight: 700
    lineHeight: "40sp"
    letterSpacing: "-0.5sp"
  headline:
    fontFamily: "Plus Jakarta Sans"
    fontSize: "24sp"
    fontWeight: 700
    lineHeight: "30sp"
    letterSpacing: "-0.3sp"
  headline-small:
    fontFamily: "Plus Jakarta Sans"
    fontSize: "20sp"
    fontWeight: 600
    lineHeight: "26sp"
    letterSpacing: "-0.2sp"
  title:
    fontFamily: "Plus Jakarta Sans"
    fontSize: "18sp"
    fontWeight: 600
    lineHeight: "24sp"
  title-medium:
    fontFamily: "Inter"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: "22sp"
  body:
    fontFamily: "Inter"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: "24sp"
  body-medium:
    fontFamily: "Inter"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
  label:
    fontFamily: "Inter"
    fontSize: "14sp"
    fontWeight: 600
    lineHeight: "20sp"
  label-medium:
    fontFamily: "Inter"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
  label-mono:
    fontFamily: "JetBrains Mono"
    fontSize: "11sp"
    fontWeight: 500
    lineHeight: "14sp"
rounded:
  badge: "6dp"
  pressed: "6dp"
  sm: "10dp"
  md: "14dp"
  lg: "18dp"
  xl: "24dp"
  pill: "50%"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  screen: "20dp"
  section: "24dp"
components:
  button-primary:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.black-canvas}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    height: "52dp"
  button-primary-pressed:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.black-canvas}"
    rounded: "{rounded.pressed}"
  button-outlined:
    backgroundColor: "{colors.carbon}"
    textColor: "{colors.ink}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    height: "52dp"
  deck-card:
    backgroundColor: "{colors.carbon-muted}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.lg}"
    padding: "16dp 8dp 14dp 20dp"
  answer-option:
    backgroundColor: "{colors.carbon}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    padding: "14dp 16dp"
  answer-option-selected:
    backgroundColor: "{colors.cobalt-container}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
  answer-option-correct:
    backgroundColor: "{colors.correct-container}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
  answer-option-wrong:
    backgroundColor: "{colors.wrong-container}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
  text-field:
    backgroundColor: "{colors.carbon}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    height: "48dp"
  badge:
    backgroundColor: "{colors.carbon-muted}"
    textColor: "{colors.ink-muted}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.badge}"
    padding: "3dp 8dp"
  fab:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.black-canvas}"
    rounded: "16dp"
---

# Design System: Testudio

## Overview

**Creative North Star: "El Cuaderno Nocturno"**

Testudio es un cuaderno de estudio dado la vuelta: tinta clara sobre papel negro, márgenes ordenados y color solo donde hay algo que corregir o decidir. Se usa de noche, en la cama o en el escritorio con la luz apagada, sobre pantallas OLED. Por eso el lienzo es negro puro, las superficies son carbón apenas más claro y la tinta es casi blanca. Nada brilla sin motivo.

La densidad es la de un cuaderno bien llevado. Cada pantalla tiene una tarea (elegir mazo, responder, revisar) y todo lo demás recede. La jerarquía sale del peso y el tamaño de la tipografía, no del color. El único acento, cobalto, marca lo que el usuario ha seleccionado. El verde, el rojo y el ámbar son tinta de corrección: aparecen después de responder, nunca antes.

Los componentes son táctiles y seguros. Los botones del quiz cierran sus esquinas al pulsarlos y las vuelven a abrir con un muelle (Material 3 Expressive). Cada selección vibra con un tick háptico, y las transiciones entre preguntas se deslizan en la dirección del avance.

**Key Characteristics:**
- Solo oscuro, con lienzo negro puro (#000000) para OLED. Sin Dynamic Color: la marca es la tinta monocroma más un acento.
- Tinta principal casi blanca. El botón primario es tinta sobre negro, no un color de marca.
- Un acento (cobalto) para la selección. Los colores de estado solo aparecen tras evaluar una respuesta.
- Profundidad por capas tonales y bordes finos, sin sombras.
- Movimiento con muelles del `MotionScheme.expressive()`, con feedback háptico en cada decisión.

## Colors

Una paleta casi monocroma de carbón y tinta, con un azul cobalto para la selección y tres tintas de corrección.

### Primary
- **Tinta de Cuaderno** (#F8FAFC): texto principal, botón primario relleno, FAB, barra de progreso llena. Es el `primary` y el `onSurface` del esquema.

### Secondary
- **Cobalto de Subrayado** (#60A5FA): selección del usuario (opción elegida, filtro activo, pareja enlazada), cursor y recuento de preguntas. Su contenedor es **Azul Medianoche** (#101D33) y su borde **Cobalto Profundo** (#2563EB).

### Tertiary
- **Verde Corrección** (#4ADE80) sobre **Verde Bosque Nocturno** (#072115), con borde #166534: respuesta correcta, estado "Lista ahora".
- **Rojo Tachón** (#F87171) sobre **Granate Profundo** (#260B0E), con borde #991B1B: respuesta incorrecta, acciones destructivas.
- **Ámbar de Marcapáginas** (#FBBF24) sobre #241A06, con borde #92400E: preguntas marcadas para revisar y estado "Reforzar".

### Neutral
- **Negro OLED** (#000000): lienzo de todas las pantallas.
- **Carbón** (#0F1115): tarjetas, hojas, diálogos, menús y barra inferior del quiz.
- **Carbón Mate** (#181B22): tarjetas de mazo, insignias y rellenos discretos dentro de una superficie.
- **Carbón Elevado** (#1E222B): segmentos de progreso vacíos.
- **Línea de Margen** (#262A34): bordes decorativos y divisores. No sirve como límite de un control (1.3:1).
- **Línea de Margen Fuerte** (#3A4150): borde de tarjetas de mazo y botones outlined.
- **Contorno de Campo** (#626B7C): borde de campos de texto sin foco (3.5:1, cumple WCAG 1.4.11).
- **Tinta Gris** (#94A3B8): texto secundario e iconos inactivos (6.7–8.2:1 sobre las superficies).

### Named Rules
**La Regla del Subrayado.** El cobalto significa "lo que has elegido". No se usa para decorar, ni como color de marca, ni para títulos.

**La Regla de la Tinta de Corrección.** Verde y rojo solo aparecen después de evaluar una respuesta, o como estado de una pregunta. Nunca como acento de interfaz.

**La Regla del Rol.** Las pantallas leen colores por rol (`InkPrimary`, `SurfaceWhite`, `CobaltAccent`…). Esos tokens de `ui/theme/Color.kt` se resuelven a través de `MaterialTheme.colorScheme` y `LocalTestudioColors`. La paleta cruda (`TestudioPalette`) es interna del tema; un hex nuevo en una pantalla es un error.

## Typography

**Display Font:** Plus Jakarta Sans (fallback: sans del sistema)
**Body Font:** Inter
**Label/Mono Font:** JetBrains Mono

**Character:** Plus Jakarta Sans da a títulos y enunciados un tono redondo y cercano. Inter lleva el cuerpo y los controles con neutralidad. JetBrains Mono queda para lo que es medida: letras de opción (A, B, C), contadores ("3/10", "12/40") y JSON.

### Hierarchy
- **Display** (700, 34sp, 40sp): reservado. Ninguna pantalla lo usa hoy.
- **Headline** (700, 24sp, 30sp): título del resumen de práctica.
- **Headline Small** (600, 20sp, 26sp; 28sp en el quiz): enunciado de la pregunta y título de hojas.
- **Title** (600, 18sp, 24sp): título de mazo (en 700), títulos de diálogo y barras superiores.
- **Title Medium** (Inter 600, 16sp, 22sp): cabeceras de sección y texto de opción en filtros.
- **Body** (Inter 400, 16sp, 24sp): texto de opciones de respuesta y explicaciones.
- **Body Medium** (Inter 400, 14sp, 20sp): descripciones, mensajes de diálogo, menús.
- **Label** (Inter 600, 14sp): texto de botones.
- **Label Medium** (Inter 500, 12sp): insignias, metadatos y contadores.
- **Label Mono** (JetBrains Mono 500, 11sp): letra de opción y números de pareja.

### Named Rules
**La Regla del sp.** Todo tamaño de texto está en sp y sale de `MaterialTheme.typography`. Los controles con texto usan `heightIn(min = …)`, nunca una altura fija, para crecer con la fuente del sistema.

## Layout

Una sola columna centrada con ancho máximo de 640dp (la barra inferior del quiz, 600dp) y márgenes laterales de 20dp. En tablet y en horizontal la columna no se estira: queda centrada sobre el negro. Si la ventana mide menos de 480dp de alto (teléfono en horizontal), la cabecera del quiz junta título y progreso en una sola fila.

El ritmo vertical usa 4, 8, 10, 12, 14, 16 y 24dp: 14dp entre tarjetas de mazo, 10dp entre opciones de respuesta y 16dp entre bloques del quiz. Las listas reservan 96dp abajo para no quedar bajo el FAB. Todo respeta `WindowInsets.safeDrawing` (edge-to-edge, incluido el teclado).

## Elevation & Depth

Sin sombras. La profundidad sale de capas tonales: negro → carbón → carbón mate → carbón elevado, y cada paso es un plano más cercano. Las superficies interactivas llevan un borde de 1dp, que pasa a 1.5dp cuando están seleccionadas o evaluadas.

### Named Rules
**La Regla de la Página Plana.** Nada flota sobre el papel. Una tarjeta se distingue por su tono y su borde, no por una sombra.

## Shapes

Esquinas redondeadas suaves y consistentes: 10dp en controles pequeños y filtros, 14dp en opciones, campos y botones, 18dp en tarjetas de mazo y 24dp en hojas. Las insignias usan 6–8dp y los contadores son píldoras (50%). Al pulsar un botón del quiz, sus esquinas bajan de 14dp a 6dp.

## Components

### Buttons
- **Shape:** 14dp (`shapes.medium`); en el quiz se cierra a 6dp al pulsar y vuelve con muelle.
- **Primary:** tinta (#F8FAFC) con texto negro, 52dp de alto mínimo y Label 14sp. Una acción primaria por pantalla.
- **Outlined:** sin relleno, borde Línea de Margen Fuerte, texto en tinta.
- **Text:** acciones de diálogo. "Eliminar" y "Salir" van en Rojo Tachón y la acción afirmativa en cobalto.
- **Icon:** 48dp mínimo de objetivo táctil (`minimumInteractiveComponentSize`), siempre con `contentDescription`.

### Answer options (componente firma)
- Tarjeta de opción a lo ancho, 14dp de radio, borde de 1dp y letra mono en un círculo de 28dp.
- **Estados:** reposo en carbón; elegida en Azul Medianoche con borde cobalto; correcta en verde con ✓; incorrecta elegida en granate con ✗; el resto baja al 55% de opacidad.
- **Semántica:** opción única y Verdadero/Falso son `Role.RadioButton` dentro de un `selectableGroup`; múltiple es `Role.Checkbox`. Tras evaluar, `stateDescription` dice el veredicto ("Tu elección, incorrecta"), y el cuadro de explicación es una live region educada.
- **Háptica:** `CLOCK_TICK` al elegir.

### Deck cards
- Carbón Mate, borde Línea de Margen Fuerte, 18dp de radio y padding 16/20dp.
- Título en Title 700 (dos líneas máximo), descripción en Tinta Gris y metadatos con iconos de 14–15dp.
- Menú de desbordamiento con todas las acciones del mazo; "Eliminar" en rojo y con confirmación.

### Inputs / Fields
- Carbón con borde Contorno de Campo (#626B7C) sin foco y cobalto con foco. Radio de 14dp.
- El buscador usa la decoración de `OutlinedTextField` con 48dp de alto mínimo, en vez de los 56dp estándar.

### Chips / Badges
- Insignias de estado de 6dp de radio, Label Medium y fondo del contenedor de su color de estado (ámbar por reforzar, verde lista, gris en espera).

### Navigation
- Pila simple con `NavHost`: biblioteca → mazo → quiz. Sin barra de navegación global.
- Barra superior Material en las pantallas secundarias. El quiz usa una cabecera propia: cerrar, título y progreso segmentado.
- El botón Atrás del sistema siempre funciona. En la raíz sale de la app sin pedir "toca otra vez". En un quiz con respuestas, primero confirma.

## Do's and Don'ts

### Do:
- **Do** leer cada color de un token semántico de `ui/theme/Color.kt`. Para un rol nuevo, añádelo al esquema o a `TestudioExtendedColors`, no a la pantalla.
- **Do** usar `heightIn(min = 48–52dp)` en cualquier control con texto.
- **Do** dar a cada control con estado su rol y su estado de accesibilidad (`selected`, `toggleableState`, `stateDescription`).
- **Do** mover el texto visible a `strings.xml`, con plurales (`questions_count`) cuando hay un número.
- **Do** pedir confirmación antes de una acción que borra datos o reprograma el repaso.

### Don't:
- **Don't** usar color para comunicar el resultado sin texto o estado accesible que lo acompañe.
- **Don't** añadir sombras: la profundidad es tonal.
- **Don't** usar cobalto como decoración ni el verde o el rojo antes de evaluar.
- **Don't** fijar alturas (`.height(52.dp)`) en botones, campos o tarjetas con texto.
- **Don't** interceptar Atrás en la raíz de la app.
- **Don't** usar el borde Línea de Margen (#262A34) como límite de un campo: no llega a 3:1.
