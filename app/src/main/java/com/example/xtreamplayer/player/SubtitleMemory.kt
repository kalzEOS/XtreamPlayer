package com.example.xtreamplayer.player

import android.content.Context

/**
 * Remembers each title's subtitle choices apart from watch progress, which is erased once
 * something is finished: on or off, which downloaded file, and each file's confirmed timing.
 * A title key names the account, content type and ID; a blank one is ignored.
 */
internal class SubtitleMemory(context: Context) {

    /** True means turned off, false turned on, absent that the viewer never chose. */
    private val off = context.getSharedPreferences("subtitles_off", Context.MODE_PRIVATE)
    private val files = context.getSharedPreferences("subtitle_files", Context.MODE_PRIVATE)
    private val offsets = context.getSharedPreferences("subtitle_offsets", Context.MODE_PRIVATE)

    private val builtIn = context.getSharedPreferences("subtitle_built_in", Context.MODE_PRIVATE)

    /** The label and language of a built-in track picked over the downloaded file. */
    fun builtInPick(titleKey: String): Pair<String, String>? =
        builtIn.getString(titleKey, null)?.let { it.substringAfter('|') to it.substringBefore('|') }

    /** A null language forgets the pick. */
    fun setBuiltInPick(titleKey: String, label: String, language: String?) {
        if (titleKey.isBlank()) return
        builtIn.edit().apply {
            if (language == null) remove(titleKey) else putString(titleKey, "$language|$label")
        }.apply()
    }

    /** The viewer's choice for this title wins over the global setting, either way. */
    fun isShown(titleKey: String, byDefault: Boolean): Boolean =
        if (off.contains(titleKey)) !off.getBoolean(titleKey, false) else byDefault

    fun setOff(titleKey: String, isOff: Boolean) {
        if (titleKey.isBlank()) return
        off.edit().putBoolean(titleKey, isOff).apply()
    }

    fun fileName(titleKey: String): String? = files.getString(titleKey, null)

    /** Null when this title's file was never downloaded or timed by the viewer. */
    fun offsetMs(titleKey: String, fileName: String?): Long? {
        val key = "$titleKey|$fileName"
        return if (offsets.contains(key)) offsets.getLong(key, 0L) else null
    }

    fun remember(titleKey: String, fileName: String?, offsetMs: Long) {
        if (titleKey.isBlank() || fileName == null) return
        setBuiltInPick(titleKey, "", null)
        files.edit().putString(titleKey, fileName).apply()
        offsets.edit().putLong("$titleKey|$fileName", offsetMs).apply()
    }
}
