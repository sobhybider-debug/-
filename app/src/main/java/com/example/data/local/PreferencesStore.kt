package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "iq_challenge_prefs")

data class LocalAppPreferences(
    val isDarkTheme: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val languageCode: String = "ar",
    val guestUsername: String = "متحدي ذكي",
    val guestAvatarId: String = "avatar_brain",
    val guestCountry: String = "EG",
    val localXp: Long = 0L,
    val localTotalPoints: Long = 0L,
    val localWins: Long = 0L,
    val localLosses: Long = 0L,
    val localMatchesPlayed: Long = 0L,
    val localCorrectAnswers: Long = 0L,
    val localTotalAnswers: Long = 0L,
    val localBestStreak: Long = 0L,
    val dailyStreak: Int = 1,
    val lastLoginDay: String = "",
    val lastQotdDay: String = "",
    val unlockedBadges: Set<String> = emptySet(),
    val dailyScienceAnswered: Int = 0,
    val dailyLogicSolved: Int = 0,
    val dailyPointsEarned: Int = 0,
    val dailyMatchesPlayed: Int = 0,
    val dailyBestStreak: Int = 0,
    val claimedChallenges: Set<String> = emptySet(),
    val challengeDay: String = ""
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val GUEST_USERNAME = stringPreferencesKey("guest_username")
        val GUEST_AVATAR = stringPreferencesKey("guest_avatar")
        val GUEST_COUNTRY = stringPreferencesKey("guest_country")
        val LOCAL_XP = longPreferencesKey("local_xp")
        val LOCAL_POINTS = longPreferencesKey("local_points")
        val LOCAL_WINS = longPreferencesKey("local_wins")
        val LOCAL_LOSSES = longPreferencesKey("local_losses")
        val LOCAL_MATCHES = longPreferencesKey("local_matches")
        val LOCAL_CORRECT = longPreferencesKey("local_correct")
        val LOCAL_TOTAL_ANS = longPreferencesKey("local_total_ans")
        val LOCAL_BEST_STREAK = longPreferencesKey("local_best_streak")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val LAST_LOGIN_DAY = stringPreferencesKey("last_login_day")
        val LAST_QOTD_DAY = stringPreferencesKey("last_qotd_day")
        val UNLOCKED_BADGES = stringSetPreferencesKey("unlocked_badges")
        val DAILY_SCIENCE = intPreferencesKey("daily_science")
        val DAILY_LOGIC = intPreferencesKey("daily_logic")
        val DAILY_POINTS = intPreferencesKey("daily_points")
        val DAILY_MATCHES = intPreferencesKey("daily_matches")
        val DAILY_STREAK_CH = intPreferencesKey("daily_streak_ch")
        val CLAIMED_CHALLENGES = stringSetPreferencesKey("claimed_challenges")
        val CHALLENGE_DAY = stringPreferencesKey("challenge_day")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.dataStore.data.map { prefs ->
        LocalAppPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            guestUsername = prefs[Keys.GUEST_USERNAME] ?: "متحدي ذكي",
            guestAvatarId = prefs[Keys.GUEST_AVATAR] ?: "avatar_brain",
            guestCountry = prefs[Keys.GUEST_COUNTRY] ?: "EG",
            localXp = prefs[Keys.LOCAL_XP] ?: 0L,
            localTotalPoints = prefs[Keys.LOCAL_POINTS] ?: 0L,
            localWins = prefs[Keys.LOCAL_WINS] ?: 0L,
            localLosses = prefs[Keys.LOCAL_LOSSES] ?: 0L,
            localMatchesPlayed = prefs[Keys.LOCAL_MATCHES] ?: 0L,
            localCorrectAnswers = prefs[Keys.LOCAL_CORRECT] ?: 0L,
            localTotalAnswers = prefs[Keys.LOCAL_TOTAL_ANS] ?: 0L,
            localBestStreak = prefs[Keys.LOCAL_BEST_STREAK] ?: 0L,
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 1,
            lastLoginDay = prefs[Keys.LAST_LOGIN_DAY] ?: "",
            lastQotdDay = prefs[Keys.LAST_QOTD_DAY] ?: "",
            unlockedBadges = prefs[Keys.UNLOCKED_BADGES] ?: emptySet(),
            dailyScienceAnswered = prefs[Keys.DAILY_SCIENCE] ?: 0,
            dailyLogicSolved = prefs[Keys.DAILY_LOGIC] ?: 0,
            dailyPointsEarned = prefs[Keys.DAILY_POINTS] ?: 0,
            dailyMatchesPlayed = prefs[Keys.DAILY_MATCHES] ?: 0,
            dailyBestStreak = prefs[Keys.DAILY_STREAK_CH] ?: 0,
            claimedChallenges = prefs[Keys.CLAIMED_CHALLENGES] ?: emptySet(),
            challengeDay = prefs[Keys.CHALLENGE_DAY] ?: ""
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun updateGuestProfile(username: String, avatarId: String, country: String) {
        context.dataStore.edit {
            it[Keys.GUEST_USERNAME] = username
            it[Keys.GUEST_AVATAR] = avatarId
            it[Keys.GUEST_COUNTRY] = country
        }
    }

    suspend fun recordMatchResult(
        today: String,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        maxStreak: Int,
        won: Boolean,
        xpEarned: Int,
        scienceCorrect: Int,
        logicCorrect: Int,
        newBadges: Set<String>
    ) {
        context.dataStore.edit { prefs ->
            val currentDay = prefs[Keys.CHALLENGE_DAY] ?: ""
            if (currentDay != today) {
                prefs[Keys.CHALLENGE_DAY] = today
                prefs[Keys.DAILY_SCIENCE] = 0
                prefs[Keys.DAILY_LOGIC] = 0
                prefs[Keys.DAILY_POINTS] = 0
                prefs[Keys.DAILY_MATCHES] = 0
                prefs[Keys.DAILY_STREAK_CH] = 0
                prefs[Keys.CLAIMED_CHALLENGES] = emptySet()
            }

            prefs[Keys.LOCAL_XP] = (prefs[Keys.LOCAL_XP] ?: 0L) + xpEarned
            prefs[Keys.LOCAL_POINTS] = (prefs[Keys.LOCAL_POINTS] ?: 0L) + score
            if (won) prefs[Keys.LOCAL_WINS] = (prefs[Keys.LOCAL_WINS] ?: 0L) + 1L
            else prefs[Keys.LOCAL_LOSSES] = (prefs[Keys.LOCAL_LOSSES] ?: 0L) + 1L
            prefs[Keys.LOCAL_MATCHES] = (prefs[Keys.LOCAL_MATCHES] ?: 0L) + 1L
            prefs[Keys.LOCAL_CORRECT] = (prefs[Keys.LOCAL_CORRECT] ?: 0L) + correctCount
            prefs[Keys.LOCAL_TOTAL_ANS] = (prefs[Keys.LOCAL_TOTAL_ANS] ?: 0L) + totalQuestions
            val oldBest = prefs[Keys.LOCAL_BEST_STREAK] ?: 0L
            if (maxStreak > oldBest) prefs[Keys.LOCAL_BEST_STREAK] = maxStreak.toLong()

            val oldBadges = prefs[Keys.UNLOCKED_BADGES] ?: emptySet()
            prefs[Keys.UNLOCKED_BADGES] = oldBadges + newBadges

            prefs[Keys.DAILY_SCIENCE] = (prefs[Keys.DAILY_SCIENCE] ?: 0) + scienceCorrect
            prefs[Keys.DAILY_LOGIC] = (prefs[Keys.DAILY_LOGIC] ?: 0) + logicCorrect
            prefs[Keys.DAILY_POINTS] = (prefs[Keys.DAILY_POINTS] ?: 0) + score
            prefs[Keys.DAILY_MATCHES] = (prefs[Keys.DAILY_MATCHES] ?: 0) + 1
            val oldDayStreak = prefs[Keys.DAILY_STREAK_CH] ?: 0
            if (maxStreak > oldDayStreak) prefs[Keys.DAILY_STREAK_CH] = maxStreak
        }
    }

    suspend fun claimChallenge(challengeId: String, rewardXp: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CLAIMED_CHALLENGES] ?: emptySet()
            if (challengeId !in current) {
                prefs[Keys.CLAIMED_CHALLENGES] = current + challengeId
                prefs[Keys.LOCAL_XP] = (prefs[Keys.LOCAL_XP] ?: 0L) + rewardXp
            }
        }
    }

    suspend fun markQuestionOfTheDayCompleted(today: String) {
        context.dataStore.edit { it[Keys.LAST_QOTD_DAY] = today }
    }

    suspend fun updateDailyLogin(today: String, yesterday: String): Int {
        var newStreak = 1
        context.dataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_LOGIN_DAY] ?: ""
            val current = prefs[Keys.DAILY_STREAK] ?: 0
            newStreak = when (lastDay) {
                today -> current.coerceAtLeast(1)
                yesterday -> current + 1
                else -> 1
            }
            if (lastDay != today) {
                prefs[Keys.LAST_LOGIN_DAY] = today
                prefs[Keys.DAILY_STREAK] = newStreak
                prefs[Keys.LOCAL_XP] = (prefs[Keys.LOCAL_XP] ?: 0L) + (25L * newStreak.coerceAtMost(7))
                if (newStreak >= 3) {
                    val badges = prefs[Keys.UNLOCKED_BADGES] ?: emptySet()
                    prefs[Keys.UNLOCKED_BADGES] = badges + "daily_3"
                }
            }
        }
        return newStreak
    }
}
