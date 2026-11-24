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
}
