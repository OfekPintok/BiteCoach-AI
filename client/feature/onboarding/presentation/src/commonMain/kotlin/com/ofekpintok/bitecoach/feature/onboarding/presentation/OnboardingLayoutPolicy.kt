package com.ofekpintok.bitecoach.feature.onboarding.presentation

public object OnboardingLayoutPolicy {
    public const val TOP_BAR_HEIGHT_DP: Float = 48f
    public const val PRIMARY_BUTTON_HEIGHT_DP: Float = 54f
    public const val SECONDARY_BUTTON_HEIGHT_DP: Float = 44f
    public const val DOTS_HEIGHT_DP: Float = 8f
    public const val SPACING_DP: Float = 16f
    public const val TARGET_LABEL_TOP_MARGIN_DP: Float = 26f

    /**
     * Total invariant footer height. Strictly constant across all steps so that
     * the HorizontalPager never shifts or resizes vertically during transitions.
     */
    public fun footerHeightDp(): Float =
        DOTS_HEIGHT_DP + SPACING_DP + PRIMARY_BUTTON_HEIGHT_DP + SPACING_DP + SECONDARY_BUTTON_HEIGHT_DP

    /**
     * Ensures bars in the weekly calorie chart never reach the target label zone.
     */
    public fun maxAllowedBarHeightDp(totalChartHeightDp: Float): Float =
        (totalChartHeightDp - TARGET_LABEL_TOP_MARGIN_DP - 6f).coerceAtLeast(0f)
}
