package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ResolutionScaleOption
import com.example.data.model.TouchControlsSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("KitsuneNX", appName)
    }

    @Test
    fun `resolution scaling computes handheld and docked dimensions`() {
        assertEquals("1280×720", ResolutionScaleOption.SCALE_1_0.resolutionText(dockedMode = false))
        assertEquals("1920×1080", ResolutionScaleOption.SCALE_1_0.resolutionText(dockedMode = true))
        assertEquals("640×360", ResolutionScaleOption.SCALE_0_5.resolutionText(dockedMode = false))
        assertEquals("2880×1620", ResolutionScaleOption.SCALE_1_5.resolutionText(dockedMode = true))
    }

    @Test
    fun `touch control serialization round trip preserves controls`() {
        val original = TouchControlsSerializer.defaultHandheldLayout()
        val json = TouchControlsSerializer.toJson(original)
        val restored = TouchControlsSerializer.fromJson(json)
        assertEquals(original.size, restored.size)
        assertTrue(restored.any { it.id == original.first().id && it.xRatio == original.first().xRatio })
    }
}
