package com.otakam.app.poi

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.PoiCellEntity
import com.otakam.app.domain.model.PoiCategory
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Ce que le cache garde d'un lieu, et ce qu'il redemande. */
@RunWith(RobolectricTestRunner::class)
class PoiRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(), AppDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.pois()
    private val repository = PoiRepository(dao)

    private val campsite = Poi(
        "abc", "Camping", 45.25, 5.75, PoiCategory.CAMPINGS, imageUrl = "https://x/a.jpg",
        imageCredit = "Jean", producer = "OT Grenoble", updatedOn = "2026-12-21",
    )
    private val cell = PoiCells.of(campsite.lon, campsite.lat)
    private val group = PoiCategory.CAMPINGS.group
    private val unit = PoiUnit(cell, group, PoiSource.DATATOURISME)
    private val job = PoiJob(cell, PoiSource.DATATOURISME, setOf(group))

    @After fun closeDatabase() = database.close()

    @Test fun `credit, producer and date survive the cache`() = runBlocking {
        repository.garder(job, mapOf(group to listOf(campsite)), pinned = false)
        assertEquals(listOf(campsite), repository.lookup(listOf(unit)).fresh[unit])
    }

    @Test fun `a pinned cell reset by the migration is asked again and stays pinned`() = runBlocking {
        repository.garder(job, mapOf(group to listOf(campsite)), pinned = true)
        dao.markCells(listOf(PoiCellEntity(cell.key, group.key, PoiSource.DATATOURISME.key, 0, pinned = true)))
        assertEquals(listOf(campsite), repository.lookup(listOf(unit)).stale[unit])
        repository.garder(job, mapOf(group to listOf(campsite)), pinned = false)
        assertEquals(listOf(campsite), repository.lookup(listOf(unit)).fresh[unit])
        assertTrue(dao.cellMarks(listOf(cell.key)).single().pinned)
        assertEquals(1, dao.countPinned())
    }

    @Test fun `an old pinned cell stays fresh, an old ordinary one does not`() {
        val now = 10 * PoiRepository.TTL_MS
        val mark = PoiCellEntity("c", "g", "dt", fetchedAt = 1, pinned = true)
        assertTrue(PoiRepository.isFresh(mark, now))
        assertFalse(PoiRepository.isFresh(mark.copy(pinned = false), now))
        assertFalse(PoiRepository.isFresh(mark.copy(fetchedAt = 0), now))
    }
}
