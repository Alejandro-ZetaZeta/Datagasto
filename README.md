# Datagasto

**Tu plan Tigo, bajo control.** App nativa de Android para saber cuántos datos móviles consume cada app, cuánto te queda de tu paquete Tigo y cuánto usan WhatsApp y Spotify.

Hecha con **Kotlin + Jetpack Compose (Material 3)** para Android 16 (Honor 400). Interfaz en español, temas claro y oscuro. Solo usa internet para comprobar e instalar actualizaciones desde GitHub; no tiene cuentas, anuncios ni analítica.

<p align="center">
  <img src="docs/icon-preview.png" width="120" alt="Icono de Datagasto" />
</p>

| Inicio | Con ilimitadas | Consumo por app |
| --- | --- | --- |
| ![Inicio](docs/screenshots/inicio-claro.png) | ![Con ilimitadas](docs/screenshots/inicio-con-ilimitadas.png) | ![Apps](docs/screenshots/apps-claro.png) |

Más capturas: [Ajustes](docs/screenshots/ajustes-claro.png) · [fechas del plan](docs/screenshots/plan-fechas.png) · [calendario](docs/screenshots/calendario-es.png) · [tema oscuro](docs/screenshots/inicio-oscuro.png).

## Descargar e instalar

Descarga siempre la **última versión** desde [GitHub Releases](https://github.com/Alejandro-ZetaZeta/Datagasto/releases/latest):

1. Pasa el APK al teléfono o ábrelo desde el navegador.
2. Si Android lo pide, permite **Instalar apps desconocidas** para esa app e instala.
3. Concede **Acceso de uso** y configura tus GB y fechas en **Ajustes → Datos del plan**.

Todas las versiones comparten la misma clave de firma, así que se instalan encima sin desinstalar ni perder la configuración.

## Actualizaciones desde la app

En **Ajustes → Actualizaciones → Buscar actualización**, Datagasto consulta la última release de GitHub. Si hay una versión nueva, muestra las notas, descarga el APK y abre el instalador de Android. La primera vez Android pedirá permitir instalar apps desconocidas para Datagasto.

## Qué hace

- **Inicio:** GB disponibles, barra de progreso, consumo y ahorro de apps ilimitadas, promedio diario, presupuesto hasta el vencimiento y últimos 7 días. Cambia entre **Sin ilimitadas** (descuenta WhatsApp y Spotify) y **Con ilimitadas** (suma todo) para comparar con Tigo.
- **Consumo por app:** períodos Hoy, 7 días y Plan; resumen al plan/ilimitadas, filtros y lista ordenada con iconos.
- **Ajustes:** GB del plan, fechas de inicio y vencimiento con calendario en español, atajo **Reiniciar** (hoy + 30 días), apps que no descuentan, **modo oscuro** manual, **exportar consumo crudo en CSV** (por UID, plan/hoy/7 días) y actualizaciones desde la app.

## Cálculo

- Lee el tráfico móvil por UID con `NetworkStatsManager.querySummary` y muestra nombre/icono con `PackageManager`.
- El consumo del plan va desde las 00:00 del inicio hasta `min(ahora, 00:00 del día siguiente al vencimiento)`.
- `Disponible = max(GB del plan − consumo, 0)`; si el plan venció, el saldo es 0 GB.
- Datagasto es una estimación local: Tigo puede medir, agrupar o redondear distinto. Contrasta con la app de Tigo usando ambos modos.

## Privacidad

- La configuración queda solo en `SharedPreferences` locales, sin respaldo en la nube ni transferencia entre dispositivos.
- No hay VPN, cuentas, anuncios ni proceso en segundo plano. El permiso de internet se usa únicamente para consultar y descargar releases de GitHub.
- No se puede leer la facturación de Tigo ni modificar el tráfico. El CSV de exportación se comparte mediante el selector de Android y solo contiene las estadísticas locales de tráfico por UID.

## Limitaciones

- La exención de WhatsApp y Spotify es local; si Tigo factura parte de ese consumo, el saldo diferirá.
- WhatsApp Business no está incluida por defecto. Un solo paquete activo y fechas manuales.
- El tráfico se agrupa por UID; el sistema, anclaje/zona Wi-Fi y apps desinstaladas aparecen como filas propias.
- En doble SIM se suma todo el tráfico móvil. Android puede limitar la retención del historial.
- Sin notificaciones automáticas de saldo. No probada en un Honor real (verificada en emulador Pixel 8, Android 15).

## Desarrollo

Requisitos: JDK 21, Android SDK Platform 37 y Build-Tools 36.0.0. La firma local se toma de `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), que no se publica.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleRelease
```

Estructura principal:

```text
app/src/main/java/com/datagasto/app/
├─ MainActivity.kt
├─ data/       Models, SettingsStore, UsageRepository, UpdateRepository
├─ ui/         DatagastoApp, ViewModel, HomeScreen, AppsScreen, SettingsScreen, PlanDialog, Components
└─ util/       UsageUtils, UpdateUtils (comparación de versiones y releases), ConsumptionCsv
.github/workflows/  ci.yml y release.yml
```

### CI y releases automáticas

- **CI** (`ci.yml`): en cada push a `main` y pull request ejecuta pruebas, lint y `assembleDebug` con caché de Gradle.
- **Release** (`release.yml`): en cada push a `main` comprueba la versión; si el tag `vX.Y.Z` no existe, ejecuta las pruebas, compila el APK firmado, crea el tag y publica la release con el APK. También se puede lanzar manualmente desde **Actions → Release**.

Para publicar una versión nueva solo cambia `versionCode` y `versionName` en `app/build.gradle.kts` y haz push a `main`.

Antes del primer release, configura estos secretos en **Settings → Secrets and variables → Actions**:

| Secreto | Contenido |
| --- | --- |
| `KEYSTORE_BASE64` | `keystore/datagasto.jks` en base64 (`[Convert]::ToBase64String([IO.File]::ReadAllBytes("keystore\datagasto.jks"))`) |
| `KEYSTORE_PASSWORD` | Contraseña del keystore |
| `KEY_ALIAS` | Alias de la clave (por defecto `datagasto`) |
| `KEY_PASSWORD` | Contraseña de la clave |

No subas `keystore/` ni `keystore.properties` al repositorio; sin esa clave no se pueden firmar actualizaciones que se instalen encima.
