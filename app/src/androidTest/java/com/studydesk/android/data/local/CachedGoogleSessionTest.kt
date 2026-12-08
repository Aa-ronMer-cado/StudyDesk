package com.studydesk.android.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studydesk.android.data.model.AuthSession
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class CachedGoogleSessionTest {
    @Test
    fun restoresOnlyTheOldStudentProfile() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val path = File.createTempFile("legacy-session", null, context.cacheDir)
        try {
            val cache = CachedGoogleSession(path)
            path.writeText(Json.encodeToString(AuthSession.serializer(), AuthSession.Student("uid", "student")))
            assertEquals("student", cache.readStudentId())
            path.writeText(Json.encodeToString(AuthSession.serializer(), AuthSession.Teacher("uid")))
            assertNull(cache.readStudentId())
            path.writeText("invalid")
            assertNull(cache.readStudentId())
        } finally {
            path.delete()
        }
    }
}
