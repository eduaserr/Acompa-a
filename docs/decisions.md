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

## 7. Copy de roles (UX)

Textos de la pantalla inicial: **«Soy el usuario»** y **«Soy el familiar»**.
El dominio interno sigue usando `UserRole.ELDER` / `UserRole.FAMILY`.

## 8. Alarmas y calendario: sistema propio (no hijack de apps del sistema)

**Decisión:** Acompaña gestiona sus propios eventos, ocurrencias y avisos
(AlarmManager + notificaciones + Room). No modifica la app Reloj/Alarma del teléfono.

**Motivos:**
- Android no permite controlar de forma fiable las alarmas de otras apps.
- Offline-first, confirmaciones, historial y roles familiares exigen un modelo propio.
- El handoff exige AlarmManager + OccurrenceGenerator + recuperación tras reboot.

**Calendarios externos (futuro, opcional):** importar/sincronizar lectura desde el
Calendar Provider de Google/Samsung como complemento, sin sustituir la fuente de
verdad local de Acompaña. No entra en el alcance local principal.

## 9. Seguridad y privacidad — Sprint 7

- Android Backup se desactiva para evitar exportar datos personales y médicos.
- El tráfico claro está deshabilitado; las funciones remotas deberán usar cifrado TLS.
- Las alarmas, cámara/micrófono y notificaciones solicitan permisos solo cuando se usan.
- No se incluyen credenciales Firebase ni claves privadas en el repositorio.
- Los permisos de autogestión son datos locales hasta que exista un backend autorizado.
- Las instrucciones médicas se muestran como datos de la pauta; Acompaña no recomienda dosis ni modifica tratamientos.

## 10. Criterio de cierre Sprint 7

El candidato se considera construido cuando pasan `./gradlew test lint :app:assembleDebug` y el APK se instala sin errores de manifiesto. Firebase, claves, cuentas reales y políticas remotas requieren configuración externa y no deben asumirse presentes por el estado del repositorio.
