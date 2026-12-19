package com.andrerinas.openheadunit.utils

/**
 * Step indices and visibility rules for the setup wizard (`OnboardingActivity`).
 * Pure Kotlin so step ordering and platform/connection skipping can be unit-tested without Android.
 */
object OnboardingStepPolicy {
    const val STEP_WELCOME = 0
    const val STEP_SAFETY = 1
    const val STEP_PROFILES = 2
    const val STEP_PLATFORM = 3
    const val STEP_CONNECTION = 4
    const val STEP_CARPLAY = 5
    const val STEP_VIDEO = 6
    const val STEP_DISPLAY = 7
    const val STEP_DPI = 8
    const val STEP_APPEARANCE = 9
    const val STEP_AUDIO = 10
    const val STEP_AUTOMATION = 11
    const val STEP_LAUNCHER = 12
    const val STEP_GPS = 13
    const val STEP_VEHICLE = 14
    const val STEP_PERMISSIONS = 15
    const val STEP_READY = 16
    const val STEP_COUNT = 17

    fun isHidden(
        step: Int,
        showsAndroidAuto: Boolean,
        showsCarPlay: Boolean,
        showsExternalGps: Boolean,
    ): Boolean = when (step) {
        STEP_CARPLAY -> !showsCarPlay
        STEP_VEHICLE -> !showsAndroidAuto
        STEP_GPS -> !showsExternalGps
        else -> false
    }

    fun visibleSteps(
        showsAndroidAuto: Boolean,
        showsCarPlay: Boolean,
        showsExternalGps: Boolean,
    ): List<Int> = (0 until STEP_COUNT).filter {
        it != STEP_WELCOME && !isHidden(it, showsAndroidAuto, showsCarPlay, showsExternalGps)
    }
}
