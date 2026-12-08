package com.example.capsule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CapsuleActivitySchedulerTest {
    private fun snapshot(
        active: Set<CapsuleActivityKind>,
        queued: Int = 0,
        focus: String? = null,
        priority: List<String> = listOf("media", "navigation", "charging", "live", "notifications")
    ) = CapsuleActivitySnapshot(
        events = CapsuleActivityKind.entries.map { kind ->
            CapsuleActivityEvent(kind, kind in active, persistent = kind != CapsuleActivityKind.NOTIFICATION)
        },
        priorityOrder = priority,
        queuedNotificationCount = queued,
        notificationFocusedByUser = false,
        userFocusedActivity = focus
    )

    @Test fun simultaneousActivitiesKeepOnePrimaryAndOneSecondary() {
        val result = CapsuleActivityScheduler.schedule(snapshot(
            setOf(CapsuleActivityKind.MEDIA, CapsuleActivityKind.NAVIGATION, CapsuleActivityKind.CHARGING),
            queued = 3
        ))

        assertEquals(CapsuleActivityKind.MEDIA, result.primary)
        assertEquals(CapsuleActivityKind.NAVIGATION, result.secondary)
        assertEquals(CapsuleActivityKind.MEDIA, result.notificationCompanion)
        assertEquals(NotificationPlacement.COMPANION, result.notificationPlacement)
    }

    @Test fun callAndStopwatchRemainExclusiveAndNotificationsStayAsBadge() {
        val result = CapsuleActivityScheduler.schedule(snapshot(
            setOf(CapsuleActivityKind.CALL, CapsuleActivityKind.MEDIA, CapsuleActivityKind.CHARGING),
            queued = 2
        ))

        assertEquals(CapsuleActivityKind.CALL, result.primary)
        assertNull(result.secondary)
        assertNull(result.notificationCompanion)
        assertEquals(NotificationPlacement.BADGE, result.notificationPlacement)
    }

    @Test fun tappingSecondaryPromotesItAndKeepsPreviousPrimaryResumable() {
        val result = CapsuleActivityScheduler.schedule(snapshot(
            setOf(CapsuleActivityKind.MEDIA, CapsuleActivityKind.NAVIGATION),
            focus = "navigation"
        ))

        assertEquals(CapsuleActivityKind.NAVIGATION, result.primary)
        assertEquals(CapsuleActivityKind.MEDIA, result.secondary)
        assertEquals(listOf(CapsuleActivityKind.MEDIA), result.resumableActivities)
    }

    @Test fun notificationOnlyDoesNotInventASecondaryActivity() {
        val result = CapsuleActivityScheduler.schedule(snapshot(
            setOf(CapsuleActivityKind.NOTIFICATION), queued = 1
        ))

        assertEquals(CapsuleActivityKind.NOTIFICATION, result.primary)
        assertNull(result.secondary)
        assertEquals(NotificationPlacement.FOREGROUND, result.notificationPlacement)
    }

    @Test fun queuedNotificationBecomesForegroundWhenNoActivityIsActive() {
        val result = CapsuleActivityScheduler.schedule(snapshot(emptySet(), queued = 3))

        assertEquals(CapsuleActivityKind.NOTIFICATION, result.primary)
        assertNull(result.secondary)
        assertEquals(NotificationPlacement.FOREGROUND, result.notificationPlacement)
    }

    @Test fun anIdleQueueDoesNotReplaceMediaNavigationOrCharging() {
        for (activity in listOf(CapsuleActivityKind.MEDIA, CapsuleActivityKind.NAVIGATION, CapsuleActivityKind.CHARGING)) {
            val result = CapsuleActivityScheduler.schedule(snapshot(setOf(activity), queued = 2))
            assertEquals(activity, result.primary)
            assertEquals(activity, result.notificationCompanion)
            assertEquals(NotificationPlacement.COMPANION, result.notificationPlacement)
        }
    }

    @Test fun notificationsStayInTheirOwnPillWhenMapsAndChargingAreActive() {
        val result = CapsuleActivityScheduler.schedule(snapshot(
            setOf(CapsuleActivityKind.NAVIGATION, CapsuleActivityKind.CHARGING),
            queued = 2,
            priority = listOf("live", "notifications", "media", "navigation", "charging")
        ))

        assertEquals(CapsuleActivityKind.NAVIGATION, result.primary)
        assertEquals(CapsuleActivityKind.CHARGING, result.secondary)
        assertEquals(CapsuleActivityKind.NAVIGATION, result.notificationCompanion)
        assertEquals(NotificationPlacement.COMPANION, result.notificationPlacement)
    }
}
