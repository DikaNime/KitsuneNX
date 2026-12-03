package com.example.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Build

data class DeviceGpuInfo(
    val socName: String,
    val deviceModel: String,
    val glRenderer: String,
    val glVendor: String,
    val glVersion: String,
    val vulkanSupported: Boolean,
    val vulkanVersionLabel: String,
    val vulkanLevel: Int,
    val isAdreno: Boolean,
    val isMali: Boolean,
    val totalRamGb: String,
    val recommendation: String
)

object GpuHardwareInspector {

    fun inspect(context: Context): DeviceGpuInfo {
        val pm = context.packageManager
        val vulkanSupported = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        val vulkanVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            pm.systemAvailableFeatures
                .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
                ?.version ?: 0
        } else {
            0
        }
        val vulkanLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            pm.systemAvailableFeatures
                .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL }
                ?.version ?: 0
        } else {
            0
        }

        val vulkanLabel = if (vulkanVersionCode > 0) {
            val major = (vulkanVersionCode shr 22) and 0x3FF
            val minor = (vulkanVersionCode shr 12) and 0x3FF
            val patch = vulkanVersionCode and 0xFFF
            "Vulkan $major.$minor.$patch"
        } else if (vulkanSupported) {
            "Vulkan 1.1+"
        } else {
            "OpenGL ES Fallback"
        }

        val (renderer, vendor, version) = queryEglInfo()

        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val ramGb = String.format(java.util.Locale.US, "%.1f GB", memInfo.totalMem / (1024.0 * 1024.0 * 1024.0))

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != "unknown") {
            Build.SOC_MODEL
        } else {
            Build.HARDWARE.uppercase()
        }

        val lowerRenderer = renderer.lowercase()
        val isAdreno = lowerRenderer.contains("adreno")
        val isMali = lowerRenderer.contains("mali")

        val recommendation = when {
            isAdreno -> "GPU Adreno terdeteksi! Gunakan Mesa Turnip v24.3.0 untuk kompatibilitas shader dan FPS optimal."
            isMali -> "GPU ARM Mali terdeteksi. Gunakan System Vulkan Driver atau aktifkan Async Shaders untuk stabilitas terbaik."
            else -> "Gunakan System Vulkan Driver bawaan perangkat dengan penskalaan 0.75x–1.0x untuk frame rate stabil."
        }

        return DeviceGpuInfo(
            socName = soc,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            glRenderer = renderer,
            glVendor = vendor,
            glVersion = version,
            vulkanSupported = vulkanSupported,
            vulkanVersionLabel = vulkanLabel,
            vulkanLevel = vulkanLevel,
            isAdreno = isAdreno,
            isMali = isMali,
            totalRamGb = ramGb,
            recommendation = recommendation
        )
    }

    private fun queryEglInfo(): Triple<String, String, String> {
        return try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) {
                return Triple("Android GPU", "System", "OpenGL ES 3.2")
            }
            val attribList = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfig, 0)
            val config = configs[0] ?: return Triple("Android GPU", "System", "OpenGL ES 3.2")

            val surfaceAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val surface = EGL14.eglCreatePbufferSurface(display, config, surfaceAttribs, 0)
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val ctx = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            EGL14.eglMakeCurrent(display, surface, surface, ctx)

            val glRenderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "Unknown Renderer"
            val glVendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "Unknown Vendor"
            val glVersion = GLES20.glGetString(GLES20.GL_VERSION) ?: "OpenGL ES"

            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, ctx)
            EGL14.eglTerminate(display)

            Triple(glRenderer, glVendor, glVersion)
        } catch (_: Throwable) {
            Triple("System Graphics Engine", "Android OS", "OpenGL ES 3.2")
        }
    }
}
