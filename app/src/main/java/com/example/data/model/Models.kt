package com.example.data.model

import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject

enum class RomFormat(val label: String) {
    NRO("NRO Homebrew"),
    NSP("NSP Package"),
    XCI("XCI Cartridge"),
    NCA("NCA Content")
}

enum class ControlButtonId(
    val displayLabel: String,
    val shortLabel: String,
    val defaultKeyCode: Int
) {
    LEFT_STICK("Analog Kiri", "L-Stick", KeyEvent.KEYCODE_BUTTON_THUMBL),
    RIGHT_STICK("Analog Kanan", "R-Stick", KeyEvent.KEYCODE_BUTTON_THUMBR),
    DPAD("D-Pad Arah", "D-Pad", KeyEvent.KEYCODE_DPAD_UP),
    BTN_A("Tombol A", "A", KeyEvent.KEYCODE_BUTTON_B),
    BTN_B("Tombol B", "B", KeyEvent.KEYCODE_BUTTON_A),
    BTN_X("Tombol X", "X", KeyEvent.KEYCODE_BUTTON_Y),
    BTN_Y("Tombol Y", "Y", KeyEvent.KEYCODE_BUTTON_X),
    BTN_L("Bumper L", "L", KeyEvent.KEYCODE_BUTTON_L1),
    BTN_R("Bumper R", "R", KeyEvent.KEYCODE_BUTTON_R1),
    BTN_ZL("Trigger ZL", "ZL", KeyEvent.KEYCODE_BUTTON_L2),
    BTN_ZR("Trigger ZR", "ZR", KeyEvent.KEYCODE_BUTTON_R2),
    BTN_MINUS("Tombol Minus (-)", "-", KeyEvent.KEYCODE_BUTTON_SELECT),
    BTN_PLUS("Tombol Plus (+)", "+", KeyEvent.KEYCODE_BUTTON_START),
    BTN_HOME("Home", "HOME", KeyEvent.KEYCODE_BUTTON_MODE),
    BTN_CAPTURE("Capture", "CAP", KeyEvent.KEYCODE_MEDIA_RECORD),
    BTN_L3("Tekan Stick L3", "L3", KeyEvent.KEYCODE_BUTTON_THUMBL),
    BTN_R3("Tekan Stick R3", "R3", KeyEvent.KEYCODE_BUTTON_THUMBR);

    companion object {
        val mappableButtons: List<ControlButtonId> = listOf(
            BTN_A, BTN_B, BTN_X, BTN_Y,
            BTN_L, BTN_R, BTN_ZL, BTN_ZR,
            BTN_MINUS, BTN_PLUS, BTN_L3, BTN_R3, BTN_HOME
        )
    }
}

data class TouchControlSpec(
    val id: ControlButtonId,
    val xRatio: Float,
    val yRatio: Float,
    val sizeDp: Float,
    val opacity: Float = 0.82f,
    val visible: Boolean = true
)

enum class ResolutionScaleOption(
    val multiplier: Float,
    val label: String,
    val tierTag: String
) {
    SCALE_0_5(0.5f, "0.5x", "Hemat Daya"),
    SCALE_0_75(0.75f, "0.75x", "Ringan"),
    SCALE_1_0(1.0f, "1.0x", "Native"),
    SCALE_1_5(1.5f, "1.5x", "Tajam QHD"),
    SCALE_2_0(2.0f, "2.0x", "Ultra 4K");

    fun outputWidth(dockedMode: Boolean): Int {
        val base = if (dockedMode) 1920 else 1280
        return (base * multiplier).toInt()
    }

    fun outputHeight(dockedMode: Boolean): Int {
        val base = if (dockedMode) 1080 else 720
        return (base * multiplier).toInt()
    }

    fun resolutionText(dockedMode: Boolean): String {
        return "${outputWidth(dockedMode)}×${outputHeight(dockedMode)}"
    }

    companion object {
        fun fromMultiplier(value: Float): ResolutionScaleOption {
            return entries.minByOrNull { kotlin.math.abs(it.multiplier - value) } ?: SCALE_1_0
        }
    }
}

enum class ScalingFilter(val label: String, val subtitle: String) {
    AMD_FSR("AMD FSR 1.0", "Upscaling tajam rendah beban GPU"),
    BILINEAR("Bilinear", "Halus standar untuk semua game"),
    BICUBIC("Bicubic", "Kontras lebih kaya di layar besar"),
    NEAREST("Nearest Neighbor", "Tajam piksel sempurna untuk 2D retro")
}

enum class AspectRatioMode(val label: String, val ratioValue: Float?) {
    RATIO_16_9("16:9 Asli Switch", 16f / 9f),
    RATIO_21_9("21:9 Ultrawide", 21f / 9f),
    RATIO_4_3("4:3 Klasik", 4f / 3f),
    STRETCH("Penuhi Layar", null)
}

enum class AntiAliasingMode(val label: String) {
    NONE("Mati (Performa Maks)"),
    FXAA("FXAA (Cepat)"),
    SMAA("SMAA (Subpixel Halus)")
}

data class EmulatorVideoConfig(
    val resolutionScale: ResolutionScaleOption = ResolutionScaleOption.SCALE_1_0,
    val dockedMode: Boolean = false,
    val scalingFilter: ScalingFilter = ScalingFilter.AMD_FSR,
    val fsrSharpness: Int = 65,
    val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_16_9,
    val antiAliasing: AntiAliasingMode = AntiAliasingMode.FXAA,
    val vsyncEnabled: Boolean = true,
    val frameLimitPercent: Int = 100,
    val asyncShaders: Boolean = true,
    val diskShaderCache: Boolean = true,
    val nceEnabled: Boolean = true,
    val showFpsHud: Boolean = true
)

