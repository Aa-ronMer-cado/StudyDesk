package com.studydesk.android.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "offline_attendance", primaryKeys = ["uid", "kind", "sessionId"])
data class OfflineAttendanceEntry(
    val uid: String,
    val kind: String,
    val sessionId: String,
    val payload: String,
    val closed: Boolean = false,
    val synced: Boolean = false,
)

@Entity(tableName = "teacher_attendance_cache", primaryKeys = ["uid", "sessionId"])
data class TeacherAttendanceCache(val uid: String, val sessionId: String, val payload: String)

@Entity(tableName = "attendance_outbox", indices = [Index(value = ["uid", "entityKey"], unique = true)])
data class AttendanceOperation(
    @androidx.room.PrimaryKey val id: String,
    val uid: String,
    val entityKey: String,
    val sessionId: String,
    val action: String,
    val createdAt: Long,
    val payload: String,
    val result: String? = null,
    val checkedInAt: Long? = null,
)

internal fun createOfflineAttendance(db: SupportSQLiteDatabase) {
    db.execSQL("""
        CREATE TABLE IF NOT EXISTS offline_attendance (
            uid TEXT NOT NULL, kind TEXT NOT NULL, sessionId TEXT NOT NULL, payload TEXT NOT NULL,
            closed INTEGER NOT NULL, synced INTEGER NOT NULL, PRIMARY KEY(uid, kind, sessionId)
        )
    """.trimIndent())
}

internal fun createAttendancePersistence(db: SupportSQLiteDatabase) {
    db.execSQL("""
        CREATE TABLE IF NOT EXISTS teacher_attendance_cache (
            uid TEXT NOT NULL, sessionId TEXT NOT NULL, payload TEXT NOT NULL, PRIMARY KEY(uid, sessionId)
        )
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE IF NOT EXISTS attendance_outbox (
            id TEXT NOT NULL PRIMARY KEY, uid TEXT NOT NULL, entityKey TEXT NOT NULL,
            sessionId TEXT NOT NULL, action TEXT NOT NULL, createdAt INTEGER NOT NULL,
            payload TEXT NOT NULL, result TEXT, checkedInAt INTEGER
        )
    """.trimIndent())
    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_attendance_outbox_uid_entityKey ON attendance_outbox(uid, entityKey)")
}
