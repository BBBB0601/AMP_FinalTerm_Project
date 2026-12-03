package com.example.myapplication

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.FurnitureDao
import com.example.myapplication.model.FurnitureEntity
import com.example.myapplication.model.RoomDao
import com.example.myapplication.model.RoomEntity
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
    private lateinit var roomDao: RoomDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.furnitureDao()
        roomDao = database.roomDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertUpdateDeleteFlow_andMultiRoomSeparation_workCorrectly() = runBlocking {
        val studioId = roomDao.insertRoom(RoomEntity(name = "내 원룸", widthCm = 350f, depthCm = 350f)).toInt()
        val bedroomId = roomDao.insertRoom(RoomEntity(name = "안방", widthCm = 420f, depthCm = 380f)).toInt()

        dao.insertFurniture(
            FurnitureEntity(
                name = "원목 책상",
                widthCm = 120f,
                depthCm = 60f,
                heightCm = 75f,
                xOffsetDp = 20f,
                yOffsetDp = 30f,
                isNew = true,
                roomId = studioId
            )
        )
        dao.insertFurniture(
            FurnitureEntity(
                name = "침대",
                widthCm = 110f,
                depthCm = 200f,
                heightCm = 45f,
                xOffsetDp = 40f,
                yOffsetDp = 40f,
                isNew = false,
                roomId = bedroomId
            )
        )

        val studioItems = dao.getFurnitureByRoom(studioId).first()
        val bedroomItems = dao.getFurnitureByRoom(bedroomId).first()
        assertEquals(1, studioItems.size)
        assertEquals(1, bedroomItems.size)

        val saved = studioItems.first()
        assertEquals("원목 책상", saved.name)
        assertTrue(saved.isNew)

        dao.updatePosition(saved.id, 88f, 99f)
        dao.updateFurniture(saved.copy(xOffsetDp = 88f, yOffsetDp = 99f, isNew = false, rotationDeg = 90))
        val updated = dao.getFurnitureByRoomOnce(studioId).first()
        assertEquals(88f, updated.xOffsetDp, 0.01f)
        assertEquals(99f, updated.yOffsetDp, 0.01f)
        assertEquals(90, updated.rotationDeg)
        assertFalse(updated.isNew)

        dao.deleteFurniture(updated)
        assertTrue(dao.getFurnitureByRoomOnce(studioId).isEmpty())
        assertEquals(1, dao.getFurnitureByRoomOnce(bedroomId).size)
    }
}
