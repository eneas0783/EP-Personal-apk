package com.example.util

import kotlin.math.roundToInt

data class ZoneDetail(
    val percentage: Int,
    val weightKg: Float,
    val repsEstimate: String,
    val focusDescription: String
)

object OneRepMaxCalculator {

    /**
     * Epley Formula with RPE (Rate of Perceived Exertion) integration:
     * Effective Reps = Reps + (10 - RPE)
     * e.g., 100kg x 5 reps @ RPE 8 => 5 + 2 = 7 reps to failure
     */
    fun calculate1RM(weightKg: Float, reps: Int, rpe: Float? = null): Float {
        if (weightKg <= 0f) return 0f
        val effectiveReps = if (rpe != null && rpe in 5f..10f) {
            reps.toFloat() + (10f - rpe)
        } else {
            reps.toFloat()
        }
        if (effectiveReps <= 1f) return weightKg
        return weightKg * (1f + effectiveReps / 30f)
    }

    /**
     * Generates standard training zones from 100% down to 70%
     */
    fun getLoadZones(oneRepMaxKg: Float): List<ZoneDetail> {
        val percentages = listOf(
            Triple(100, "1 rep", "Força Máxima Absoluta"),
            Triple(95, "2 - 3 reps", "Força Pesada / Potência"),
            Triple(90, "4 - 5 reps", "Força Pura"),
            Triple(85, "6 - 8 reps", "Força e Hipertrofia"),
            Triple(80, "8 - 10 reps", "Hipertrofia Densa"),
            Triple(75, "10 - 12 reps", "Hipertrofia Padrão"),
            Triple(70, "12 - 15 reps", "Resistência de Força / Pump")
        )

        return percentages.map { (pct, reps, desc) ->
            val weight = (oneRepMaxKg * (pct / 100f) * 2).roundToInt() / 2f // Round to nearest 0.5kg
            ZoneDetail(
                percentage = pct,
                weightKg = weight,
                repsEstimate = reps,
                focusDescription = desc
            )
        }
    }
}
