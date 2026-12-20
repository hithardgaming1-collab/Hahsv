package com.example.nova

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CleanupRulesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val minute = 60_000L
    private val hour = 60 * minute
    private val now = 1_800_000_000_000L

    /** Makes a file of [size] bytes that was last written [ageMs] ago. */
    private fun file(parent: File, name: String, size: Int, ageMs: Long): File {
        val f = File(parent, name)
        f.writeBytes(ByteArray(size))
        assertTrue(f.setLastModified(now - ageMs))
        return f
    }

    // ---- when to run

    @Test
    fun neverRunBeforeMeansDue() {
        assertTrue(CleanupRules.isDue(0L, now, 6 * hour))
    }

    @Test
    fun automaticRunsAreSpacedOut() {
        assertFalse(CleanupRules.isDue(now - hour, now, 6 * hour))
        assertFalse(CleanupRules.isDue(now - 6 * hour + 1, now, 6 * hour))
        assertTrue(CleanupRules.isDue(now - 6 * hour, now, 6 * hour))
        assertTrue(CleanupRules.isDue(now - 7 * hour, now, 6 * hour))
    }

    @Test
    fun aClockThatMovedBackwardsStillRuns() {
        assertTrue(CleanupRules.isDue(now + hour, now, 6 * hour))
    }

    // ---- reminders

    @Test
    fun reminderOverdueByMoreThanTheGraceIsStale() {
        assertTrue(CleanupRules.isStaleReminder(now - 25 * hour, now, 24 * hour))
        assertTrue(CleanupRules.isStaleReminder(now - 24 * hour - 1, now, 24 * hour))
    }

    @Test
    fun recentlyDueAndUpcomingRemindersAreKept() {
        assertFalse(CleanupRules.isStaleReminder(now - 24 * hour, now, 24 * hour)) // exactly at the limit
        assertFalse(CleanupRules.isStaleReminder(now - 2 * hour, now, 24 * hour))
        assertFalse(CleanupRules.isStaleReminder(now, now, 24 * hour))
        assertFalse(CleanupRules.isStaleReminder(now + 3 * hour, now, 24 * hour))
    }

    // ---- files

    @Test
    fun aFileBeingWrittenRightNowIsNeverDeleted() {
        val zip = file(tmp.root, "model.zip", 100, 10_000L)
        assertEquals(-1L, CleanupRules.deleteIfIdle(zip, now, 15 * minute))
        assertTrue(zip.exists())
    }

    @Test
    fun anIdleFileIsDeletedAndItsSizeReported() {
        val zip = file(tmp.root, "model.zip", 1234, 20 * minute)
        assertEquals(1234L, CleanupRules.deleteIfIdle(zip, now, 15 * minute))
        assertFalse(zip.exists())
    }

    @Test
    fun missingFilesAndFoldersAreLeftAlone() {
        assertEquals(-1L, CleanupRules.deleteIfIdle(File(tmp.root, "nope.zip"), now, 0L))
        val dir = tmp.newFolder("vosk-model")
        dir.setLastModified(now - 99 * hour)
        assertEquals(-1L, CleanupRules.deleteIfIdle(dir, now, 0L))
        assertTrue(dir.exists())
    }

    @Test
    fun aFileDatedInTheFutureIsKept() {
        val f = file(tmp.root, "odd.zip", 10, -5 * hour) // the clock was set back after it was written
        assertEquals(-1L, CleanupRules.deleteIfIdle(f, now, 15 * minute))
        assertTrue(f.exists())
    }

    @Test
    fun tallyCountsFilesInsideNestedFolders() {
        val shield = tmp.newFolder("shield")
        file(shield, "a.apk", 100, hour)
        val sub = File(shield, "sub")
        assertTrue(sub.mkdirs())
        file(sub, "b.apk", 50, hour)
        file(sub, "c.apk", 25, hour)
        val t = CleanupRules.tally(shield)
        assertEquals(3, t.files)
        assertEquals(175L, t.bytes)
    }

    @Test
    fun tallyOfNothingIsZero() {
        val t = CleanupRules.tally(File(tmp.root, "missing"))
        assertEquals(0, t.files)
        assertEquals(0L, t.bytes)
    }

    // ---- wording

    @Test
    fun sizesReadNaturally() {
        assertEquals("512 bytes", CleanupRules.size(512))
        assertEquals("40 KB", CleanupRules.size(40 * 1024L))
        assertEquals("38.1 MB", CleanupRules.size(40_000_000L))
        assertEquals("1.5 GB", CleanupRules.size(1_610_612_736L))
    }

    @Test
    fun reportSaysSoWhenThereWasNothingToDo() {
        val r = TidyReport(0, 0L, 0)
        assertTrue(r.nothing)
        assertEquals("Nothing to tidy up. Nova isn't holding any leftovers.", r.summary())
    }

    @Test
    fun reportListsWhatWasRemoved() {
        assertEquals("Done: removed 1 leftover file (38.1 MB).", TidyReport(1, 40_000_000L, 0).summary())
        assertEquals("Done: cleared 2 overdue reminders.", TidyReport(0, 0L, 2).summary())
        assertEquals(
            "Done: removed 3 leftover files (2.0 MB) and cleared 1 overdue reminder.",
            TidyReport(3, 2_097_152L, 1).summary()
        )
    }
}
