package com.example.myapplication.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FurnitureDao {
    // 모든 가구 목록 조회 (최신순 정렬, Flow로 실시간 업데이트 감지)
    @Query("SELECT * FROM furniture_table ORDER BY createdAt DESC")
    fun getAllFurniture(): Flow<List<FurnitureEntity>>

    // 특정 방의 가구 목록 조회
    @Query("SELECT * FROM furniture_table WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun getFurnitureByRoom(roomId: Int): Flow<List<FurnitureEntity>>

    // 특정 방의 가구 목록 1회성 조회
    @Query("SELECT * FROM furniture_table WHERE roomId = :roomId ORDER BY createdAt DESC")
    suspend fun getFurnitureByRoomOnce(roomId: Int): List<FurnitureEntity>

    // 1회성 목록 조회 (배치 위치 계산 및 테스트용)
    @Query("SELECT * FROM furniture_table ORDER BY createdAt DESC")
    suspend fun getAllFurnitureOnce(): List<FurnitureEntity>

    // 가구 데이터 추가
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFurniture(furniture: FurnitureEntity)

    // 가구 메타데이터/배치 위치 수정
    @Update
    suspend fun updateFurniture(furniture: FurnitureEntity)

    // 특정 가구 좌표 업데이트
    @Query("UPDATE furniture_table SET xOffsetDp = :xOffsetDp, yOffsetDp = :yOffsetDp WHERE id = :id")
    suspend fun updatePosition(id: Int, xOffsetDp: Float, yOffsetDp: Float)

    // 특정 가구 삭제
    @Delete
    suspend fun deleteFurniture(furniture: FurnitureEntity)

    // 특정 방 가구 전체 삭제
    @Query("DELETE FROM furniture_table WHERE roomId = :roomId")
    suspend fun deleteByRoom(roomId: Int)

    // 전체 가구 데이터 삭제 (초기화용)
    @Query("DELETE FROM furniture_table")
    suspend fun deleteAll()
}
