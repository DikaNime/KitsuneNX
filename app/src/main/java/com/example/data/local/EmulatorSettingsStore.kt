package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AntiAliasingMode
import com.example.data.model.AspectRatioMode
import com.example.data.model.ControlButtonId
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.ResolutionScaleOption
import com.example.data.model.ScalingFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.emulatorDataStore: DataStore<Preferences> by preferencesDataStore(name = "kitsune_settings")

data class ControllerSettings(
    val preferredBluetoothAddress: String? = null,
    val preferredBluetoothName: String? = null,
    val deadzone: Float = 0.14f,
    val rumbleEnabled: Boolean = true,
    val autoSwitchToGamepad: Boolean = true,
    val buttonMappings: Map<ControlButtonId, Int> = ControlButtonId.mappableButtons.associateWith { it.defaultKeyCode }
)

class EmulatorSettingsStore(private val context: Context) {

    private object Keys {
        val RESOLUTION_SCALE = floatPreferencesKey("resolution_scale")
        val DOCKED_MODE = booleanPreferencesKey("docked_mode")
        val SCALING_FILTER = stringPreferencesKey("scaling_filter")
        val FSR_SHARPNESS = intPreferencesKey("fsr_sharpness")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val ANTI_ALIASING = stringPreferencesKey("anti_aliasing")
        val VSYNC_ENABLED = booleanPreferencesKey("vsync_enabled")
        val FRAME_LIMIT = intPreferencesKey("frame_limit")
        val ASYNC_SHADERS = booleanPreferencesKey("async_shaders")
        val DISK_SHADER_CACHE = booleanPreferencesKey("disk_shader_cache")
        val NCE_ENABLED = booleanPreferencesKey("nce_enabled")
        val SHOW_FPS_HUD = booleanPreferencesKey("show_fps_hud")

        val BT_ADDRESS = stringPreferencesKey("bt_address")
        val BT_NAME = stringPreferencesKey("bt_name")
        val CONTROLLER_DEADZONE = floatPreferencesKey("controller_deadzone")
        val CONTROLLER_RUMBLE = booleanPreferencesKey("controller_rumble")
        val AUTO_SWITCH_GAMEPAD = booleanPreferencesKey("auto_switch_gamepad")
        val BUTTON_MAPPING_JSON = stringPreferencesKey("button_mapping_json")
    }

    val videoConfigFlow: Flow<EmulatorVideoConfig> = context.emulatorDataStore.data.map { prefs ->
        EmulatorVideoConfig(
            resolutionScale = ResolutionScaleOption.fromMultiplier(prefs[Keys.RESOLUTION_SCALE] ?: 1.0f),
            dockedMode = prefs[Keys.DOCKED_MODE] ?: false,
            scalingFilter = runCatching {
                ScalingFilter.valueOf(prefs[Keys.SCALING_FILTER] ?: ScalingFilter.AMD_FSR.name)
            }.getOrDefault(ScalingFilter.AMD_FSR),
            fsrSharpness = prefs[Keys.FSR_SHARPNESS] ?: 65,
            aspectRatio = runCatching {
                AspectRatioMode.valueOf(prefs[Keys.ASPECT_RATIO] ?: AspectRatioMode.RATIO_16_9.name)
            }.getOrDefault(AspectRatioMode.RATIO_16_9),
            antiAliasing = runCatching {
                AntiAliasingMode.valueOf(prefs[Keys.ANTI_ALIASING] ?: AntiAliasingMode.FXAA.name)
            }.getOrDefault(AntiAliasingMode.FXAA),
            vsyncEnabled = prefs[Keys.VSYNC_ENABLED] ?: true,
            frameLimitPercent = prefs[Keys.FRAME_LIMIT] ?: 100,
            asyncShaders = prefs[Keys.ASYNC_SHADERS] ?: true,
            diskShaderCache = prefs[Keys.DISK_SHADER_CACHE] ?: true,
            nceEnabled = prefs[Keys.NCE_ENABLED] ?: true,
            showFpsHud = prefs[Keys.SHOW_FPS_HUD] ?: true
        )
    }