object TouchControlsSerializer {
    fun defaultHandheldLayout(): List<TouchControlSpec> = listOf(
        TouchControlSpec(ControlButtonId.BTN_ZL, 0.08f, 0.14f, 58f, 0.82f, true),
        TouchControlSpec(ControlButtonId.BTN_L, 0.08f, 0.28f, 58f, 0.82f, true),
        TouchControlSpec(ControlButtonId.LEFT_STICK, 0.14f, 0.56f, 118f, 0.86f, true),
        TouchControlSpec(ControlButtonId.DPAD, 0.25f, 0.77f, 108f, 0.84f, true),
        TouchControlSpec(ControlButtonId.BTN_MINUS, 0.37f, 0.86f, 44f, 0.72f, true),
        TouchControlSpec(ControlButtonId.BTN_CAPTURE, 0.43f, 0.86f, 40f, 0.65f, true),
        TouchControlSpec(ControlButtonId.BTN_HOME, 0.57f, 0.86f, 40f, 0.65f, true),
        TouchControlSpec(ControlButtonId.BTN_PLUS, 0.63f, 0.86f, 44f, 0.72f, true),
        TouchControlSpec(ControlButtonId.BTN_ZR, 0.92f, 0.14f, 58f, 0.82f, true),
        TouchControlSpec(ControlButtonId.BTN_R, 0.92f, 0.28f, 58f, 0.82f, true),
        TouchControlSpec(ControlButtonId.BTN_X, 0.84f, 0.45f, 54f, 0.88f, true),
        TouchControlSpec(ControlButtonId.BTN_Y, 0.77f, 0.57f, 54f, 0.88f, true),
        TouchControlSpec(ControlButtonId.BTN_A, 0.91f, 0.57f, 54f, 0.88f, true),
        TouchControlSpec(ControlButtonId.BTN_B, 0.84f, 0.69f, 54f, 0.88f, true),
        TouchControlSpec(ControlButtonId.RIGHT_STICK, 0.74f, 0.78f, 110f, 0.84f, true),
        TouchControlSpec(ControlButtonId.BTN_L3, 0.22f, 0.36f, 44f, 0.68f, false),
        TouchControlSpec(ControlButtonId.BTN_R3, 0.78f, 0.36f, 44f, 0.68f, false)
    )

    fun actionClawLayout(): List<TouchControlSpec> = defaultHandheldLayout().map { spec ->
        when (spec.id) {
            ControlButtonId.BTN_ZR -> spec.copy(xRatio = 0.88f, yRatio = 0.18f, sizeDp = 64f)
            ControlButtonId.BTN_ZL -> spec.copy(xRatio = 0.12f, yRatio = 0.18f, sizeDp = 64f)
            ControlButtonId.RIGHT_STICK -> spec.copy(xRatio = 0.82f, yRatio = 0.74f, sizeDp = 116f)
            ControlButtonId.BTN_A -> spec.copy(xRatio = 0.92f, yRatio = 0.50f)
            ControlButtonId.BTN_B -> spec.copy(xRatio = 0.84f, yRatio = 0.58f)
            ControlButtonId.BTN_X -> spec.copy(xRatio = 0.84f, yRatio = 0.40f)
            ControlButtonId.BTN_Y -> spec.copy(xRatio = 0.75f, yRatio = 0.50f)
            ControlButtonId.BTN_L3, ControlButtonId.BTN_R3 -> spec.copy(visible = true)
            else -> spec
        }
    }

    fun retro2DLayout(): List<TouchControlSpec> = defaultHandheldLayout().map { spec ->
        when (spec.id) {
            ControlButtonId.DPAD -> spec.copy(xRatio = 0.15f, yRatio = 0.66f, sizeDp = 128f)
            ControlButtonId.LEFT_STICK -> spec.copy(xRatio = 0.27f, yRatio = 0.82f, sizeDp = 92f, opacity = 0.6f)
            ControlButtonId.RIGHT_STICK -> spec.copy(visible = false)
            ControlButtonId.BTN_L3, ControlButtonId.BTN_R3 -> spec.copy(visible = false)
            else -> spec
        }
    }

    fun toJson(controls: List<TouchControlSpec>): String {
        val array = JSONArray()
        controls.forEach { spec ->
            array.put(
                JSONObject().apply {
                    put("id", spec.id.name)
                    put("x", spec.xRatio.toDouble())
                    put("y", spec.yRatio.toDouble())
                    put("size", spec.sizeDp.toDouble())
                    put("opacity", spec.opacity.toDouble())
                    put("visible", spec.visible)
                }
            )
        }
        return array.toString()
    }

    fun fromJson(raw: String): List<TouchControlSpec> {
        val fallback = defaultHandheldLayout().associateBy { it.id }.toMutableMap()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = ControlButtonId.valueOf(obj.getString("id"))
                fallback[id] = TouchControlSpec(
                    id = id,
                    xRatio = obj.getDouble("x").toFloat().coerceIn(0.05f, 0.95f),
                    yRatio = obj.getDouble("y").toFloat().coerceIn(0.08f, 0.92f),
                    sizeDp = obj.getDouble("size").toFloat().coerceIn(34f, 160f),
                    opacity = obj.getDouble("opacity").toFloat().coerceIn(0.2f, 1.0f),
                    visible = obj.getBoolean("visible")
                )
            }
        }
        return ControlButtonId.entries.mapNotNull { fallback[it] }
    }
}
