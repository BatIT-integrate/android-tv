package app.universalmedia.androidtv.data

import android.content.Context

class ResumeStore(context: Context) {
    private val preferences = context.getSharedPreferences("playback_resume", Context.MODE_PRIVATE)

    fun getPositionMs(appId: String, contentId: String): Long =
        preferences.getLong(key(appId, contentId), 0L)

    fun savePositionMs(appId: String, contentId: String, positionMs: Long) {
        if (positionMs <= 0L) return
        preferences.edit().putLong(key(appId, contentId), positionMs).apply()
    }

    fun clear(appId: String, contentId: String) {
        preferences.edit().remove(key(appId, contentId)).apply()
    }

    private fun key(appId: String, contentId: String): String = "$appId:$contentId"
}
