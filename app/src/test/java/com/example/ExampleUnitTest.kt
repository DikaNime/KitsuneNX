package com.example

import com.example.data.model.ControlButtonId
import com.example.data.model.ResolutionScaleOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun resolution_scaling_computes_handheld_and_docked_dimensions() {
        assertEquals("1280×720", ResolutionScaleOption.SCALE_1_0.resolutionText(dockedMode = false))
        assertEquals("1920×1080", ResolutionScaleOption.SCALE_1_0.resolutionText(dockedMode = true))
        assertEquals("640×360", ResolutionScaleOption.SCALE_0_5.resolutionText(dockedMode = false))
        assertEquals("2880×1620", ResolutionScaleOption.SCALE_1_5.resolutionText(dockedMode = true))
        assertEquals("3840×2160", ResolutionScaleOption.SCALE_2_0.resolutionText(dockedMode = true))
    }

    @Test
    fun mappable_buttons_contain_core_switch_inputs() {
        val buttons = ControlButtonId.mappableButtons
        assertTrue(buttons.contains(ControlButtonId.BTN_A))
        assertTrue(buttons.contains(ControlButtonId.BTN_ZL))
        assertTrue(buttons.contains(ControlButtonId.BTN_ZR))
        assertTrue(buttons.contains(ControlButtonId.BTN_PLUS))
    }
}
