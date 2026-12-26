# Datagasto

**Tu plan Tigo, bajo control.** App nativa de Android para saber cuántos datos móviles consume cada app, cuánto te queda de tu paquete Tigo y cuánto usan WhatsApp y Spotify.

Hecha con **Kotlin + Jetpack Compose (Material 3)** —sin React Native, sin WebView y sin servicios en la nube— para Android 16 (Honor 400). Interfaz completamente en español, temas claro y oscuro, y sin permiso de internet.

<p align="center">
  <img src="docs/icon-preview.png" width="140" alt="Icono de Datagasto" />
</p>

| Inicio — Sin ilimitadas | Inicio — Con ilimitadas | Consumo por app |
| --- | --- | --- |
| ![Inicio sin ilimitadas](docs/screenshots/inicio-claro.png) | ![Inicio con ilimitadas](docs/screenshots/inicio-con-ilimitadas.png) | ![Apps](docs/screenshots/apps-claro.png) |

Más capturas: [Ajustes](docs/screenshots/ajustes-claro.png) · [fechas del plan](docs/screenshots/plan-fechas.png) · [calendario en español](docs/screenshots/calendario-es.png) · [botón Volver arriba](docs/screenshots/apps-volver-arriba.png) · [tema oscuro](docs/screenshots/inicio-oscuro.png).

---

## 1. APKs listos para instalar (sin cable ni ADB)

Los APK están firmados y listos para sideload. Todos usan la misma clave de firma, así que **v1.1.0 se instala encima de v1.0.0 o v0.1.0** sin desinstalar ni perder tu configuración.

| Entrega | Archivo | Tamaño | SHA-256 | Qué incluye |
| --- | --- | --- | --- | --- |
| v0.1.0 — primera entrega | `dist/Datagasto-v0.1.0.apk` | 24,5 MB | `793530A957B0F4DEB552ABF009E49AAE3E413310CEBE2B644AA39701EC8009E4` | Primera versión funcional con ciclo mensual por día. |
| v1.0.0 — entrega anterior | `dist/Datagasto-v1.0.0.apk` | 24,5 MB | `C32342F5733245295BB6725183DFF4DDDEA416D5800E22D900D09EB89A7B9A13` | Lectura fresca al abrir, excesos pequeños correctos, `%` real de exceso, iconos de sistema, `<1 %`, estado del diálogo al rotar, respaldo desactivado. |
| **v1.1.0 — recomendada** | `dist/Datagasto-v1.1.0.apk` | 24,5 MB | `EBEB91C7D576FF087F883C92273902167BE58993D852957A278F7E7A7005C11C` | Fechas explícitas de **inicio y vencimiento** del paquete (con migración automática desde v1.0.0), selector de fechas con calendario siempre en español, estados *Vigente / Vencido / Aún no inicia*, interruptor **Sin ilimitadas / Con ilimitadas**, botón **Volver arriba** en Apps y textos de comparación con Tigo. |

> **Firma:** paquete `com.datagasto.app`, `versionCode` 3 en v1.1.0. Los tres APK comparten el certificado (`SHA-256: ae9a4d541dabc44b82f13c5e8126f07cd727f4e3e54d4e3be0ba18ec50312097`); se comprobó que v1.1.0 se instala como actualización sobre v1.0.0. Guarda `keystore/datagasto.jks` y `keystore.properties` en un lugar seguro: son necesarios para firmar futuras actualizaciones que se instalen encima. No los publiques.

### Instalar en el Honor 400

1. Pasa `Datagasto-v1.1.0.apk` al teléfono (LocalSend, Google Drive, etc.). No hace falta ADB ni cable.
2. Ábrelo desde **Archivos** o **Chrome**. Si el sistema lo pide, permite **Instalar apps desconocidas** para esa aplicación.
3. Si Play Protect advierte que es una app fuera de Play Store, elige **Instalar de todos modos**.
4. Se instala como actualización si ya tenías v1.0.0. Abre **Datagasto**.
5. Si aún no habías activado el permiso: pulsa **Conceder acceso**, activa **Permiso de acceso de uso** para Datagasto y vuelve atrás.
6. En **Ajustes → Datos del plan** escribe los GB y elige las fechas de **Inicio** y **Vencimiento** de tu paquete (por ejemplo, `12 GB`, inicio `14 dic 2026`, vencimiento `13 ene 2027`). También puedes usar el atajo **¿Compraste un paquete hoy? → Reiniciar**, que inicia hoy y vence en 30 días.

