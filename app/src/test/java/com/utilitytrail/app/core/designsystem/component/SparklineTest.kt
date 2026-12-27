package com.utilitytrail.app.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SparklineTest {
    private val size = Size(width = 102f, height = 12f)

    @Test
    fun `newest value sits at the right edge`() {
        assertThat(sparklinePoints(listOf(0f, 1f), capacity = 11, size = size, inset = 1f))
            .containsExactly(Offset(91f, 11f), Offset(101f, 1f))
            .inOrder()
    }

    @Test
    fun `drops values that no longer fit`() {
        val points = sparklinePoints(List(20) { 0.5f }, capacity = 11, size = size, inset = 1f)

        assertThat(points).hasSize(11)
        assertThat(points.first().x).isEqualTo(1f)
    }

    @Test
    fun `stays inside when a value is out of range`() {
        val points = sparklinePoints(listOf(-3f, 4f), capacity = 11, size = size, inset = 1f)

        assertThat(points.map { it.y }).containsExactly(11f, 1f).inOrder()
    }

    @Test
    fun `draws nothing without values`() {
        assertThat(sparklinePoints(emptyList(), capacity = 11, size = size, inset = 1f)).isEmpty()
    }
}
