package com.tallyo.android.data.local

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
    @Insert
    suspend fun insertProfessors(professors: List<TeacherProfile>)

    @Insert
    suspend fun insertMeetings(meetings: List<WeeklyClassMeeting>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingSubjects(subjects: List<Subject>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingEnrollments(enrollments: List<Enrollment>)

    @Query("UPDATE subjects SET section = :section WHERE id = :subjectId AND predefined = 1 AND section = ''")
    suspend fun fillMissingSubjectSection(subjectId: Long, section: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStudent(student: Student)

    @Query("SELECT id FROM teacher_profiles WHERE id = :professorId")
    suspend fun findProfessor(professorId: Long): Long?

    @Query("""
        SELECT weekly_class_meetings.*, teacher_profiles.name AS instructor
        FROM weekly_class_meetings
        JOIN subjects ON subjects.id = weekly_class_meetings.subjectId
        JOIN teacher_profiles ON teacher_profiles.id = subjects.teacherId
        JOIN enrollments ON enrollments.subjectId = subjects.id
        WHERE enrollments.studentId = :studentId AND subjects.predefined = 1
        ORDER BY weekly_class_meetings.weekday, weekly_class_meetings.startsAt, subjects.code
    """)
    fun observeStudentMeetings(studentId: String): Flow<List<WeeklyMeeting>>
}
