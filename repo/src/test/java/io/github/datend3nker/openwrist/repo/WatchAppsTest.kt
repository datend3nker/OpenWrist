package io.github.datend3nker.openwrist.repo

import io.mockk.every
import io.mockk.mockk
import org.fdroid.database.AppListItem
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchAppsTest {
    @Test
    fun `takes the watch build from another repository when the preferred one has only phone builds`() {
        val phoneOnFdroid = item(repoId = 1, packageName = "tech.mmarca.openwatch", isCompatible = false)
        val watchOnOwnRepo = item(repoId = 3, packageName = "tech.mmarca.openwatch", isCompatible = true)

        val apps = oneWatchAppEach(listOf(listOf(phoneOnFdroid), listOf(watchOnOwnRepo)))

        assertEquals(listOf(watchOnOwnRepo), apps)
    }

    @Test
    fun `prefers the repository with the higher weight when both have a watch build`() {
        val first = item(repoId = 1, packageName = "app", isCompatible = true)
        val second = item(repoId = 3, packageName = "app", isCompatible = true)

        val apps = oneWatchAppEach(listOf(listOf(first), listOf(second)))

        assertEquals(listOf(first), apps)
    }

    @Test
    fun `leaves out apps without a watch build and lists the most recently updated first`() {
        val older = item(repoId = 1, packageName = "older", isCompatible = true, lastUpdated = 1)
        val phoneOnly = item(repoId = 1, packageName = "phone", isCompatible = false, lastUpdated = 3)
        val newer = item(repoId = 3, packageName = "newer", isCompatible = true, lastUpdated = 2)

        val apps = oneWatchAppEach(listOf(listOf(older, phoneOnly), listOf(newer)))

        assertEquals(listOf(newer, older), apps)
    }

    private fun item(
        repoId: Long,
        packageName: String,
        isCompatible: Boolean,
        lastUpdated: Long = 0,
    ): AppListItem =
        mockk {
            every { this@mockk.repoId } returns repoId
            every { this@mockk.packageName } returns packageName
            every { this@mockk.isCompatible } returns isCompatible
            every { this@mockk.lastUpdated } returns lastUpdated
        }
}
