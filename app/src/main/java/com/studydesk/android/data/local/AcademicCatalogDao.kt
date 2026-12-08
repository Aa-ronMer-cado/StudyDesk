package com.studydesk.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class WeeklyMeeting(
    val subjectId: Long,
    val weekday: Int,
    val startsAt: Int,
    val endsAt: Int,
    val room: String,
    val instructor: String,
)

@Dao
interface AcademicCatalogDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStudent(student: Student)

    @Query("""
        SELECT weekly_class_meetings.*, COALESCE(teacher_profiles.name, '') AS instructor
        FROM weekly_class_meetings
        JOIN subjects ON subjects.id = weekly_class_meetings.subjectId
        LEFT JOIN teacher_profiles ON teacher_profiles.id = subjects.teacherId
        JOIN enrollments ON enrollments.subjectId = subjects.id
        WHERE enrollments.studentId = :studentId AND subjects.predefined = 0
        ORDER BY weekly_class_meetings.weekday, weekly_class_meetings.startsAt, subjects.code
    """)
    fun observeStudentMeetings(studentId: String): Flow<List<WeeklyMeeting>>
}
