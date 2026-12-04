package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionCount(): Int

    @Query("SELECT * FROM questions")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE categoryId IN (:categoryIds) AND difficultyId IN (:difficultyIds)")
    suspend fun getFilteredQuestions(
        categoryIds: List<String>,
        difficultyIds: List<String>
    ): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuestionEntity>)
}

@Dao
interface LocalMatchDao {
    @Query("SELECT * FROM local_matches ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecentMatches(): Flow<List<LocalMatchEntity>>

    @Query("SELECT * FROM local_matches WHERE syncedToCloud = 0")
    suspend fun getUnsyncedMatches(): List<LocalMatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: LocalMatchEntity): Long

    @Query("UPDATE local_matches SET syncedToCloud = 1 WHERE localId IN (:ids)")
    suspend fun markSynced(ids: List<Long>)
}
