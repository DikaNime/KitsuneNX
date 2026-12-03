package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.input.InputManager
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.core.content.ContextCompat
import com.example.data.model.ControlButtonId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

enum class ControllerVendorType(val label: String) {
    NINTENDO_SWITCH("Nintendo Switch Pro / Joy-Con"),
    XBOX("Xbox Wireless Controller"),
    PLAYSTATION("DualSense / DualShock"),
    EIGHT_BIT_DO("8BitDo Wireless"),
    GENERIC("Kontroler Bluetooth / HID")
}

data class ConnectedGamepadInfo(
    val deviceId: Int,
    val name: String,
    val vendorId: Int,
    val productId: Int,
    val isExternal: Boolean,
    val hasVibrator: Boolean,
    val vendorType: ControllerVendorType
)

data class BluetoothGamepadDevice(
    val name: String,
    val address: String,
    val isBonded: Boolean,
    val isLikelyController: Boolean
)

data class ControllerLiveState(
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val dpadX: Float = 0f,
    val dpadY: Float = 0f,
    val pressedButtons: Set<ControlButtonId> = emptySet(),
    val lastKeyCode: Int? = null,
    val lastKeyName: String = "Menunggu input...",
    val lastSourceName: String = "-"
)

class ControllerManager(private val context: Context) {

    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _connectedGamepads = MutableStateFlow<List<ConnectedGamepadInfo>>(emptyList())
    val connectedGamepads: StateFlow<List<ConnectedGamepadInfo>> = _connectedGamepads.asStateFlow()

    private val _pairedBluetoothDevices = MutableStateFlow<List<BluetoothGamepadDevice>>(emptyList())
    val pairedBluetoothDevices: StateFlow<List<BluetoothGamepadDevice>> = _pairedBluetoothDevices.asStateFlow()

    private val _discoveredBluetoothDevices = MutableStateFlow<List<BluetoothGamepadDevice>>(emptyList())
    val discoveredBluetoothDevices: StateFlow<List<BluetoothGamepadDevice>> = _discoveredBluetoothDevices.asStateFlow()

    private val _isScanningBluetooth = MutableStateFlow(false)
    val isScanningBluetooth: StateFlow<Boolean> = _isScanningBluetooth.asStateFlow()

    private val _bluetoothEnabled = MutableStateFlow(false)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    private val _hasBluetoothPermissions = MutableStateFlow(false)
    val hasBluetoothPermissions: StateFlow<Boolean> = _hasBluetoothPermissions.asStateFlow()

    private val _liveState = MutableStateFlow(ControllerLiveState())
    val liveState: StateFlow<ControllerLiveState> = _liveState.asStateFlow()

