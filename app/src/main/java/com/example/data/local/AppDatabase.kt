package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [QuestionEntity::class, LocalMatchEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun localMatchDao(): LocalMatchDao

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            val dao = questionDao()
            val allSeed = QuestionBankSeedPart1.questions + QuestionBankSeedPart2.questions
            if (dao.getQuestionCount() < allSeed.size) {
                dao.insertAll(allSeed.map { QuestionEntity.fromDomain(it) })
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "iq_challenge_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
