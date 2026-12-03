package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ControllerSettings
import com.example.data.local.EmulatorSettingsStore
import com.example.data.local.GameEntity
import com.example.data.local.GpuDriverEntity
import com.example.data.local.KitsuneDatabase
import com.example.data.local.KitsuneRepository
import com.example.data.local.TouchLayoutEntity
import com.example.data.model.AntiAliasingMode
import com.example.data.model.AspectRatioMode
import com.example.data.model.ControlButtonId
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.ResolutionScaleOption
import com.example.data.model.ScalingFilter
import com.example.data.model.TouchControlSpec
import com.example.hardware.BluetoothGamepadDevice
import com.example.hardware.ConnectedGamepadInfo
import com.example.hardware.ControllerLiveState
import com.example.hardware.ControllerManager
import com.example.hardware.DeviceGpuInfo
import com.example.hardware.GpuHardwareInspector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KitsuneViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KitsuneRepository(
        context = application,
        db = KitsuneDatabase.getInstance(application),
        settingsStore = EmulatorSettingsStore(application)
    )

    val controllerManager = ControllerManager(application)

    private val _gpuHardwareInfo = MutableStateFlow<DeviceGpuInfo?>(null)
    val gpuHardwareInfo: StateFlow<DeviceGpuInfo?> = _gpuHardwareInfo.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _activeSessionGame = MutableStateFlow<GameEntity?>(null)
    val activeSessionGame: StateFlow<GameEntity?> = _activeSessionGame.asStateFlow()

    private val _editingTouchLayout = MutableStateFlow<TouchLayoutEntity?>(null)
    val editingTouchLayout: StateFlow<TouchLayoutEntity?> = _editingTouchLayout.asStateFlow()

    private val _capturingButton = MutableStateFlow<ControlButtonId?>(null)
    val capturingButton: StateFlow<ControlButtonId?> = _capturingButton.asStateFlow()

    val games: StateFlow<List<GameEntity>> = repository.gamesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val drivers: StateFlow<List<GpuDriverEntity>> = repository.driversFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDriver: StateFlow<GpuDriverEntity?> = repository.activeDriverFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val touchLayouts: StateFlow<List<TouchLayoutEntity>> = repository.touchLayoutsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTouchLayout: StateFlow<TouchLayoutEntity?> = repository.activeTouchLayoutFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val videoConfig: StateFlow<EmulatorVideoConfig> = repository.videoConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EmulatorVideoConfig())

    val controllerSettings: StateFlow<ControllerSettings> = repository.controllerSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ControllerSettings())

    val connectedGamepads: StateFlow<List<ConnectedGamepadInfo>> = controllerManager.connectedGamepads
    val pairedBluetoothDevices: StateFlow<List<BluetoothGamepadDevice>> = controllerManager.pairedBluetoothDevices
    val discoveredBluetoothDevices: StateFlow<List<BluetoothGamepadDevice>> = controllerManager.discoveredBluetoothDevices
    val isScanningBluetooth: StateFlow<Boolean> = controllerManager.isScanningBluetooth
    val bluetoothEnabled: StateFlow<Boolean> = controllerManager.bluetoothEnabled
    val hasBluetoothPermissions: StateFlow<Boolean> = controllerManager.hasBluetoothPermissions
    val liveInputState: StateFlow<ControllerLiveState> = controllerManager.liveState

    val sessionEffectiveConfig: StateFlow<EmulatorVideoConfig> = combine(
        videoConfig,
        activeSessionGame
    ) { global, game ->
        if (game == null) {
            global
        } else {
            global.copy(
                resolutionScale = game.customResolutionMultiplier?.let { ResolutionScaleOption.fromMultiplier(it) }
                    ?: global.resolutionScale,
                dockedMode = game.customDockedMode ?: global.dockedMode
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EmulatorVideoConfig())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch(Dispatchers.Default) {
            _gpuHardwareInfo.value = GpuHardwareInspector.inspect(application)
        }
        controllerManager.start()
        viewModelScope.launch {
            controllerSettings.collect { settings ->
                controllerManager.updateSettings(settings.buttonMappings, settings.deadzone)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        controllerManager.stop()
    }

    fun launchGame(game: GameEntity) {
        _activeSessionGame.value = game
        viewModelScope.launch {
            repository.markGamePlayed(game.id)
        }
    }

    fun closeGameSession() {
        _activeSessionGame.value = null
    }

    fun openTouchEditor(layout: TouchLayoutEntity) {
        _editingTouchLayout.value = layout
    }

    fun closeTouchEditor() {
        _editingTouchLayout.value = null
    }

    fun toggleFavorite(game: GameEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(game)
        }
    }

    fun deleteGame(game: GameEntity) {
        viewModelScope.launch {
            repository.deleteGame(game.id)
            _events.tryEmit("${game.title} dihapus dari pustaka")
        }
    }

    fun importGameUri(uri: Uri) {
        viewModelScope.launch {
            repository.importGameFromUri(uri)
                .onSuccess { imported ->
                    _events.tryEmit("Berhasil menambahkan ${imported.title} (${imported.format})")
                }
                .onFailure {
                    _events.tryEmit("Gagal membaca berkas ROM dari penyimpanan")
                }
        }
    }

    fun updateGameOverrides(
        gameId: Long,
        driverId: Long?,
        resolutionMultiplier: Float?,
        dockedMode: Boolean?,
        layoutId: Long?
    ) {
        viewModelScope.launch {
            repository.updateGameOverrides(gameId, driverId, resolutionMultiplier, dockedMode, layoutId)
            _events.tryEmit("Pengaturan khusus game disimpan")
        }
    }

    fun setActiveDriver(driver: GpuDriverEntity) {
        viewModelScope.launch {
            repository.setActiveDriver(driver.id)
            _events.tryEmit("Driver GPU aktif: ${driver.name}")
        }
    }

    fun importGpuDriverZip(uri: Uri) {
        viewModelScope.launch {
            repository.importGpuDriverZip(uri)
                .onSuccess { driver ->
                    _events.tryEmit("Driver ${driver.name} (${driver.version}) terpasang & diaktifkan")
                }
                .onFailure {
                    _events.tryEmit("Gagal mengimpor paket driver .zip")
                }
        }
    }

    fun deleteCustomDriver(driver: GpuDriverEntity) {
        viewModelScope.launch {
            repository.deleteCustomDriver(driver.id)
            _events.tryEmit("Driver ${driver.name} dihapus")
        }
    }

    fun setActiveTouchLayout(layout: TouchLayoutEntity) {
        viewModelScope.launch {
            repository.setActiveTouchLayout(layout.id)
            _events.tryEmit("Tata letak sentuh aktif: ${layout.name}")
        }
    }

    fun saveTouchLayout(
        layout: TouchLayoutEntity,
        controls: List<TouchControlSpec>,
        globalOpacity: Float,
        globalScale: Float,
        hapticEnabled: Boolean,
        stickDeadzone: Float
    ) {
        viewModelScope.launch {
            repository.saveTouchLayout(
                layout.copy(
                    globalOpacity = globalOpacity,
                    globalScale = globalScale,
                    hapticEnabled = hapticEnabled,
                    stickDeadzone = stickDeadzone
                ),
                controls
            )
            _editingTouchLayout.value = null
            _events.tryEmit("Tata letak ${layout.name} disimpan")
        }
    }

    fun createNewTouchLayout(name: String, baseControls: List<TouchControlSpec>) {
        viewModelScope.launch {
            repository.createTouchLayout(name.ifBlank { "Profil Kustom" }, baseControls)
            _events.tryEmit("Profil sentuh '$name' dibuat & diaktifkan")
        }
    }

    fun deleteTouchLayout(layout: TouchLayoutEntity) {
        viewModelScope.launch {
            repository.deleteTouchLayout(layout.id)
            _events.tryEmit("Profil '${layout.name}' dihapus")
        }
    }

    fun setResolutionScale(scale: ResolutionScaleOption) {
        viewModelScope.launch {
            repository.updateVideoConfig { it.copy(resolutionScale = scale) }
        }
    }

    fun setDockedMode(docked: Boolean) {
        viewModelScope.launch {
            repository.updateVideoConfig { it.copy(dockedMode = docked) }
        }
    }

    fun setScalingFilter(filter: ScalingFilter) {
        viewModelScope.launch {
            repository.updateVideoConfig { it.copy(scalingFilter = filter) }
        }
    }

    fun setFsrSharpness(sharpness: Int) {
        viewModelScope.launch {
            repository.updateVideoConfig { it.copy(fsrSharpness = sharpness.coerceIn(0, 100)) }
        }
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        viewModelScope.launch {
            repository.updateVideoConfig { it.copy(aspectRatio = mode) }
        }
    }

    fun setAntiAliasing(mode: AntiAliasingMode) {
        viewModelScope.launch {
            repository.updateVideoConfig { it.copy(antiAliasing = mode) }
        }
    }

    fun updateVideoToggles(
        vsync: Boolean? = null,
        frameLimitPercent: Int? = null,
        asyncShaders: Boolean? = null,
        diskShaderCache: Boolean? = null,
        nceEnabled: Boolean? = null,
        showFpsHud: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateVideoConfig { cfg ->
                cfg.copy(
                    vsyncEnabled = vsync ?: cfg.vsyncEnabled,
                    frameLimitPercent = frameLimitPercent ?: cfg.frameLimitPercent,
                    asyncShaders = asyncShaders ?: cfg.asyncShaders,
                    diskShaderCache = diskShaderCache ?: cfg.diskShaderCache,
                    nceEnabled = nceEnabled ?: cfg.nceEnabled,
                    showFpsHud = showFpsHud ?: cfg.showFpsHud
                )
            }
        }
    }

    fun applyPerformancePreset(presetName: String) {
        viewModelScope.launch {
            when (presetName) {
                "battery" -> repository.updateVideoConfig {
                    it.copy(
                        resolutionScale = ResolutionScaleOption.SCALE_0_5,
                        dockedMode = false,
                        scalingFilter = ScalingFilter.BILINEAR,
                        antiAliasing = AntiAliasingMode.NONE,
                        nceEnabled = true,
                        asyncShaders = true
                    )
                }
                "balanced" -> repository.updateVideoConfig {
                    it.copy(
                        resolutionScale = ResolutionScaleOption.SCALE_1_0,
                        dockedMode = false,
                        scalingFilter = ScalingFilter.AMD_FSR,
                        fsrSharpness = 65,
                        antiAliasing = AntiAliasingMode.FXAA,
                        nceEnabled = true,
                        asyncShaders = true
                    )
                }
                "sharp" -> repository.updateVideoConfig {
                    it.copy(
                        resolutionScale = ResolutionScaleOption.SCALE_1_0,
                        dockedMode = true,
                        scalingFilter = ScalingFilter.AMD_FSR,
                        fsrSharpness = 80,
                        antiAliasing = AntiAliasingMode.FXAA
                    )
                }
                "ultra" -> repository.updateVideoConfig {
                    it.copy(
                        resolutionScale = ResolutionScaleOption.SCALE_1_5,
                        dockedMode = true,
                        scalingFilter = ScalingFilter.BICUBIC,
                        antiAliasing = AntiAliasingMode.SMAA
                    )
                }
            }
            _events.tryEmit("Preset visual diterapkan")
        }
    }

    fun refreshBluetoothState() {
        controllerManager.refreshPermissionsAndState()
    }

    fun startBluetoothScan() {
        val started = controllerManager.startBluetoothScan()
        if (!started) {
            _events.tryEmit("Aktifkan Bluetooth dan izinkan pemindaian perangkat")
        }
    }

    fun stopBluetoothScan() {
        controllerManager.stopBluetoothScan()
    }

    fun selectPreferredBluetoothDevice(device: BluetoothGamepadDevice) {
        viewModelScope.launch {
            repository.setPreferredBluetoothDevice(device.address, device.name)
            _events.tryEmit("Kontroler Bluetooth utama: ${device.name}")
        }
    }

    fun updateControllerPrefs(deadzone: Float? = null, rumble: Boolean? = null, autoSwitch: Boolean? = null) {
        viewModelScope.launch {
            repository.updateControllerPrefs(deadzone, rumble, autoSwitch)
        }
    }

    fun startButtonRemapCapture(button: ControlButtonId) {
        _capturingButton.value = button
        controllerManager.requestKeyCapture { keyCode ->
            _capturingButton.value = null
            viewModelScope.launch {
                repository.updateButtonMapping(button, keyCode)
                _events.tryEmit("${button.displayLabel} dipetakan ulang")
            }
        }
    }

    fun cancelButtonRemapCapture() {
        _capturingButton.value = null
        controllerManager.cancelKeyCapture()
    }

    fun resetButtonMappings() {
        viewModelScope.launch {
            repository.resetButtonMappings()
            _events.tryEmit("Pemetaan tombol kontroler dikembalikan ke standar")
        }
    }
}
