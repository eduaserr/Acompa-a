# Acompaña

Aplicación Android para ayudar a personas mayores a gestionar recordatorios, medicamentos, agenda e interacción por voz, con un perfil de familiar/cuidador sincronizado.

**Estado actual:** Sprint 2 — persistencia local (Room) + infraestructura navegable.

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
domain/              # Modelos, contratos de repositorio, casos de uso
data/                # Room, DAOs, mappers, implementaciones + Hilt
feature/home/        # Home del usuario
feature/family/      # Panel familiar
```

## Navegación

1. Selección de perfil → Persona mayor | Familiar
2. Home elder: saludo, fecha, próximo recordatorio (placeholder), accesos
3. Home family: resumen diario (placeholder), accesos de administración
4. Botones de features futuras abren pantallas “Próximamente” (navegación real)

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

## Fuera de alcance (siguientes sprints)

AlarmManager/CRUD UI de recordatorios (Sprint 3), medicamentos/agenda (Sprint 4), voz, Firebase.
