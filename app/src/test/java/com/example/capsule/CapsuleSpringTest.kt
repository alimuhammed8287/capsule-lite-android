package com.example.capsule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleSpringTest {
    private fun springAt(refreshRate: Int): CapsuleSpring {
        val spring = CapsuleSpring()
        spring.snapTo(0f)
        spring.retarget(240f)
        repeat(refreshRate * 2) {
            spring.advance(1f / refreshRate, responseSeconds = 0.42f, dampingRatio = 0.84f)
        }
        return spring
    }

    @Test fun analyticMotionIsStableAcrossDisplayRefreshRates() {
        assertEquals(springAt(60).value, springAt(120).value, 0.02f)
    }

    @Test fun retargetingKeepsCurrentPositionAndVelocity() {
        val spring = CapsuleSpring()
        spring.snapTo(0f)
        spring.retarget(100f)
        repeat(8) { spring.advance(1f / 60f, 0.42f, 0.84f) }
        val position = spring.value
        val velocity = spring.velocity

        spring.retarget(0f)

        assertEquals(position, spring.value, 0f)
        assertEquals(velocity, spring.velocity, 0f)
    }

    @Test fun underAndOverDampedMotionRemainFiniteAndSettle() {
        for (damping in listOf(0.45f, 1f, 1.7f)) {
            val spring = CapsuleSpring()
            spring.snapTo(12f)
            spring.retarget(0f)
            repeat(360) { spring.advance(1f / 120f, 0.5f, damping) }
            assertTrue(spring.value.isFinite())
            assertTrue(spring.velocity.isFinite())
            assertTrue(spring.isSettled(0.05f, 0.5f))
        }
    }
}
