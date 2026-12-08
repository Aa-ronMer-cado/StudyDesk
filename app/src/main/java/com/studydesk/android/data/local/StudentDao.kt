package com.studydesk.android.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students WHERE id = :studentId")
    fun observeStudent(studentId: String): Flow<Student?>

    @Query("""
        SELECT subjects.* FROM subjects
        JOIN enrollments ON enrollments.subjectId = subjects.id
        WHERE enrollments.studentId = :studentId AND subjects.predefined = 0
        ORDER BY subjects.weekday, subjects.startsAt, subjects.code
    """)
    fun observeClasses(studentId: String): Flow<List<Subject>>

    @Query("""
        UPDATE students SET name = :name, department = :department, year = :year WHERE id = :studentId
    """)
    suspend fun updateProfile(studentId: String, name: String, department: String?, year: String?): Int

    @Query("SELECT photoFile FROM students WHERE id = :studentId")
    suspend fun getPhoto(studentId: String): String?

    @Query("UPDATE students SET photoFile = :fileName WHERE id = :studentId")
    suspend fun updatePhoto(studentId: String, fileName: String): Int
}
