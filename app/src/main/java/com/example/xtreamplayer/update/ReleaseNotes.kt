package com.example.xtreamplayer.update

data class ReleaseNoteLine(val text: String, val isBullet: Boolean, val isHeading: Boolean)

private val markdownLink = Regex("""\[([^\]]*)]\([^)]*\)""")

/**
 * Turns release Markdown into plain lines. The "Changes" heading is left out
 * because the update window has its own.
 */
fun releaseNoteLines(markdown: String): List<ReleaseNoteLine> =
    markdown.lines().mapNotNull { raw ->
        val line = raw.trim()
        val isHeading = line.startsWith("#")
        val isBullet = line.startsWith("- ") || line.startsWith("* ")
        val text =
            when {
                isHeading -> line.trimStart('#')
                isBullet -> line.drop(2)
                else -> line
            }
                .replace(markdownLink, "$1")
                .replace("**", "")
                .replace("`", "")
                .trim()
        if (text.isEmpty() || (isHeading && text.trimEnd(':').equals("changes", ignoreCase = true))) {
            null
        } else {
            ReleaseNoteLine(text, isBullet, isHeading)
        }
    }
