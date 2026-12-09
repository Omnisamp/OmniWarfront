package com.salyvn.omniwarfront

import com.salyvn.omniwarfront.config.WardCaptureMode
import com.salyvn.omniwarfront.ward.ControlWardModule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WarfrontDomainEdgeTest {

    @Test
    fun controlWardCaptureProgressClampsBetweenZeroAndOne() {
        assertEquals(0.0, ControlWardModule.advanceCaptureProgress(0.0, contested = false, stepSeconds = 5.0, captureSeconds = 8.0), 1e-6)
        assertEquals(1.0, ControlWardModule.advanceCaptureProgress(1.0, contested = true, stepSeconds = 5.0, captureSeconds = 8.0), 1e-6)
        assertEquals(0.5, ControlWardModule.advanceCaptureProgress(0.0, contested = true, stepSeconds = 4.0, captureSeconds = 8.0), 1e-6)
        assertEquals(0.0, ControlWardModule.advanceCaptureProgress(0.1, contested = false, stepSeconds = 4.0, captureSeconds = 8.0), 1e-6)
    }

    @Test
    fun wardCaptureModeParserHandlesCaseAndUnknownDefaults() {
        assertEquals(WardCaptureMode.DESTROY, WardCaptureMode.parse("DESTROY"))
        assertEquals(WardCaptureMode.FLIP, WardCaptureMode.parse("flip"))
        assertEquals(WardCaptureMode.FLIP, WardCaptureMode.parse("nonsense"))
    }
}
