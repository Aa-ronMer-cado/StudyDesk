package com.studydesk.android.data.local

import androidx.room.Entity
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "cloud_attendance", primaryKeys = ["firebaseUid", "studentId", "remoteSessionId"])
data class CloudAttendanceRow(
    val firebaseUid: String,
    val studentId: String,
    val remoteSessionId: String,
    val subjectId: Long,
    val day: Long,
    val startsAt: Int,
    val endsAt: Int,
    val status: AttendanceStatus,
)

internal fun createCloudAttendanceCache(database: SupportSQLiteDatabase) {
    database.execSQL("""
        CREATE TABLE IF NOT EXISTS cloud_attendance (
            firebaseUid TEXT NOT NULL, studentId TEXT NOT NULL, remoteSessionId TEXT NOT NULL,
            subjectId INTEGER NOT NULL, day INTEGER NOT NULL, startsAt INTEGER NOT NULL,
            endsAt INTEGER NOT NULL, status TEXT NOT NULL,
            PRIMARY KEY(firebaseUid, studentId, remoteSessionId)
        )
    """.trimIndent())
}