### Qué pasa al actualizar desde v1.0.0

- La app antigua solo guardaba el **día de inicio mensual**. Al abrir v1.1.0 se convierte automáticamente en un período con fechas reales que cubre el ciclo que estabas viendo; tus GB y las apps ilimitadas se conservan.
- Esa conversión es una aproximación mensual. Para un paquete comprado con vencimiento propio (como `14/12/2026 – 13/01/2027`), abre **Ajustes → Vigencia del plan** y fija las fechas exactas una sola vez. Desde ese momento la app usa solo esas fechas.
- Al llegar la fecha de vencimiento, el plan se muestra como **VENCIDO**: el saldo disponible pasa a 0 GB y la app deja de sumar consumo nuevo hasta que actualices las fechas o uses **Reiniciar**.

---

## 2. Qué hace

### Inicio

- **Interruptor de modo de consumo:**
  - **Sin ilimitadas:** descuenta WhatsApp y Spotify del plan. Es el modo por defecto y responde a *“¿cuánto me queda de verdad según mi plan?”*.
  - **Con ilimitadas:** suma WhatsApp y Spotify al consumo total. Sirve para comparar contra la app de Tigo y comprobar si Tigo realmente los está descontando.
- **Disponible:** GB restantes = total del paquete − consumo del modo elegido. Si el plan venció, muestra **PLAN VENCIDO** y `0 GB`.
- **Barra de progreso** con porcentaje real usado; cambia a color de alerta si te excedes o si el plan venció, y muestra **Excedido por X MB/GB** cuando corresponde.
- **Consumido** y **Ahorro ilimitado** (o **Incluye ilimitadas** en modo Con ilimitadas).
- **Promedio diario** y **Puedes usar** (presupuesto diario hasta el vencimiento). En planes vencidos indican *Plan vencido*; en planes futuros indican *Aún no inicia*.
- **Últimos 7 días:** barras apiladas con consumo que descuenta (degradado) y consumo ilimitado (azul translúcido), limitadas al período del plan. Si el plan venció, muestra sus últimos 7 días.
- **Apps que más consumen:** top 4 según el modo activo; en *Con ilimitadas* pueden aparecer WhatsApp o Spotify con la etiqueta **Ilimitada · incluida en el total**.

### Consumo por app

- Períodos **Hoy**, **7 días** y **Plan** (desde el inicio hasta el vencimiento del paquete).
- Resumen del período: **Total móvil**, **Al plan** e **Ilimitadas**. El total móvil es la suma de las dos categorías.
- Filtros **Todos**, **Al plan** e **Ilimitadas**.
- Lista ordenada de mayor a menor consumo con icono, nombre, barra relativa, MB/GB y porcentaje.
- **Botón flotante “Volver arriba”** que aparece al bajar en la lista y anima el regreso al inicio de la pestaña.

### Ajustes

- **Datos del plan:** GB comprados (con coma o punto decimal).
- **Vigencia del plan:** fechas de inicio y vencimiento con selector de calendario siempre en español (aunque el sistema esté en otro idioma), vista previa de duración en días, validación de fechas y estado (*Vigente · quedan N días*, *Vencido el…*, *Inicia el…*).
- **¿Compraste un paquete hoy? → Reiniciar:** inicia hoy y vence en 30 días (31 días contando ambos extremos), conservando GB y apps ilimitadas.
- **Apps que no descuentan:** WhatsApp y Spotify activadas por defecto; se pueden desactivar o reactivar.
- **Acceso y privacidad**, estado del permiso y versión.

### Extras

- **Tema claro y oscuro** según el sistema (Material 3).
- **Icono adaptativo** generado desde `DGSTicon.jpeg`: se recortó la marca, se limpió el fondo para obtener las variantes clara y oscura y se dejó dentro de la zona segura del icono adaptativo (fondo azul marino de marca + capa monocromática para iconos temáticos de Android 13+).
- **Sin VPN, sin anuncios, sin cuentas y sin permiso de INTERNET.** No hay proceso en segundo plano ni consumo de batería asociado.

---

## 3. Cómo se calcula

