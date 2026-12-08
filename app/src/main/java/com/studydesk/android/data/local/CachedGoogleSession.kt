package com.studydesk.android.data.local

import android.content.Context
import android.util.AtomicFile
import com.studydesk.android.data.model.AuthSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

internal class CachedGoogleSession(path: File) {
    constructor(context: Context) : this(File(context.noBackupFilesDir, "verified-google-session"))

    private val file = AtomicFile(path)

    // Restore the local profile selection from older installs without requiring Firebase sign-in.
    suspend fun readStudentId(): String? = withContext(Dispatchers.IO) {
        try {
            (Json.decodeFromString<AuthSession>(file.readFully().decodeToString()) as? AuthSession.Student)?.studentId
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }
    }
}
