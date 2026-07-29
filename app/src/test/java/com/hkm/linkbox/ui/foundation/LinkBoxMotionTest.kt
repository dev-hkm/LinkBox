package com.hkm.linkbox.ui.foundation

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.ui.unit.IntOffset
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LinkBoxMotionTest {
    @Test
    fun normalMotionIsShortAndSpatiallyBounded() {
        val motion = LinkBoxMotion(reduced = false)
        val placement: FiniteAnimationSpec<IntOffset>? = motion.placementSpec()

        assertThat(motion.routeMillis).isAtMost(200)
        assertThat(motion.forwardOffset(320)).isEqualTo(20)
        assertThat(motion.backOffset(320)).isEqualTo(-20)
        assertThat(placement).isNotNull()
    }

    @Test
    fun reducedMotionHasNoDurationOffsetOrPlacementAnimation() {
        val motion = LinkBoxMotion(reduced = true)
        val placement: FiniteAnimationSpec<IntOffset>? = motion.placementSpec()

        assertThat(motion.routeMillis).isEqualTo(0)
        assertThat(motion.forwardOffset(320)).isEqualTo(0)
        assertThat(motion.backOffset(320)).isEqualTo(0)
        assertThat(placement).isNull()
    }
}