1. **Lectura de tráfico:** `NetworkStatsManager.querySummary(TYPE_MOBILE, null, inicio, fin)` devuelve el tráfico móvil (RX + TX) por UID entre dos instantes. Se pasa `subscriberId = null` para incluir todas las redes móviles (SIM física y eSIM) sin necesitar `READ_PHONE_STATE`. La consulta se ejecuta fuera del hilo principal.
2. **Permiso:** se declara `PACKAGE_USAGE_STATS` y se comprueba el app-op `GET_USAGE_STATS`; el usuario lo concede en Ajustes. También se declara `QUERY_ALL_PACKAGES` para mostrar nombre e icono de cada app.
3. **Agrupación:** cada UID se convierte en una app con `PackageManager.getPackagesForUid`. Los UIDs sin paquete se agrupan como **Servicios del sistema**; también hay filas para **Anclaje y zona Wi-Fi** y **Apps desinstaladas**.
4. **Apps ilimitadas:** por defecto `com.whatsapp` y `com.spotify.music`. Su tráfico se separa del resto según los UID de esos paquetes.
5. **Período del plan:** desde las 00:00 de la fecha de inicio hasta las 00:00 del día siguiente al vencimiento (hora local). El consumo del paquete es el tráfico móvil entre el inicio y `min(ahora, fin del vencimiento)`. Si el plan aún no inicia, el consumo es 0; si venció, queda fijo en lo consumido durante sus fechas.
6. **Vista Sin ilimitadas:** `Al plan = Total móvil − tráfico de apps ilimitadas`.
   **Vista Con ilimitadas:** `Consumido = Total móvil` (incluye WhatsApp y Spotify).
   En ambos casos `Disponible = max(GB del plan − Consumido, 0)` y `Excedido = max(Consumido − GB del plan, 0)`; si el plan venció, `Disponible = 0`.
7. **Promedio diario** = Consumido / días transcurridos del plan (día de inicio = día 1).
   **Puedes usar** = Disponible / días restantes (incluyendo hoy).
8. **Actualización:** al volver a la app se hace una lectura inmediata y una segunda lectura silenciosa 1,2 s después. Android actualiza sus contadores al abrir la consulta; la segunda lectura recoge ese sondeo.

### ¿Por qué la app de Tigo y Datagasto pueden mostrar cifras distintas?

Ejemplo con tus datos: Tigo mostraba **11,17 GB** y Datagasto **10,58 GB**. La diferencia de **0,59 GB** tiene explicación probable:

- v1.0.0 solo mostraba el modo **Sin ilimitadas** y usaba un ciclo mensual por día. v1.1.0 permite fijar `14/12/2026 – 13/01/2027` y cambiar a **Con ilimitadas**.
- Si **Sin ilimitadas** marca `10,58 GB` y **Con ilimitadas** marca alrededor de `11,17 GB`, entonces Tigo está contando ≈ `0,59 GB` de WhatsApp/Spotify (o parte de su tráfico) dentro del plan: su “ilimitado” no cubriría todo ese consumo.
- Si **Con ilimitadas** sigue por debajo de `11,17 GB`, la diferencia viene de cómo mide, agrupa o redondea Tigo (por ejemplo, consumo previo al inicio del paquete, tráfico del sistema que el operador atribuye distinto, o unidades de 1000 vs 1024). Datagasto usa bytes de Android y `1 GB = 1024³ bytes`.
- Revisa también **Ajustes → Apps que no descuentan**: si Tigo solo exime chats o audio y tú tienes activas ambas apps como ilimitadas, el modo **Con ilimitadas** te lo hará evidente al comparar.

Datagasto no puede leer la facturación de Tigo; es una estimación local y transparente de las dos formas de contar.

---

## 4. Privacidad

- **No hay permiso de INTERNET** en el manifiesto: la app no puede enviar ni recibir datos por sí misma.
- Todo el cálculo ocurre en el teléfono. La configuración (GB, fechas, apps ilimitadas) se guarda en `SharedPreferences` locales.
- `android:allowBackup="false"` y reglas `data_extraction_rules.xml` que excluyen todo: la configuración no se respalda en la nube ni se transfiere a otro dispositivo.
- No se usa VPN ni un servicio en primer plano. La app solo lee las estadísticas que Android ya guarda.

---

## 5. Limitaciones importantes