    val controllerSettingsFlow: Flow<ControllerSettings> = context.emulatorDataStore.data.map { prefs ->
        val rawMap = prefs[Keys.BUTTON_MAPPING_JSON]
        val defaultMap = ControlButtonId.mappableButtons.associateWith { it.defaultKeyCode }.toMutableMap()
        if (!rawMap.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(rawMap)
                ControlButtonId.mappableButtons.forEach { btn ->
                    if (obj.has(btn.name)) {
                        defaultMap[btn] = obj.getInt(btn.name)
                    }
                }
            }
        }
        ControllerSettings(
            preferredBluetoothAddress = prefs[Keys.BT_ADDRESS],
            preferredBluetoothName = prefs[Keys.BT_NAME],
            deadzone = prefs[Keys.CONTROLLER_DEADZONE] ?: 0.14f,
            rumbleEnabled = prefs[Keys.CONTROLLER_RUMBLE] ?: true,
            autoSwitchToGamepad = prefs[Keys.AUTO_SWITCH_GAMEPAD] ?: true,
            buttonMappings = defaultMap
        )
    }

    suspend fun updateVideoConfig(transform: (EmulatorVideoConfig) -> EmulatorVideoConfig) {
        context.emulatorDataStore.edit { prefs ->
            val current = EmulatorVideoConfig(
                resolutionScale = ResolutionScaleOption.fromMultiplier(prefs[Keys.RESOLUTION_SCALE] ?: 1.0f),
                dockedMode = prefs[Keys.DOCKED_MODE] ?: false,
                scalingFilter = runCatching {
                    ScalingFilter.valueOf(prefs[Keys.SCALING_FILTER] ?: ScalingFilter.AMD_FSR.name)
                }.getOrDefault(ScalingFilter.AMD_FSR),
                fsrSharpness = prefs[Keys.FSR_SHARPNESS] ?: 65,
                aspectRatio = runCatching {
                    AspectRatioMode.valueOf(prefs[Keys.ASPECT_RATIO] ?: AspectRatioMode.RATIO_16_9.name)
                }.getOrDefault(AspectRatioMode.RATIO_16_9),
                antiAliasing = runCatching {
                    AntiAliasingMode.valueOf(prefs[Keys.ANTI_ALIASING] ?: AntiAliasingMode.FXAA.name)
                }.getOrDefault(AntiAliasingMode.FXAA),
                vsyncEnabled = prefs[Keys.VSYNC_ENABLED] ?: true,
                frameLimitPercent = prefs[Keys.FRAME_LIMIT] ?: 100,
                asyncShaders = prefs[Keys.ASYNC_SHADERS] ?: true,
                diskShaderCache = prefs[Keys.DISK_SHADER_CACHE] ?: true,
                nceEnabled = prefs[Keys.NCE_ENABLED] ?: true,
                showFpsHud = prefs[Keys.SHOW_FPS_HUD] ?: true
            )
            val updated = transform(current)
            prefs[Keys.RESOLUTION_SCALE] = updated.resolutionScale.multiplier
            prefs[Keys.DOCKED_MODE] = updated.dockedMode
            prefs[Keys.SCALING_FILTER] = updated.scalingFilter.name
            prefs[Keys.FSR_SHARPNESS] = updated.fsrSharpness
            prefs[Keys.ASPECT_RATIO] = updated.aspectRatio.name
            prefs[Keys.ANTI_ALIASING] = updated.antiAliasing.name
            prefs[Keys.VSYNC_ENABLED] = updated.vsyncEnabled
            prefs[Keys.FRAME_LIMIT] = updated.frameLimitPercent
            prefs[Keys.ASYNC_SHADERS] = updated.asyncShaders
            prefs[Keys.DISK_SHADER_CACHE] = updated.diskShaderCache
            prefs[Keys.NCE_ENABLED] = updated.nceEnabled
            prefs[Keys.SHOW_FPS_HUD] = updated.showFpsHud
        }
    }

    suspend fun setPreferredBluetoothDevice(address: String?, name: String?) {
        context.emulatorDataStore.edit { prefs ->
            if (address == null) {
                prefs.remove(Keys.BT_ADDRESS)
                prefs.remove(Keys.BT_NAME)
            } else {
                prefs[Keys.BT_ADDRESS] = address
                prefs[Keys.BT_NAME] = name ?: "Bluetooth Controller"
            }
        }
    }

    suspend fun updateControllerPrefs(
        deadzone: Float? = null,
        rumbleEnabled: Boolean? = null,
        autoSwitchToGamepad: Boolean? = null
    ) {
        context.emulatorDataStore.edit { prefs ->
            deadzone?.let { prefs[Keys.CONTROLLER_DEADZONE] = it.coerceIn(0.02f, 0.35f) }
            rumbleEnabled?.let { prefs[Keys.CONTROLLER_RUMBLE] = it }
            autoSwitchToGamepad?.let { prefs[Keys.AUTO_SWITCH_GAMEPAD] = it }
        }
    }

    suspend fun updateButtonMapping(button: ControlButtonId, keyCode: Int) {
        context.emulatorDataStore.edit { prefs ->
            val obj = runCatching {
                JSONObject(prefs[Keys.BUTTON_MAPPING_JSON] ?: "{}")
            }.getOrDefault(JSONObject())
            obj.put(button.name, keyCode)
            prefs[Keys.BUTTON_MAPPING_JSON] = obj.toString()
        }
    }

    suspend fun resetButtonMappings() {
        context.emulatorDataStore.edit { prefs ->
            prefs.remove(Keys.BUTTON_MAPPING_JSON)
        }
    }
}
