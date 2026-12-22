# Acompaña

Aplicación Android para ayudar a personas mayores a gestionar recordatorios, medicamentos, agenda e interacción por voz, con un perfil de familiar/cuidador sincronizado.

**Estado actual:** Versión 0.8.0 — gestión integrada de medicamentos, recordatorios, agenda, voz local y contactos.

El Sprint 6 mantiene una outbox Room y WorkManager para cambios offline. La vinculación puede representarse localmente con códigos; Cloud Firestore, autenticación y vínculos reales entre dispositivos requieren el proyecto Firebase externo. No se debe considerar activa la sincronización remota hasta incorporar el archivo de configuración y reglas de seguridad.

El familiar puede habilitar por separado la autogestión del usuario para recordatorios, medicamentos y agenda. La selección de perfil se recuerda en el dispositivo y solo vuelve a aparecer al cambiar de perfil. Estas preferencias y los datos de actividad son locales por ahora; la edición sincronizada entre dispositivos queda para el Sprint 6.

## Requisitos

- JDK 17+ (probado con OpenJDK 21)
- Android SDK Platform 36 y Build-Tools 35
- Variable `ANDROID_HOME` (o `sdk.dir` en `local.properties`)

## Compilar

```bash
./gradlew :app:assembleDebug
```

APK de depuración: `app/build/outputs/apk/debug/app-debug.apk`

## Probar

```bash
./gradlew test
```

## Estructura de módulos (Sprint 1)

```text
app/                 # Application, MainActivity, NavHost, selección de perfil
core/common/         # Tipos compartidos (UserRole, UiState) — JVM puro
core/design/         # Tema Material3, tipografía grande, botones accesibles
core/navigation/     # Rutas y pantallas placeholder
core/notifications/  # Canales y notificaciones de recordatorios
core/scheduler/     # AlarmManager, receivers y restauración de alarmas
domain/              # Modelos, contratos de repositorio, casos de uso
data/                # Room, DAOs, mappers, implementaciones + Hilt
feature/home/        # Home del usuario
feature/family/      # Panel familiar
feature/reminders/   # CRUD de recordatorios y recurrencias
feature/activities/ # Medicamentos, agenda e historial
feature/voice/       # Reconocimiento, síntesis e interpretación por voz
core/sync/           # Outbox, WorkManager y preparación de sincronización remota
```

## Navegación

1. Selección de perfil → Persona mayor | Familiar
2. Home elder: saludo, fecha, próximo recordatorio (placeholder), accesos
3. Home family: resumen diario y accesos de administración
4. Recordatorios: CRUD y recurrencias con notificaciones confirmables/posponibles
5. Medicamentos: horarios, días de administración, fechas y confirmación de tomas
6. Agenda: eventos recurrentes y avisos anticipados
7. Historial: acciones de programación, avisos, confirmación y cambios
8. Medicamentos: confirmar cada toma por franja horaria y día
9. Recordatorios: próximos medicamentos/eventos con alarma individual
10. Agenda: semana visible y eventos agrupados por fecha
11. Voz: consultas de hoy/próxima actividad y creación con confirmación
12. Contactos: guardar teléfono, llamar y abrir WhatsApp

## Stack

| Pieza | Versión |
|---|---|
| AGP | 8.13.2 |
| Gradle | 8.13 |
| Kotlin | 2.2.20 |
| Compose BOM | 2025.12.00 |
| Hilt | 2.56.2 |
| minSdk / targetSdk | 26 / 36 |
| applicationId | `es.acompanha.app` |

## Documentación de decisiones

Ver [docs/decisions.md](docs/decisions.md).

## Decisiones de producto

- Roles en UI: **«Soy el usuario»** / **«Soy el familiar»**.
- Eventos y avisos son **propios de Acompaña** (AlarmManager + Room). No se modifica la app Reloj del sistema. La sincronización con calendarios externos queda como mejora futura opcional.

## Alcance actual

El Sprint 3 programa alarmas locales offline mediante AlarmManager, recupera horarios al iniciar, reiniciar o cambiar la hora/zona horaria, y usa notificaciones propias de Acompaña. Android puede retrasar avisos según permisos, ahorro de batería o políticas del fabricante; no se garantiza la ejecución con el dispositivo apagado.

El Sprint 5 permite consultar hoy/próxima actividad, confirmar una única toma pendiente y posponer una actividad mediante voz local. Las órdenes ambiguas no ejecutan cambios. La disponibilidad del reconocimiento depende del proveedor Android y puede requerir conexión.

Pendiente externo: proyecto Firebase, `google-services.json`, reglas Firestore y configuración de autenticación/FCM. Sin estos datos no existe sincronización remota real.

## Comprobación Sprint 7

- Suite de pruebas y build APK ejecutados.
- Android Lint ejecutado sin errores.
- Android Backup desactivado y tráfico claro deshabilitado.
- Permisos de notificación, micrófono y alarmas exactas solicitados en contexto.
- Botones principales con objetivos táctiles de al menos 56 dp y etiquetas semánticas.
- WorkManager usa inicialización Hilt sin proveedor automático duplicado.
