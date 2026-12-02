package com.example.myapplication

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.FurnitureDao
import com.example.myapplication.model.FurnitureEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FurnitureDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: FurnitureDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.furnitureDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertUpdateDeleteFlow_worksCorrectly() = runBlocking {
        val item = FurnitureEntity(
            name = "원목 책상",
            widthCm = 120f,
            depthCm = 60f,
            heightCm = 75f,
            xOffsetDp = 20f,
            yOffsetDp = 30f,
            isNew = true
        )
        dao.insertFurniture(item)

        val inserted = dao.getAllFurniture().first()
        assertEquals(1, inserted.size)
        val saved = inserted.first()
        assertEquals("원목 책상", saved.name)
        assertTrue(saved.isNew)

        dao.updatePosition(saved.id, 88f, 99f)
        dao.updateFurniture(saved.copy(xOffsetDp = 88f, yOffsetDp = 99f, isNew = false))
        val updated = dao.getAllFurnitureOnce().first()
        assertEquals(88f, updated.xOffsetDp, 0.01f)
        assertEquals(99f, updated.yOffsetDp, 0.01f)
        assertFalse(updated.isNew)

        dao.deleteFurniture(updated)
        assertTrue(dao.getAllFurnitureOnce().isEmpty())
    }
}
