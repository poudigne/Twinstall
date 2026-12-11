package io.github.poudigne.twinstall.install

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InstallQueueTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun item(id: String) = QueueItem(id, id.uppercase(), "com.example.$id", "v1", "https://x/$id.apk", 100, "ab")
    private val file get() = File(tmp.root, "install-queue.json")

    @Test
    fun keepsRequestOrderAndIgnoresDuplicates() {
        val queue = InstallQueue(file)
        assertTrue(queue.add(item("gbaduo")))
        assertTrue(queue.add(item("retrods")))
        assertFalse(queue.add(item("gbaduo")))
        assertEquals(listOf("gbaduo", "retrods"), queue.items.value.map { it.appId })
        assertEquals("gbaduo", queue.head?.appId)
    }

    @Test
    fun cancellingAQueuedItemKeepsTheOthers() {
        val queue = InstallQueue(file)
        listOf("a", "b", "c").forEach { queue.add(item(it)) }
        assertTrue(queue.remove("b"))
        assertFalse(queue.remove("b"))
        assertEquals(listOf("a", "c"), queue.items.value.map { it.appId })
        assertFalse("b" in queue)
    }

    @Test
    fun survivesANewInstance() {
        InstallQueue(file).apply {
            add(item("a"))
            add(item("b"))
            remove("a")
        }
        val reloaded = InstallQueue(file)
        assertEquals(listOf(item("b")), reloaded.items.value)
    }

    @Test
    fun aDamagedFileGivesAnEmptyQueue() {
        file.writeText("{not json")
        val queue = InstallQueue(file)
        assertNull(queue.head)
        queue.add(item("a"))
        assertEquals(listOf(item("a")), InstallQueue(file).items.value)
    }
}
