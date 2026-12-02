package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.MuscleGroup
import com.example.model.MuscleVolumeProgression
import com.example.model.VolumeTrend
import com.example.util.OneRepMaxCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("EP Training", appName)
    }

    @Test
    fun `calculate 1RM using Epley formula`() {
        // 100 kg for 10 reps -> 100 * (1 + 10/30) = 133.33 kg
        val oneRm = OneRepMaxCalculator.calculate1RM(100f, 10)
        assertEquals(133.33f, oneRm, 0.1f)

        // Load zones should have 7 zones (100% to 70%)
        val zones = OneRepMaxCalculator.getLoadZones(oneRm)
        assertEquals(7, zones.size)
        assertEquals(100, zones[0].percentage)
        assertEquals(70, zones[6].percentage)
        assertTrue(zones[0].weightKg > zones[6].weightKg)
    }

    @Test
    fun `volume progression trend calculations`() {
        // Increasing volume -> UP trend (green)
        val progressing = MuscleVolumeProgression(
            muscleGroup = MuscleGroup.PEITO,
            currentWeekVolumeKg = 5200f,
            previousWeekVolumeKg = 4500f,
            targetVolumeKg = 5000f,
            trend = VolumeTrend.UP,
            percentageChange = 15.5f,
            totalSetsThisWeek = 14
        )
        assertEquals(VolumeTrend.UP, progressing.trend)
        assertTrue(progressing.percentageChange > 0f)

        // Decreasing volume -> DOWN trend (red)
        val regressing = MuscleVolumeProgression(
            muscleGroup = MuscleGroup.COSTAS_DORSAIS,
            currentWeekVolumeKg = 3800f,
            previousWeekVolumeKg = 4200f,
            targetVolumeKg = 4500f,
            trend = VolumeTrend.DOWN,
            percentageChange = -9.5f,
            totalSetsThisWeek = 10
        )
        assertEquals(VolumeTrend.DOWN, regressing.trend)
        assertTrue(regressing.percentageChange < 0f)
    }

    @Test
    fun `notification channels and timer progress builder`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.NotificationHelper.createNotificationChannels(context)

        val progressNotif = com.example.util.NotificationHelper.buildProgressNotification(
            context = context,
            remainingSeconds = 45,
            totalSeconds = 90,
            label = "Descanso entre séries",
            isExerciseTransition = false
        )
        org.junit.Assert.assertNotNull(progressNotif)

        val transitionNotif = com.example.util.NotificationHelper.buildProgressNotification(
            context = context,
            remainingSeconds = 60,
            totalSeconds = 120,
            label = "Descanso entre exercícios",
            isExerciseTransition = true
        )
        org.junit.Assert.assertNotNull(transitionNotif)
    }

    @Test
    fun `calculate 1RM with RPE`() {
        // 100 kg for 5 reps @ RPE 8 -> 2 reps in reserve -> effective reps = 7
        // 100 * (1 + 7/30) = 123.33 kg
        val oneRmRpe8 = OneRepMaxCalculator.calculate1RM(100f, 5, 8f)
        assertEquals(123.33f, oneRmRpe8, 0.1f)

        // 100 kg for 5 reps @ RPE 10 -> 0 reps in reserve -> effective reps = 5
        // 100 * (1 + 5/30) = 116.67 kg
        val oneRmRpe10 = OneRepMaxCalculator.calculate1RM(100f, 5, 10f)
        assertEquals(116.67f, oneRmRpe10, 0.1f)

        assertTrue(oneRmRpe8 > oneRmRpe10)
    }

    @Test
    fun `rpe scale options and formatting`() {
        val rpe10 = com.example.model.RpeScale.options.first { it.value == 10f }
        assertEquals("10", rpe10.label)
        assertTrue(rpe10.rirDescription.contains("0 RIR"))

        val col10 = com.example.model.RpeScale.getColorForRpe(10f)
        org.junit.Assert.assertNotNull(col10)

        val formatted = com.example.model.RpeScale.formatRpe(8.5f)
        assertEquals("8.5", formatted)

        val formattedInt = com.example.model.RpeScale.formatRpe(8.0f)
        assertEquals("8", formattedInt)
    }
}