- **Datagasto no se conecta con Tigo ni lee tu facturación.** Es una estimación con los contadores de tráfico de Android; el operador puede medir, agrupar o redondear distinto.
- **La exención de WhatsApp y Spotify es una configuración local.** La app no puede verificar qué considera Tigo “ilimitado”. Si Tigo factura alguna parte (llamadas, estados, videollamadas, Spotify conectado, roaming, zona Wi-Fi) o si tu plan no incluye esos beneficios, el saldo real diferirá. Contrasta con la app de Tigo usando los modos **Sin/Con ilimitadas**.
- **WhatsApp Business (`com.whatsapp.w4b`) no está incluida** por defecto; solo `com.whatsapp`.
- **El tráfico se mide por UID.** Apps que comparten UID se muestran bajo un solo nombre; el tráfico del sistema, del anclaje/zona Wi-Fi y de apps desinstaladas aparece como filas propias y sí cuenta para el plan.
- **Un solo paquete activo.** Si compras varias bolsas o bonos, usa el total combinado y la vigencia del paquete principal; no se administran paquetes separados con vencimientos distintos. La vigencia no se renueva automáticamente: al vencer, actualiza las fechas o pulsa **Reiniciar**.
- **Fechas manuales.** La app no conoce la fecha de compra ni de vencimiento que muestra Tigo; debes ingresarlas al configurar el plan. El atajo **Reiniciar** asume 31 días (hoy + 30).
- **Retención de estadísticas:** Android conserva el historial de tráfico con una ventana limitada (normalmente suficiente para un ciclo mensual). Si el teléfono se reinicia o el sistema borra estadísticas, el consumo puede aparecer incompleto.
- **Teléfonos con doble SIM:** se suma el tráfico móvil de todas las redes móviles; no se separa por SIM.
- **Sin notificaciones ni alertas automáticas** cuando el saldo baja; esta versión es de consulta manual.
- **No probada físicamente en un Honor 400 / MagicOS / red Tigo.** Se verificó en un emulador Pixel 8 con Android 15 (API 35), que usa las mismas APIs públicas (`NetworkStatsManager` y acceso de uso). MagicOS podría cambiar la ruta de la pantalla de permisos, pero el botón abre el intent estándar y la app incluye una pantalla de ayuda.

---

## 6. Stack y estructura

- **Lenguaje:** Kotlin 2.2.10 (soporte Kotlin integrado de AGP).
- **UI:** Jetpack Compose 1.12.1 + Material 3 1.5.0-beta01, `material-icons-core`, temas claro/oscuro, `DatePicker` de Material 3.
- **Android Gradle Plugin:** 9.4.1 · Gradle 9.6.0 · JDK 17 como target (compilado con el JBR de Android Studio).
- **SDK:** `compileSdk 37` (requisito de las versiones actuales de AndroidX), `targetSdk 36` (Android 16), `minSdk 29`.
- **Dependencias:** solo AndroidX/Compose/JUnit. Sin librerías de red, analítica ni imágenes.
- **Arquitectura:** una sola Activity, `DatagastoViewModel` + `StateFlow`, repositorio de datos Android (`UsageRepository`), preferencias locales (`SettingsStore`), utilidades puras testeables (`UsageUtils`).

```text
Datagasto/
├─ app/src/main/java/com/datagasto/app/
│  ├─ MainActivity.kt
│  ├─ data/
│  │  ├─ Models.kt              # PlanConfig, PlanPeriod, UsageMode, AppUsage…
│  │  ├─ SettingsStore.kt       # SharedPreferences + migración desde v1.0
│  │  └─ UsageRepository.kt     # NetworkStatsManager por UID y período
│  ├─ ui/
│  │  ├─ DatagastoApp.kt        # navegación inferior, snackbar, diálogo
│  │  ├─ DatagastoViewModel.kt
│  │  ├─ HomeScreen.kt          # modos Sin/Con ilimitadas, hero, gráfico, top apps
│  │  ├─ AppsScreen.kt          # períodos, filtros, Volver arriba
│  │  ├─ SettingsScreen.kt
│  │  ├─ PlanDialog.kt          # GB + fechas con DatePicker
│  │  ├─ Components.kt
│  │  └─ theme/Theme.kt
│  └─ util/UsageUtils.kt        # PlanPeriod, formatos, matemática de consumo
├─ app/src/test/java/com/datagasto/app/util/UsageUtilsTest.kt
├─ app/src/main/res/…           # iconos adaptativos, marcas clara/oscura, temas
├─ tools/make_assets.ps1        # recorte de DGSTicon.jpeg y generación de recursos
├─ keystore/ + keystore.properties  # firma local (no publicar)
├─ dist/                        # APKs entregados
└─ docs/                        # capturas y vista previa del icono
```

