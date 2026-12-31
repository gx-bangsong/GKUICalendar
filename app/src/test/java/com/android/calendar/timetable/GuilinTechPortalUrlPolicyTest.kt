/*
 * Copyright (C) 2026 The Etar Calendar Authors
 */
package com.android.calendar.timetable

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuilinTechPortalUrlPolicyTest {
    @Test
    fun allowsOnlyHttpsOnTheExactSchoolHost() {
        assertTrue(GuilinTechPortalUrlPolicy.allows("https://jw.glut.edu.cn/"))
        assertTrue(GuilinTechPortalUrlPolicy.allows("HTTPS://jw.glut.edu.cn/jwglxt/"))
        assertFalse(GuilinTechPortalUrlPolicy.allows("http://jw.glut.edu.cn/"))
        assertFalse(GuilinTechPortalUrlPolicy.allows("https://example.com/"))
        assertFalse(GuilinTechPortalUrlPolicy.allows("https://jw.glut.edu.cn.example.com/"))
        assertFalse(GuilinTechPortalUrlPolicy.allows("https://user:password@jw.glut.edu.cn/"))
        assertFalse(GuilinTechPortalUrlPolicy.allows("https://jw.glut.edu.cn:8443/"))
        assertFalse(GuilinTechPortalUrlPolicy.allows("not a URL"))
    }
}
