package com.team2.carddogam.pet

class StepCalculator {
    private var lastReportedValue: Long = -1L

    fun calculateDelta(currentStepCount: Long): Int {
        if (currentStepCount < 0L) return 0

        // First sensor reading or sensor reset / reboot
        if (lastReportedValue == -1L || currentStepCount < lastReportedValue) {
            lastReportedValue = currentStepCount
            return 0
        }

        // Duplicate value
        if (currentStepCount == lastReportedValue) {
            return 0
        }

        val delta = (currentStepCount - lastReportedValue).toInt()
        lastReportedValue = currentStepCount
        return if (delta > 0) delta else 0
    }

    fun resetSession() {
        lastReportedValue = -1L
    }
}