    private var currentMappings: Map<ControlButtonId, Int> =
        ControlButtonId.mappableButtons.associateWith { it.defaultKeyCode }
    private var deadzone: Float = 0.14f
    private var captureNextKeyCallback: ((Int) -> Unit)? = null

    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshConnectedGamepads()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshConnectedGamepads()
        override fun onInputDeviceChanged(deviceId: Int) = refreshConnectedGamepads()
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    _bluetoothEnabled.value = bluetoothAdapter?.isEnabled == true
                    refreshBluetoothDevices()
                }
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && hasConnectPermission()) {
                        val name = runCatching { device.name }.getOrNull() ?: "Perangkat Bluetooth"
                        val addr = device.address ?: return
                        val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
                        val likelyController = majorClass == BluetoothClass.Device.Major.PERIPHERAL ||
                            name.contains("controller", true) ||
                            name.contains("gamepad", true) ||
                            name.contains("pro", true) ||
                            name.contains("joy-con", true) ||
                            name.contains("xbox", true) ||
                            name.contains("dualsense", true) ||
                            name.contains("8bitdo", true)
                        val entry = BluetoothGamepadDevice(
                            name = name,
                            address = addr,
                            isBonded = device.bondState == BluetoothDevice.BOND_BONDED,
                            isLikelyController = likelyController
                        )
                        _discoveredBluetoothDevices.update { current ->
                            if (current.any { it.address == entry.address }) current else current + entry
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanningBluetooth.value = false
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    refreshConnectedGamepads()
                    refreshBluetoothDevices()
                }
            }
        }
    }

    private var registered = false

    fun start() {
        if (registered) return
        registered = true
        inputManager.registerInputDeviceListener(inputDeviceListener, null)
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            context,
            bluetoothReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        refreshPermissionsAndState()
        refreshConnectedGamepads()
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { inputManager.unregisterInputDeviceListener(inputDeviceListener) }
        runCatching { context.unregisterReceiver(bluetoothReceiver) }
        stopBluetoothScan()
    }

    fun updateSettings(mappings: Map<ControlButtonId, Int>, deadzone: Float) {
        this.currentMappings = mappings
        this.deadzone = deadzone
    }

    fun requiredBluetoothPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun refreshPermissionsAndState() {
        _hasBluetoothPermissions.value = hasConnectPermission() && hasScanPermission()
        _bluetoothEnabled.value = bluetoothAdapter?.isEnabled == true
        refreshBluetoothDevices()
        refreshConnectedGamepads()
    }

    fun refreshConnectedGamepads() {
        val ids = inputManager.inputDeviceIds
        val list = mutableListOf<ConnectedGamepadInfo>()
        for (id in ids) {
            val device = InputDevice.getDevice(id) ?: continue
            val sources = device.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (!isGamepad) continue
            val name = device.name ?: "Gamepad #$id"
            val vendorType = classifyController(name, device.vendorId)
            val hasVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                device.vibratorManager.vibratorIds.isNotEmpty()
            } else {
                @Suppress("DEPRECATION")
                device.vibrator.hasVibrator()
            }
            list.add(
                ConnectedGamepadInfo(
                    deviceId = id,
                    name = name,
                    vendorId = device.vendorId,
                    productId = device.productId,
                    isExternal = device.isExternal,
                    hasVibrator = hasVibrator,
                    vendorType = vendorType
                )
            )
        }
        _connectedGamepads.value = list
    }

    @SuppressLint("MissingPermission")
    fun refreshBluetoothDevices() {
        val adapter = bluetoothAdapter
        if (adapter == null || !hasConnectPermission()) {
            _pairedBluetoothDevices.value = emptyList()
            return
        }
        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        _pairedBluetoothDevices.value = bonded.map { device ->
            val name = runCatching { device.name }.getOrNull() ?: "Perangkat Bluetooth"
            val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
            val likelyController = majorClass == BluetoothClass.Device.Major.PERIPHERAL ||
                name.contains("controller", true) ||
                name.contains("gamepad", true) ||
                name.contains("pro", true) ||
                name.contains("joy-con", true) ||
                name.contains("xbox", true) ||
                name.contains("dual", true) ||
                name.contains("8bitdo", true)
            BluetoothGamepadDevice(
                name = name,
                address = device.address,
                isBonded = true,
                isLikelyController = likelyController
            )
        }.sortedByDescending { it.isLikelyController }
    }

    @SuppressLint("MissingPermission")
    fun startBluetoothScan(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        if (!adapter.isEnabled || !hasScanPermission()) return false
        _discoveredBluetoothDevices.value = emptyList()
        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
        val started = runCatching { adapter.startDiscovery() }.getOrDefault(false)
        _isScanningBluetooth.value = started
        return started
    }

    @SuppressLint("MissingPermission")
    fun stopBluetoothScan() {
        val adapter = bluetoothAdapter ?: return
        if (hasScanPermission() && runCatching { adapter.isDiscovering }.getOrDefault(false)) {
            runCatching { adapter.cancelDiscovery() }
        }
        _isScanningBluetooth.value = false
    }

    fun requestKeyCapture(onCaptured: (Int) -> Unit) {
        captureNextKeyCallback = onCaptured
    }

    fun cancelKeyCapture() {
        captureNextKeyCallback = null
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val isFromController = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            KeyEvent.isGamepadButton(event.keyCode)

        if (!isFromController) return false

        if (event.action == KeyEvent.ACTION_DOWN && captureNextKeyCallback != null) {
            val cb = captureNextKeyCallback
            captureNextKeyCallback = null
            cb?.invoke(event.keyCode)
            return true
        }

        val mappedButton = currentMappings.entries.firstOrNull { it.value == event.keyCode }?.key
        val keyLabel = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
        val srcName = event.device?.name ?: "Gamepad"

        _liveState.update { state ->
            val updatedButtons = state.pressedButtons.toMutableSet()
            if (mappedButton != null) {
                if (event.action == KeyEvent.ACTION_DOWN) updatedButtons.add(mappedButton)
                else if (event.action == KeyEvent.ACTION_UP) updatedButtons.remove(mappedButton)
            }
            state.copy(
                pressedButtons = updatedButtons,
                lastKeyCode = event.keyCode,
                lastKeyName = keyLabel,
                lastSourceName = srcName
            )
        }
        return true
    }

    fun handleMotionEvent(event: MotionEvent): Boolean {
        val isFromController = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!isFromController || event.action != MotionEvent.ACTION_MOVE) return false

        fun applyDeadzone(raw: Float): Float {
            return if (abs(raw) < deadzone) 0f else raw.coerceIn(-1f, 1f)
        }

        val lx = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_X))
        val ly = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Y))
        val rx = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Z))
        val ry = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RZ))
        val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER).coerceIn(0f, 1f)
        val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER).coerceIn(0f, 1f)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        _liveState.update { state ->
            val buttons = state.pressedButtons.toMutableSet()
            if (lt > 0.35f) buttons.add(ControlButtonId.BTN_ZL) else if (lt < 0.1f) buttons.remove(ControlButtonId.BTN_ZL)
            if (rt > 0.35f) buttons.add(ControlButtonId.BTN_ZR) else if (rt < 0.1f) buttons.remove(ControlButtonId.BTN_ZR)
            state.copy(
                leftStickX = lx,
                leftStickY = ly,
                rightStickX = rx,
                rightStickY = ry,
                leftTrigger = lt,
                rightTrigger = rt,
                dpadX = hatX,
                dpadY = hatY,
                pressedButtons = buttons,
                lastSourceName = event.device?.name ?: "Gamepad"
            )
        }
        return true
    }

    fun updateVirtualInput(
        leftStickX: Float? = null,
        leftStickY: Float? = null,
        rightStickX: Float? = null,
        rightStickY: Float? = null,
        buttonPressed: Pair<ControlButtonId, Boolean>? = null
    ) {
        _liveState.update { state ->
            val btns = state.pressedButtons.toMutableSet()
            if (buttonPressed != null) {
                if (buttonPressed.second) btns.add(buttonPressed.first) else btns.remove(buttonPressed.first)
            }
            state.copy(
                leftStickX = leftStickX ?: state.leftStickX,
                leftStickY = leftStickY ?: state.leftStickY,
                rightStickX = rightStickX ?: state.rightStickX,
                rightStickY = rightStickY ?: state.rightStickY,
                pressedButtons = btns,
                lastKeyName = buttonPressed?.let { "${it.first.shortLabel} (Sentuh)" } ?: state.lastKeyName
            )
        }
    }

    private fun classifyController(name: String, vendorId: Int): ControllerVendorType {
        val lower = name.lowercase()
        return when {
            vendorId == 0x057E || lower.contains("nintendo") || lower.contains("pro controller") || lower.contains("joy-con") ->
                ControllerVendorType.NINTENDO_SWITCH
            vendorId == 0x045E || lower.contains("xbox") ->
                ControllerVendorType.XBOX
            vendorId == 0x054C || lower.contains("dualsense") || lower.contains("dualshock") || lower.contains("wireless controller") ->
                ControllerVendorType.PLAYSTATION
            vendorId == 0x2DC8 || lower.contains("8bitdo") ->
                ControllerVendorType.EIGHT_BIT_DO
            else -> ControllerVendorType.GENERIC
        }
    }
}