---

## 7. Compilar y probar

Requisitos: Android Studio (o JDK 21+), Android SDK Platform 37 y Build-Tools 36.0.0. En esta máquina se usó el JBR de Android Studio:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleRelease
# APK firmado: app\build\outputs\apk\release\app-release.apk
```

- `local.properties` apunta al SDK local (`sdk.dir`).
- La firma release se toma de `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`).
- Para regenerar los iconos desde `DGSTicon.jpeg`:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools\make_assets.ps1
```

### Pruebas realizadas

- **8 pruebas unitarias** (`UsageUtilsTest`): formato de bytes/GB con coma decimal española, parseo y validación de entradas, `PlanPeriod` con las fechas `14/12/2026 – 13/01/2027` (31 días, día 7 de 31, quedan 25; estados futuro/vigente/vencido), rango inválido, migración del ciclo mensual de v1.0 (meses de 28/29/30/31 días y cambio de año), porcentajes, promedios y presupuesto diario.
- **Emulador Pixel 8 (Android 15, API 35, Google APIs):**
  - **Actualización v1.0.0 → v1.1.0** con `adb install -r`: la configuración existente (15 GB, día 1) se migró a `1 dic 2026 – 31 dic 2026`; luego se editó a `12 GB`, `14 dic 2026 – 13 ene 2027` usando los selectores de calendario; la vista previa mostró `31 días` y en Inicio quedó `Día 7 de 31`, `Quedan 25 días`.
  - **Modos Sin/Con ilimitadas** con tráfico móvil real sintético (apps de prueba firmadas como `com.whatsapp`, `com.spotify.music` y `com.example.consumo`, no incluidas en el repo):
    - Sin ilimitadas: Consumido `57,7 MB`, Ahorro ilimitado `5,0 MB`.
    - Con ilimitadas: Consumido `62,7 MB` (y luego `74,6 MB` con más tráfico de WhatsApp), Incluye ilimitadas `5,0 MB` / `16,9 MB`; WhatsApp apareció en el top con *Ilimitada · incluida en el total* y las demás filas con `% del total consumido`.
  - **Pestaña Apps:** período **Plan** con `Plan · 14 dic 2026 – 13 ene 2027`, resumen `Total móvil 62,7 MB / Al plan 57,7 MB / Ilimitadas 5,0 MB`, filtros, y **Volver arriba** visible al final de la lista y funcional (vuelve al encabezado).
  - **Plan vencido y reinicio:** con `14 dic – 19 dic 2026` se mostró `Vencido el 19 dic 2026 · 6 días` en Ajustes y `PLAN VENCIDO / 0 GB` en Inicio; **Reiniciar** fijó `20 dic 2026 – 19 ene 2027` (31 días) y mostró el aviso correspondiente.
  - **Calendario en español** con el emulador configurado en inglés: títulos, mes, días y botones aparecen en español (*Elige la fecha*, *Diciembre de 2026*, *Aceptar/Cancelar*).
  - **Instalación limpia de v1.1.0** verificada (pantalla inicial de permiso y arranque sin errores); tema oscuro/claro y flujo de permiso ya comprobados en v1.0.0.
- **Lint:** `lintDebug` sin errores; solo advertencias informativas de versiones más recientes de dependencias, `targetSdk 36` y `mipmap-anydpi-v26`.
- **Revisión independiente (`cavecrew-reviewer`):** segunda pasada sobre los cambios de v1.1.0 sin hallazgos (`No issues`); las observaciones menores de la v1.0.0 ya se habían corregido.

## 8. Próximos pasos posibles

- Notificación local al llegar a un umbral (por ejemplo 80 % y 100 % del plan).
- Registrar compras/bolsas con fechas de vencimiento propias.
- Selector de apps ilimitadas distinto de WhatsApp/Spotify.
- Exportar el desglose a CSV.
- Calibración manual con el saldo que muestra Tigo.
- Prueba en dispositivo Honor real y ajuste de textos/rutas de MagicOS.
