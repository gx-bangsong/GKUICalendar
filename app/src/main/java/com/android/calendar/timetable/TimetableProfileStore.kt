/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Local profile management. It never creates an account or syncs people to a server. */
class TimetableProfileStore(context: Context, private val dao: TimetableDao) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun observeProfiles(): Flow<List<TimetableProfileEntity>> = dao.observeProfiles()

    fun selectedProfileId(): String? = preferences.getString(KEY_SELECTED_PROFILE, null)

    suspend fun ensureSelectedProfile(): TimetableProfileEntity {
        selectedProfileId()?.let { id -> dao.getProfile(id)?.let { return it } }
        val profile = dao.getFirstProfile() ?: TimetableProfileEntity(
            id = DEFAULT_PROFILE_ID,
            displayName = "我的课表",
            avatarColor = DEFAULT_PROFILE_COLOR,
            createdAtMillis = System.currentTimeMillis()
        ).also { dao.putProfile(it) }
        preferences.edit().putString(KEY_SELECTED_PROFILE, profile.id).apply()
        return profile
    }

    suspend fun createProfile(displayName: String, color: Int): TimetableProfileEntity {
        val name = displayName.trim()
        require(name.isNotEmpty()) { "profile name must not be blank" }
        val profile = TimetableProfileEntity(
            id = UUID.randomUUID().toString(),
            displayName = name,
            avatarColor = color,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.putProfile(profile)
        if (selectedProfileId() == null) preferences.edit().putString(KEY_SELECTED_PROFILE, profile.id).apply()
        return profile
    }

    suspend fun renameProfile(profileId: String, displayName: String) {
        val name = displayName.trim()
        require(name.isNotEmpty()) { "profile name must not be blank" }
        val old = requireNotNull(dao.getProfile(profileId)) { "profile does not exist" }
        dao.putProfile(old.copy(displayName = name))
    }

    suspend fun selectProfile(profileId: String) {
        require(dao.getProfile(profileId) != null) { "profile does not exist" }
        preferences.edit().putString(KEY_SELECTED_PROFILE, profileId).apply()
    }

    suspend fun deleteProfile(profileId: String) {
        dao.deleteProfile(profileId)
        if (selectedProfileId() == profileId) {
            preferences.edit().remove(KEY_SELECTED_PROFILE).apply()
            ensureSelectedProfile()
        }
    }

    private companion object {
        const val PREFERENCES = "local_timetable_profiles"
        const val KEY_SELECTED_PROFILE = "selected_profile_id"
        const val DEFAULT_PROFILE_ID = "default-local-profile"
        const val DEFAULT_PROFILE_COLOR = 0xFF4267B2.toInt()
    }
}
