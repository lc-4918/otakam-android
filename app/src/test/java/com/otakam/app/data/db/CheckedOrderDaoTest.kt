package com.otakam.app.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Le rang de cochage le plus haut se lit sur les fonds et les composites ensemble (cf. ProviderEntity.checkedOrder). */
@RunWith(RobolectricTestRunner::class)
class CheckedOrderDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(), AppDatabase::class.java,
    ).allowMainThreadQueries().build()

    @After fun closeDatabase() = database.close()

    @Test fun `sans carte, il n'y a pas de rang`() = runTest {
        assertNull(database.providers().maxCheckedOrder())
    }

    @Test fun `le plus haut rang vient des fonds ou des composites`() = runTest {
        database.providers().upsert(ProviderEntity("osm", "OpenStreetMap", "Monde", "XYZ", "https://osm", checkedOrder = 4))
        assertEquals(4, database.providers().maxCheckedOrder())
        database.composites().upsert(CompositeEntity(id = 1, name = "Hybride", backgroundProviderId = "osm",
            foregroundProviderId = "af3v", checkedOrder = 9))
        assertEquals(9, database.providers().maxCheckedOrder())
    }

    @Test fun `le glisser reecrit le rang d'un fond et d'un composite`() = runTest {
        database.providers().upsert(ProviderEntity("osm", "OpenStreetMap", "Monde", "XYZ", "https://osm"))
        database.composites().upsert(CompositeEntity(id = 1, name = "Hybride", backgroundProviderId = "osm",
            foregroundProviderId = "af3v"))
        database.providers().setCheckedOrder("osm", 2)
        database.composites().setCheckedOrder(1, 1)
        assertEquals(2, database.providers().byId("osm")?.checkedOrder)
        assertEquals(1, database.composites().byId(1)?.checkedOrder)
    }
}
