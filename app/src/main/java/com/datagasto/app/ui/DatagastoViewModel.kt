package com.datagasto.app.ui

import android.app.Application
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.datagasto.app.BuildConfig
import com.datagasto.app.data.DashboardData
import com.datagasto.app.data.PlanConfig
import com.datagasto.app.data.RangeUsage
import com.datagasto.app.data.SettingsStore
import com.datagasto.app.data.UNLIMITED_CANDIDATES
import com.datagasto.app.data.UpdateException
import com.datagasto.app.data.UpdateRepository
import com.datagasto.app.data.UpdateState
import com.datagasto.app.data.UsageMode
import com.datagasto.app.data.UsageRange
import com.datagasto.app.data.UsageRepository
import com.datagasto.app.data.UnlimitedAppInfo
import com.datagasto.app.util.buildRawConsumptionCsv
import com.datagasto.app.util.isNewerVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDate

data class UiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val config: PlanConfig = PlanConfig(),
    val unlimitedApps: List<UnlimitedAppInfo> = emptyList(),
    val dashboard: DashboardData? = null,
    val usageMode: UsageMode = UsageMode.PLAN,
    val appsRange: UsageRange = UsageRange.CYCLE,
    val appsData: RangeUsage? = null,
    val appsLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val updateState: UpdateState = UpdateState.Idle,
    val darkTheme: Boolean = false,
    val exporting: Boolean = false,
)

class DatagastoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = UsageRepository(application)
    private val settingsStore = SettingsStore(application)
    private val updateRepository = UpdateRepository(application)
    private val _state = MutableStateFlow(
        UiState(
            config = settingsStore.load(),
            darkTheme = settingsStore.loadDarkTheme() ?: isSystemDarkTheme(application),
            unlimitedApps = UNLIMITED_CANDIDATES.map { repository.unlimitedAppInfo(it) },
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var refreshJob: Job? = null
    private var appsJob: Job? = null
    private var followUpJob: Job? = null

    /** Se llama al volver la app a primer plano (incluido el regreso desde Ajustes). */
    fun onResume() {
        reloadUnlimitedApps()
        refresh()
        // Android actualiza sus contadores al abrir la consulta; una segunda lectura recoge ese sondeo.
        followUpJob?.cancel()
        followUpJob = viewModelScope.launch {
            delay(1200)
            if (_state.value.hasUsageAccess) refresh(showIndicator = false)
        }
    }

    private fun reloadUnlimitedApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = UNLIMITED_CANDIDATES.map { repository.unlimitedAppInfo(it) }
            _state.update { it.copy(unlimitedApps = apps) }
        }
    }

    fun refresh(showIndicator: Boolean = true) {
        val current = _state.value
        refreshJob?.cancel()
        appsJob?.cancel()
        _state.update {
            it.copy(
                refreshing = showIndicator && current.dashboard != null,
                loading = it.dashboard == null,
                error = null,
            )
        }
        val config = current.config
        val range = current.appsRange

        refreshJob = viewModelScope.launch {
            val hasAccess = withContext(Dispatchers.IO) { repository.hasUsageAccess() }
            if (!hasAccess) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        hasUsageAccess = false,
                        dashboard = null,
                        appsData = null,
                        appsLoading = false,
                        error = null,
                    )
                }
                return@launch
            }
            val dashboardDeferred = async(Dispatchers.IO) {
                runCatching { repository.loadDashboard(config) }
            }
            val appsDeferred = async(Dispatchers.IO) {
                runCatching { repository.loadRange(config, range) }
            }
            val dashboardResult = dashboardDeferred.await()
            val appsResult = appsDeferred.await()
            val dashboard = dashboardResult.getOrNull()
            val appsData = appsResult.getOrNull()
            val failure = dashboardResult.exceptionOrNull() ?: appsResult.exceptionOrNull()
            if (failure != null) Log.w(TAG, "No se pudo leer el consumo", failure)

            _state.update { state ->
                val appsRelevant = state.appsRange == range
                state.copy(
                    loading = false,
                    refreshing = false,
                    hasUsageAccess = true,
                    dashboard = dashboard ?: state.dashboard,
                    appsData = if (appsRelevant) appsData ?: state.appsData else state.appsData,
                    appsLoading = if (appsRelevant) false else state.appsLoading,
                    error = failure?.let { friendlyError(it) },
                )
            }
        }
    }

    fun setRange(range: UsageRange) {
        if (_state.value.appsRange == range) return
        _state.update { it.copy(appsRange = range) }
        if (!_state.value.hasUsageAccess) return
        loadAppsForCurrentRange()
    }

    private fun loadAppsForCurrentRange() {
        appsJob?.cancel()
        val config = _state.value.config
        val range = _state.value.appsRange
        _state.update { it.copy(appsLoading = true) }
        appsJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { repository.loadRange(config, range) } }
            result.onSuccess { data ->
                _state.update { state ->
                    if (state.appsRange == range) state.copy(appsData = data, appsLoading = false, error = null) else state
                }
            }.onFailure { failure ->
                if (failure is CancellationException) throw failure
                Log.w(TAG, "No se pudo leer el consumo por app", failure)
                _state.update { it.copy(appsLoading = false, error = friendlyError(failure)) }
            }
        }
    }

    fun setUsageMode(mode: UsageMode) {
        _state.update { it.copy(usageMode = mode) }
    }

    fun savePlan(allowanceBytes: Long, planStart: LocalDate, planEnd: LocalDate) {
        val updated = _state.value.config.copy(
            allowanceBytes = allowanceBytes.coerceAtLeast(0L),
            planStart = planStart,
            planEnd = if (planEnd.isBefore(planStart)) planStart else planEnd,
        )
        settingsStore.save(updated)
        _state.update { it.copy(config = updated, message = "Plan actualizado") }
        refresh()
    }

    fun setExcluded(packageName: String, excluded: Boolean) {
        val current = _state.value.config
        val updatedPackages = if (excluded) current.excludedPackages + packageName else current.excludedPackages - packageName
        val updated = current.copy(excludedPackages = updatedPackages)
        settingsStore.save(updated)
        _state.update { it.copy(config = updated) }
        refresh()
    }

    /** Atajo para paquetes nuevos: vigencia desde hoy por 31 días (hoy + 30), conserva GB y apps ilimitadas. */
    fun resetPlanToday() {
        val today = LocalDate.now()
        val updated = _state.value.config.copy(planStart = today, planEnd = today.plusDays(30))
        settingsStore.save(updated)
        _state.update { it.copy(config = updated, message = "Vigencia reiniciada desde hoy") }
        refresh()
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    fun setDarkTheme(enabled: Boolean) {
        settingsStore.saveDarkTheme(enabled)
        _state.update { it.copy(darkTheme = enabled) }
    }

    fun exportConsumption() {
        if (_state.value.exporting) return
        _state.update { it.copy(exporting = true) }
        viewModelScope.launch {
            val result = runCatching {
                val file = withContext(Dispatchers.IO) {
                    val config = _state.value.config
                    val export = repository.buildRawExport(config)
                    val csv = buildRawConsumptionCsv(
                        export = export,
                        config = config,
                        appVersion = BuildConfig.VERSION_NAME,
                        device = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} " +
                            "(API ${Build.VERSION.SDK_INT})",
                    )
                    repository.writeExportCsv(csv)
                }
                repository.shareExportCsv(file)
            }
            val failure = result.exceptionOrNull()
            if (failure is CancellationException) throw failure
            _state.update { state ->
                state.copy(
                    exporting = false,
                    message = when {
                        failure != null -> "No se pudo exportar el consumo."
                        result.getOrNull() == false -> "No se pudo abrir el menú para compartir."
                        else -> state.message
                    },
                )
            }
        }
    }

    private fun isSystemDarkTheme(application: Application): Boolean =
        (application.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun checkForUpdates() {
        val current = _state.value.updateState
        if (current is UpdateState.Checking || current is UpdateState.Downloading) return
        _state.update { it.copy(updateState = UpdateState.Checking) }
        viewModelScope.launch {
            val result = runCatching { updateRepository.fetchLatestRelease() }
            val failure = result.exceptionOrNull()
            if (failure is CancellationException) throw failure
            _state.update { state ->
                if (failure != null) {
                    return@update state.copy(updateState = UpdateState.Failed(friendlyUpdateError(failure)))
                }
                val release = result.getOrNull()
                when {
                    release == null -> state.copy(updateState = UpdateState.UpToDate)
                    !isNewerVersion(release.version, BuildConfig.VERSION_NAME) -> state.copy(updateState = UpdateState.UpToDate)
                    release.apk == null -> state.copy(
                        updateState = UpdateState.Failed("La última versión no tiene un APK publicado."),
                    )
                    else -> state.copy(
                        updateState = UpdateState.Available(release.version, release.notes, release.apk),
                    )
                }
            }
        }
    }

    fun downloadUpdate() {
        val available = _state.value.updateState as? UpdateState.Available ?: return
        _state.update { it.copy(updateState = UpdateState.Downloading(available.version, 0f)) }
        viewModelScope.launch {
            val result = runCatching {
                updateRepository.downloadApk(available.asset, available.version) { progress ->
                    _state.update { state ->
                        if (state.updateState is UpdateState.Downloading) {
                            state.copy(updateState = UpdateState.Downloading(available.version, progress))
                        } else {
                            state
                        }
                    }
                }
            }
            val failure = result.exceptionOrNull()
            if (failure is CancellationException) throw failure
            if (failure != null) {
                _state.update { it.copy(updateState = UpdateState.Failed(friendlyUpdateError(failure))) }
                return@launch
            }
            val file = result.getOrThrow()
            _state.update {
                it.copy(updateState = UpdateState.ReadyToInstall(available.version, file.absolutePath))
            }
            installUpdate()
        }
    }

    fun installUpdate() {
        val ready = _state.value.updateState as? UpdateState.ReadyToInstall ?: return
        if (!updateRepository.canInstallPackages()) {
            updateRepository.openInstallPermissionSettings()
            _state.update {
                it.copy(message = "Activa «Instalar apps desconocidas» para Datagasto y pulsa Instalar de nuevo.")
            }
            return
        }
        val file = File(ready.apkPath)
        if (!file.exists()) {
            _state.update {
                it.copy(updateState = UpdateState.Failed("El APK descargado ya no está disponible. Vuelve a intentarlo."))
            }
            return
        }
        if (!updateRepository.installApk(file)) {
            _state.update {
                it.copy(updateState = UpdateState.Failed("No se pudo abrir el instalador de Android."))
            }
        }
    }

    private fun friendlyUpdateError(failure: Throwable): String = when (failure) {
        is UpdateException -> failure.message ?: "No se pudo completar la actualización."
        is UnknownHostException, is SocketTimeoutException -> "No se pudo conectar con GitHub. Revisa tu conexión."
        is IOException -> "Se interrumpió la conexión con GitHub. Inténtalo de nuevo."
        else -> "No se pudo completar la actualización."
    }

    private fun friendlyError(failure: Throwable?): String = when (failure) {
        is SecurityException -> "Android bloqueó la lectura del consumo. Revisa el acceso de uso."
        else -> "No se pudo leer el consumo móvil. Inténtalo de nuevo."
    }

    private companion object {
        const val TAG = "Datagasto"
    }
}
