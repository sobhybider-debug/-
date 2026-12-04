package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.DifficultyLevel
import com.example.model.QuestionCategory
import com.example.model.QuestionType
import com.example.model.QuizQuestion

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val difficultyId: String,
    val typeId: String,
    val promptAr: String,
    val promptEn: String,
    val optionsJoined: String, // delimited by |||
    val correctIndex: Int,
    val acceptedTextJoined: String, // delimited by |||
    val explanationAr: String,
    val imageUrl: String?
) {
    fun toDomain(): QuizQuestion = QuizQuestion(
        id = id,
        category = QuestionCategory.fromId(categoryId),
        difficulty = DifficultyLevel.fromId(difficultyId),
        type = QuestionType.fromId(typeId),
        promptAr = promptAr,
        promptEn = promptEn,
        optionsAr = if (optionsJoined.isBlank()) emptyList() else optionsJoined.split("|||"),
        correctIndex = correctIndex,
        acceptedTextAnswers = if (acceptedTextJoined.isBlank()) emptyList() else acceptedTextJoined.split("|||"),
        explanationAr = explanationAr,
        imageUrl = imageUrl
    )

    companion object {
        fun fromDomain(q: QuizQuestion): QuestionEntity = QuestionEntity(
            id = q.id,
            categoryId = q.category.id,
            difficultyId = q.difficulty.id,
            typeId = q.type.id,
            promptAr = q.promptAr,
            promptEn = q.promptEn,
            optionsJoined = q.optionsAr.joinToString("|||"),
            correctIndex = q.correctIndex,
            acceptedTextJoined = q.acceptedTextAnswers.joinToString("|||"),
            explanationAr = q.explanationAr,
            imageUrl = q.imageUrl
        )
    }
}

@Entity(tableName = "local_matches")
data class LocalMatchEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
    val modeId: String,
    val score: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val maxStreak: Int,
    val won: Boolean,
    val xpEarned: Int,
    val syncedToCloud: Boolean,
    val timestampMillis: Long = System.currentTimeMillis()
)
