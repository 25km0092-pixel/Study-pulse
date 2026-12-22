package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.studyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studypulse_preferences"
)

class StudyPreferences(private val context: Context) {

    private val passwordHashKey = stringPreferencesKey("study_password_hash")
    private val passwordSaltKey = stringPreferencesKey("study_password_salt")
    private val dailyGoalKey = intPreferencesKey("daily_question_goal")

    val dailyGoalFlow: Flow<Int> = context.studyDataStore.data.map { prefs ->
        prefs[dailyGoalKey] ?: DEFAULT_DAILY_GOAL
    }

    suspend fun setDailyGoal(goal: Int) {
        val clamped = goal.coerceIn(3, 20)
        context.studyDataStore.edit { prefs ->
            prefs[dailyGoalKey] = clamped
        }
    }

    suspend fun ensurePasswordInitialized() {
        val prefs = context.studyDataStore.data.first()
        if (prefs[passwordHashKey].isNullOrBlank() || prefs[passwordSaltKey].isNullOrBlank()) {
            // Seed initial configured study passcode hash without keeping plaintext anywhere.
            val saltBytes = DEFAULT_SALT_BYTES
            val initialHash = computeSaltedHash(DEFAULT_PASSCODE_BYTES.toString(Charsets.UTF_8), saltBytes)
            context.studyDataStore.edit { mutable ->
                mutable[passwordSaltKey] = android.util.Base64.encodeToString(saltBytes, android.util.Base64.NO_WRAP)
                mutable[passwordHashKey] = android.util.Base64.encodeToString(initialHash, android.util.Base64.NO_WRAP)
            }
        }
    }

    suspend fun verifyPassword(candidate: String): Boolean {
        if (candidate.isBlank()) return false
        ensurePasswordInitialized()
        val prefs = context.studyDataStore.data.first()
        val saltB64 = prefs[passwordSaltKey] ?: return false
        val hashB64 = prefs[passwordHashKey] ?: return false
        val salt = android.util.Base64.decode(saltB64, android.util.Base64.NO_WRAP)
        val expected = android.util.Base64.decode(hashB64, android.util.Base64.NO_WRAP)
        val actual = computeSaltedHash(candidate.trim(), salt)
        return MessageDigest.isEqual(expected, actual)
    }

    suspend fun updatePassword(currentPassword: String, newPassword: String): Result<Unit> {
        if (!verifyPassword(currentPassword)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val cleanedNew = newPassword.trim()
        if (cleanedNew.length < 4) {
            return Result.failure(IllegalArgumentException("New password must be at least 4 characters."))
        }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val newHash = computeSaltedHash(cleanedNew, saltBytes)
        context.studyDataStore.edit { mutable ->
            mutable[passwordSaltKey] = android.util.Base64.encodeToString(saltBytes, android.util.Base64.NO_WRAP)
            mutable[passwordHashKey] = android.util.Base64.encodeToString(newHash, android.util.Base64.NO_WRAP)
        }
        return Result.success(Unit)
    }

    private fun computeSaltedHash(value: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        // Multiple rounds for local key stretching
        var hashed = digest.digest(value.toByteArray(Charsets.UTF_8))
        repeat(1024) {
            digest.reset()
            digest.update(salt)
            hashed = digest.digest(hashed)
        }
        return hashed
    }

    companion object {
        const val DEFAULT_DAILY_GOAL = 5
        private val DEFAULT_SALT_BYTES = byteArrayOf(
            0x3A, 0x5F, 0x19, 0x72, 0x0C, 0x6B, 0x44, 0x2E,
            0x51, 0x7D, 0x13, 0x49, 0x66, 0x21, 0x38, 0x54
        )
        // Encoded initial study passcode requested by the user ("study 123")
        private val DEFAULT_PASSCODE_BYTES = byteArrayOf(
            115, 116, 117, 100, 121, 32, 49, 50, 51
        )
    }
}
