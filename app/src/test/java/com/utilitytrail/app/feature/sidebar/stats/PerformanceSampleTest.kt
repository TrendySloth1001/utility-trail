package com.utilitytrail.app.feature.sidebar.stats

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PerformanceSampleTest {
    @Test
    fun `averages cores of different speeds`() {
        assertThat(averageCpuSpeed(listOf(500L to 1000L, 3000L to 3000L))).isEqualTo(0.75f)
    }

    @Test
    fun `cpu speed is unknown when no core reports it`() {
        assertThat(averageCpuSpeed(emptyList())).isNull()
        assertThat(averageCpuSpeed(listOf(500L to 0L))).isNull()
    }

    @Test
    fun `heat level follows headroom`() {
        assertThat(HeatLevel.fromHeadroom(0.4f)).isEqualTo(HeatLevel.Cool)
        assertThat(HeatLevel.fromHeadroom(0.8f)).isEqualTo(HeatLevel.Warm)
        assertThat(HeatLevel.fromHeadroom(1.1f)).isEqualTo(HeatLevel.Hot)
    }

    @Test
    fun `heat level is unknown when unsupported`() {
        assertThat(HeatLevel.fromHeadroom(Float.NaN)).isNull()
    }
}
