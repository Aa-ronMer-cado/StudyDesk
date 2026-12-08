package com.studydesk.android.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "teacher_profiles")
data class TeacherProfile(
    @PrimaryKey val id: Long,
    val name: String,
    val employeeId: String,
    val department: String,
    val photoFile: String? = null,
)

@Entity(
    tableName = "subjects",
    indices = [
        Index(value = ["code", "predefined"], unique = true),
        Index(value = ["testRole"], unique = true),
        Index("teacherId"),
    ],
    foreignKeys = [ForeignKey(entity = TeacherProfile::class, parentColumns = ["id"], childColumns = ["teacherId"])],
)
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val code: String,
    val name: String,
    val section: String,
    val weekday: Int,
    val startsAt: Int,
    val endsAt: Int,
    val teacherId: Long? = null,
    val testRole: String? = null,
    @ColumnInfo(defaultValue = "0") val predefined: Boolean = false,
    val meetUrl: String? = null,
)

@Entity(
    tableName = "class_schedules",
    primaryKeys = ["subjectId", "day"],
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"])],
)
data class ClassSchedule(val subjectId: Long, val day: Long, val startsAt: Int, val endsAt: Int)

@Entity(
    tableName = "weekly_class_meetings",
    primaryKeys = ["subjectId", "weekday", "startsAt"],
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"])],
)
data class WeeklyClassMeeting(
    val subjectId: Long,
    val weekday: Int,
    val startsAt: Int,
    val endsAt: Int,
    val room: String,
)

@Entity(tableName = "students", indices = [Index(value = ["email"], unique = true)])
data class Student(
    @PrimaryKey val id: String,
    val name: String,
    val department: String? = null,
    val year: String? = null,
    val photoFile: String? = null,
    val email: String? = null,
)

@Entity(
    tableName = "enrollments",
    primaryKeys = ["subjectId", "studentId"],
    foreignKeys = [
        ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"]),
        ForeignKey(entity = Student::class, parentColumns = ["id"], childColumns = ["studentId"]),
    ],
    indices = [Index("studentId")],
)
data class Enrollment(val subjectId: Long, val studentId: String)

@Entity(
    tableName = "attendance_sessions",
    foreignKeys = [
        ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"]),
    ],
    indices = [Index(value = ["subjectId", "day", "startsAt"], unique = true), Index(value = ["id", "subjectId"], unique = true)],
)
data class AttendanceSession(
    @PrimaryKey val id: Long,
    val subjectId: Long,
    val day: Long,
    val startsAt: Int,
    val endsAt: Int,
)

@Entity(
    tableName = "attendance_records",
    primaryKeys = ["sessionId", "studentId"],
    foreignKeys = [
        ForeignKey(
            entity = AttendanceSession::class,
            parentColumns = ["id", "subjectId"],
            childColumns = ["sessionId", "subjectId"],
        ),
        ForeignKey(
            entity = Enrollment::class,
            parentColumns = ["subjectId", "studentId"],
            childColumns = ["subjectId", "studentId"],
        ),
    ],
    indices = [Index(value = ["sessionId", "subjectId"]), Index(value = ["subjectId", "studentId"])],
)
data class AttendanceRecord(
    val sessionId: Long,
    val subjectId: Long,
    val studentId: String,
    val status: AttendanceStatus,
)

enum class AttendanceStatus { PRESENT, ABSENT, LATE, EXCUSED }
