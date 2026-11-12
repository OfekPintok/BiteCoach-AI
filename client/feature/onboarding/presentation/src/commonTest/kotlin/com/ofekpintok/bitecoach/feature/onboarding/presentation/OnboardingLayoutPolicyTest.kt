package com.ofekpintok.bitecoach.feature.onboarding.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OnboardingLayoutPolicyTest {

    @Test
    fun `footerHeightDp is strictly invariant and equals sum of dots, spacing, primary button and secondary slot`() {
        val expected = OnboardingLayoutPolicy.DOTS_HEIGHT_DP +
            OnboardingLayoutPolicy.SPACING_DP +
            OnboardingLayoutPolicy.PRIMARY_BUTTON_HEIGHT_DP +
            OnboardingLayoutPolicy.SPACING_DP +
            OnboardingLayoutPolicy.SECONDARY_BUTTON_HEIGHT_DP

        assertEquals(138f, expected)
        assertEquals(expected, OnboardingLayoutPolicy.footerHeightDp())
    }

    @Test
    fun `topBarHeightDp is invariant and provides sufficient touch target height`() {
        assertEquals(48f, OnboardingLayoutPolicy.TOP_BAR_HEIGHT_DP)
    }

    @Test
    fun `maxAllowedBarHeightDp enforces separation from target label zone`() {
        val chartHeight = 84f
        val maxBar = OnboardingLayoutPolicy.maxAllowedBarHeightDp(chartHeight)
        assertTrue(maxBar <= chartHeight - OnboardingLayoutPolicy.TARGET_LABEL_TOP_MARGIN_DP)
        assertEquals(52f, maxBar)
    }
}
