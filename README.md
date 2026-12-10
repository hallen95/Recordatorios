# Recordatorios — Actividad 3 (Programación Mobile)

Aplicación Android de recordatorios **local-first**: Room como fuente de verdad, preferencias con
DataStore, sincronización controlada con un servicio remoto (Retrofit + OkHttp) y funcionamiento offline.

Autor: Brian Ogas · Versión 3.0 (versionCode 3)

## Requisitos

- Android Studio (versión reciente, con soporte para AGP 9.x)
- JDK 17 o superior (el que incluye Android Studio)
- Android SDK 37 (compileSdk/targetSdk 37, minSdk 24)
- Emulador o dispositivo con Android 7.0 (API 24) o superior. Probado en **Pixel 10 Pro – API 37.2**.

## Configuración

1. Abrí la carpeta del proyecto con **File → Open** en Android Studio.
2. Android Studio crea `local.properties` con la ruta del SDK (`sdk.dir=...`).
3. Copiá en `local.properties` las líneas de **`local.properties.example`**:

   ```properties
   api.baseUrl=https://recordatorios.simulado/api/
   api.usarServidorSimulado=true
   ```

   - `api.usarServidorSimulado=true` (valor por defecto): la app usa un **servidor simulado** incluido
     en el código (`ServidorSimuladoInterceptor`), que responde como una API REST y guarda sus datos en
     un archivo propio. No hace falta ningún backend.
   - `api.usarServidorSimulado=false`: las solicitudes van a `api.baseUrl`. Por ejemplo, con un
     json-server local: `api.baseUrl=http://10.0.2.2:3000/` (10.0.2.2 es la computadora vista desde el emulador).

   Si no se agregan estas líneas, se usan los mismos valores por defecto. **No se incluyen credenciales,
   tokens ni secretos**: el servicio no requiere autenticación.

4. Hacé **Sync Now** (sincronización de Gradle).

## Compilar y ejecutar

- Desde Android Studio: elegí el emulador y presioná **Run ▶**.
- Desde la terminal:

  ```bash
  ./gradlew assembleDebug          # genera app/build/outputs/apk/debug/app-debug.apk
  ./gradlew installDebug           # instala en el emulador/dispositivo conectado
  ```

## Cómo probar

| Prueba | Pasos |
|---|---|
| Preferencias (DataStore) | ⚙ Ajustes → cambiar tema, “mostrar completados” y orden → cerrar la app por completo → volver a abrirla. |
| Valor inválido | ⚙ Ajustes → **Guardar valor inválido** → la app detecta el valor y aplica el predeterminado. |
| Persistencia (Room) | Crear, editar (✏) y eliminar (🗑) recordatorios → cerrar y reabrir la app. |
| Offline | Activar **modo avión** → crear/editar → la tarjeta queda “⏳ Pendiente” → desactivar modo avión → pasa a “✓ Sincronizado”. |
| Errores HTTP / timeout | ⚙ Ajustes → “Respuesta del servidor”: Error 500, Error 400 o Timeout → editar algo → “⚠ Error” + **Reintentar** → volver a Normal. |
| Sin duplicados | El contador “registros en el servidor” (Ajustes) coincide con la cantidad de recordatorios. |

## Estructura

```
app/src/main/java/com/example/recordatorios/
├── RecordatoriosApp.kt          Application: crea el AppContainer
├── MainActivity.kt              Aplica el tema guardado y monta la navegación
├── model/                       Modelos de dominio (Recordatorio, Preferencias, ...)
├── data/
│   ├── AppContainer.kt          Instancias únicas: Room, DataStore, OkHttp, Retrofit, repositorio
│   ├── RecordatorioRepository.kt  Interfaz usada por los ViewModels
│   ├── RepositorioLocalFirst.kt   Coordina Room + DataStore + servicio remoto y la sincronización
│   ├── Mapeos.kt                DTO ↔ Entity → dominio
│   ├── local/                   Room: RecordatorioEntity, RecordatorioDao, AppDatabase
│   ├── preferencias/            DataStore: PreferenciasRepository
│   └── remoto/                  Retrofit: RecordatoriosApi, RecordatorioDto, ResultadoRemoto,
│                                interceptores de conectividad y servidor simulado
├── navegacion/                  Rutas y NavHost
└── ui/                          Pantallas (lista, crear/editar, detalle, ajustes) y componentes
```
