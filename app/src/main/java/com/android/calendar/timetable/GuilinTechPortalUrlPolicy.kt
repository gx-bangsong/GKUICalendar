/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import java.net.URI
import java.util.Locale

/**
 * The only portal accepted by the first Guilin Tech adapter. HTTPS is required in every network
 * context; the on-campus HTTP endpoint is intentionally not used for authenticated imports.
 */
object GuilinTechPortalUrlPolicy {
    const val HOST = "jw.glut.edu.cn"

    @JvmStatic
    fun allows(url: String): Boolean = try {
        val uri = URI(url)
        uri.scheme.equals("https", ignoreCase = true) &&
            uri.host?.lowercase(Locale.ROOT) == HOST &&
            (uri.port == -1 || uri.port == 443) &&
            uri.userInfo == null
    } catch (_: Exception) {
        false
    }
}
