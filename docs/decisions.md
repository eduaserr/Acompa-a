# Decisiones técnicas — Sprint 1

## 1. Módulos reducidos

El handoff propone muchos módulos (`database`, `sync`, `voice`, `domain`, `data`, etc.).
En Sprint 1 solo se crean módulos con código real:

- `core:common`, `core:design`, `core:navigation`
- `feature:home`, `feature:family`
- `app`

**Motivo:** evitar módulos Gradle vacíos que ralentizan el build y ensucian la arquitectura.
Se añadirán en el sprint que introduzca su primera implementación.

## 2. Package `es.acompanha`

Se evita la ñ en identificadores Java/Kotlin. El nombre de producto sigue siendo **Acompaña**.

## 3. Toolchain

- AGP 8.13.2 (línea 8.x madura) en lugar de AGP 9.x para reducir riesgo de cambios de DSL.
- Kotlin 2.2.20 + Compose Compiler Gradle Plugin.
- `compileSdk`/`targetSdk` 36, `minSdk` 26 (APIs modernas de notificaciones y exact alarms).
- Bytecode objetivo JVM 17; el entorno CI/local puede usar JDK 21.

## 4. Selección de perfil sin autenticación

Sin Firebase aún, existe una pantalla inicial de elección de rol (persona mayor / familiar)
para poder navegar ambas experiencias. Se sustituirá por auth + DataStore en Sprint 6.

## 5. Placeholders navegables

Los botones de Medicamentos, Agenda, Hablar, etc. no están “vacíos”: navegan a
`PlaceholderScreen` con mensaje claro. Cumple la regla de no dejar botones sin implementar
sin adelantar lógica de sprints posteriores.

## 6. Secretos y handoff

- `.agents/` está en `.gitignore` (handoff local, no es código de producto).
- `google-services.json`, keystores y `.env` también ignorados.
- `local.properties` es local (ruta del SDK) y no se versiona.
