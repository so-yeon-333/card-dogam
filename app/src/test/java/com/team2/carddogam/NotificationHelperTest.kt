package com.team2.carddogam

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NotificationHelperTest {

    @Test
    fun lengthPrefixedKeys_preventDelimiterCollisions() {
        // Verify that (userId = "user_a", taskId = "task") and (userId = "user", taskId = "a_task")
        // do not produce the same storage key despite shared characters and underscores.
        val key1 = NotificationHelper.getStorageKey("user_a", "task")
        val key2 = NotificationHelper.getStorageKey("user", "a_task")

        assertEquals("u_6_user_a_t_4_task", key1)
        assertEquals("u_4_user_t_6_a_task", key2)
        assertNotEquals(key1, key2)
    }

    @Test
    fun userAndTaskSeparation_areDistinct() {
        val keyA1 = NotificationHelper.getStorageKey("userA", "task1")
        val keyA2 = NotificationHelper.getStorageKey("userA", "task2")
        val keyB1 = NotificationHelper.getStorageKey("userB", "task1")

        assertNotEquals(keyA1, keyA2)
        assertNotEquals(keyA1, keyB1)
        assertNotEquals(keyA2, keyB1)
    }

    @Test
    fun notificationResult_entriesExist() {
        val results = NotificationResult.entries
        assertEquals(6, results.size)
        assertEquals(NotificationResult.SUCCESS, NotificationResult.valueOf("SUCCESS"))
        assertEquals(NotificationResult.DUPLICATE, NotificationResult.valueOf("DUPLICATE"))
        assertEquals(NotificationResult.PERMISSION_DENIED, NotificationResult.valueOf("PERMISSION_DENIED"))
        assertEquals(NotificationResult.NOTIFICATIONS_DISABLED, NotificationResult.valueOf("NOTIFICATIONS_DISABLED"))
        assertEquals(NotificationResult.INVALID_INPUT, NotificationResult.valueOf("INVALID_INPUT"))
        assertEquals(NotificationResult.DISPATCH_FAILED, NotificationResult.valueOf("DISPATCH_FAILED"))
    }

    @Test
    fun concurrentKeyGeneration_isSafe() = runBlocking {
        val deferreds = (1..50).map { i ->
            async {
                NotificationHelper.getStorageKey("user$i", "task$i")
            }
        }
        val keys = deferreds.awaitAll()
        assertEquals(50, keys.distinct().size)
    }

    @Test
    fun pendingIntentUriString_uniquenessAndEncoding() {
        val userId1 = "user_1"
        val pendingId1 = "pending_abc"
        val userId2 = "user_2"
        val pendingId2 = "pending_abc"

        val uriString1 = NotificationHelper.getPendingReviewUriString(userId1, pendingId1)
        val uriString2 = NotificationHelper.getPendingReviewUriString(userId2, pendingId2)
        val uriString3 = NotificationHelper.getPendingReviewUriString(userId1, "pending_xyz")

        assertNotEquals(uriString1, uriString2)
        assertNotEquals(uriString1, uriString3)
        assertEquals("carddogam://pending/user_1/pending_abc", uriString1)

        // Test special characters encoding
        val specialUser = "user/with space#1"
        val specialTask = "task?id=99&val=1"
        val encodedUri = NotificationHelper.getPendingReviewUriString(specialUser, specialTask)
        assertEquals("carddogam://pending/user%2Fwith%20space%231/task%3Fid%3D99%26val%3D1", encodedUri)

        // Test identical hashCode strings ("FB" and "Ea" have same hashCode in Java)
        assertEquals("FB".hashCode(), "Ea".hashCode())
        val hashCollidingUri1 = NotificationHelper.getPendingReviewUriString("FB", "task")
        val hashCollidingUri2 = NotificationHelper.getPendingReviewUriString("Ea", "task")
        assertNotEquals(hashCollidingUri1, hashCollidingUri2)
    }
}
