package com.example.util

import android.content.SharedPreferences
import com.example.data.db.DEFAULT_PROFILE_ID

/**
 * ProfilePrefsHelper
 *
 * Scopes per-kid SharedPreferences state (favorites, unlocked stickers, daily quest claims,
 * and saved custom quest packs) by sibling profileId while preserving legacy keys for the
 * default profile so upgrades never lose data.
 */
object ProfilePrefsHelper {

    private fun prefix(profileId: String): String =
        if (profileId == DEFAULT_PROFILE_ID) "" else "p_${profileId}_"

    fun getFavoriteWordIds(prefs: SharedPreferences, profileId: String): Set<String> {
        val key = "${prefix(profileId)}favorite_word_ids"
        return (prefs.getStringSet(key, emptySet()) ?: emptySet()).toSet()
    }

    fun setFavoriteWordIds(prefs: SharedPreferences, profileId: String, ids: Set<String>) {
        prefs.edit().putStringSet("${prefix(profileId)}favorite_word_ids", ids).apply()
    }

    fun getUnlockedStickers(prefs: SharedPreferences, profileId: String): Set<String> {
        val key = "${prefix(profileId)}unlocked_stickers"
        return (prefs.getStringSet(key, emptySet()) ?: emptySet()).toSet()
    }

    fun setUnlockedStickers(prefs: SharedPreferences, profileId: String, ids: Set<String>) {
        prefs.edit().putStringSet("${prefix(profileId)}unlocked_stickers", ids).apply()
    }

    fun getDailyQuestsDate(prefs: SharedPreferences, profileId: String): String? =
        prefs.getString("${prefix(profileId)}daily_quests_date", null)

    fun getClaimedDailyQuestIds(prefs: SharedPreferences, profileId: String): Set<String> =
        (prefs.getStringSet("${prefix(profileId)}daily_quests_claimed", emptySet()) ?: emptySet()).toSet()

    fun setClaimedDailyQuests(
        prefs: SharedPreferences,
        profileId: String,
        date: String,
        claimedIds: Set<String>
    ) {
        prefs.edit()
            .putString("${prefix(profileId)}daily_quests_date", date)
            .putStringSet("${prefix(profileId)}daily_quests_claimed", claimedIds)
            .apply()
    }

    fun getSavedQuestPacksJson(prefs: SharedPreferences, profileId: String): String? =
        prefs.getString("${prefix(profileId)}saved_quest_packs_json", null)

    fun setSavedQuestPacksJson(prefs: SharedPreferences, profileId: String, json: String) {
        prefs.edit().putString("${prefix(profileId)}saved_quest_packs_json", json).apply()
    }

    fun clearProfileData(prefs: SharedPreferences, profileId: String) {
        if (profileId == DEFAULT_PROFILE_ID) return
        val p = prefix(profileId)
        prefs.edit()
            .remove("${p}favorite_word_ids")
            .remove("${p}unlocked_stickers")
            .remove("${p}daily_quests_date")
            .remove("${p}daily_quests_claimed")
            .remove("${p}saved_quest_packs_json")
            .apply()
    }
}
