package com.ofekpintok.bitecoach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class HydrationConstantsTest {

    @Test
    fun glassGoalFor2500MlIs10Glasses() {
        assertEquals(10, HydrationConstants.glassGoal(2500))
    }

    @Test
    fun glassGoalRoundsUpPartialGlass() {
        assertEquals(11, HydrationConstants.glassGoal(2600))
    }

    @Test
    fun glassesConsumedCalculatesExactAndFractionalGlasses() {
        assertEquals(6.0, HydrationConstants.glassesConsumed(1500))
        assertEquals(6.6, HydrationConstants.glassesConsumed(1650))
        assertEquals(0.0, HydrationConstants.glassesConsumed(0))
    }
}
