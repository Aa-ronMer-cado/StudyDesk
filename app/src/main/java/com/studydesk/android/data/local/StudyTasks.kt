package com.studydesk.android.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "personal_tasks")
data class PersonalTask(
    @PrimaryKey val id: String,
    val title: String,
    val subjectId: Long?,
    val dueAt: Long?,
    val completed: Boolean = false,
)

@Entity(tableName = "classroom_courses", primaryKeys = ["accountId", "courseId"])
data class ClassroomCourse(
    val accountId: String,
    val courseId: String,
    val name: String,
    val section: String?,
    val link: String?,
    val active: Boolean = true,
)

@Entity(
    tableName = "classroom_links",
    primaryKeys = ["accountId", "courseId"],
    foreignKeys = [
        ForeignKey(entity = ClassroomCourse::class, parentColumns = ["accountId", "courseId"],
            childColumns = ["accountId", "courseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("subjectId")],
)
data class ClassroomLink(val accountId: String, val courseId: String, val subjectId: Long)

@Entity(
    tableName = "classroom_work",
    foreignKeys = [ForeignKey(entity = ClassroomCourse::class, parentColumns = ["accountId", "courseId"],
        childColumns = ["accountId", "courseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "courseId", "workId"], unique = true)],
)
data class ClassroomWork(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: String,
    val courseId: String,
    val workId: String,
    val title: String,
    val updatedAt: String,
    val dueAt: Long?,
    val link: String?,
    val available: Boolean = true,
    val completed: Boolean = false,
)

data class LinkedCourse(
    val accountId: String,
    val courseId: String,
    val name: String,
    val section: String?,
    val link: String?,
    val subjectId: Long?,
)

data class StudyTask(
    val id: String,
    val title: String,
    val subjectId: Long?,
    val subjectName: String,
    val dueAt: Long?,
    val completed: Boolean,
    val classroomUrl: String?,
) {
    val personal get() = id.startsWith("personal/")
}

@Dao
interface StudyTaskDao {
    @Query("""
        SELECT * FROM (
        SELECT 'personal/' || p.id AS id, p.title, p.subjectId,
            COALESCE(s.code || ' · ' || s.name, '') AS subjectName,
            p.dueAt, p.completed, NULL AS classroomUrl
        FROM personal_tasks p LEFT JOIN subjects s ON s.id = p.subjectId
        UNION ALL
        SELECT 'classroom/' || w.id, w.title, s.id,
            COALESCE(s.code || ' · ' || s.name, c.name), w.dueAt, w.completed, w.link
        FROM classroom_work w
        JOIN classroom_courses c USING (accountId, courseId)
        LEFT JOIN classroom_links l USING (accountId, courseId)
        LEFT JOIN subjects s ON s.id = l.subjectId AND s.predefined = 0
        WHERE c.accountId = :accountId AND c.active = 1 AND w.available = 1
            AND c.courseId IN (:trackedCourseIds)
        )
        ORDER BY dueAt IS NULL, dueAt, title COLLATE NOCASE
    """)
    fun observeTasks(accountId: String?, trackedCourseIds: List<String>): Flow<List<StudyTask>>

    @Query("""
        SELECT c.accountId, c.courseId, c.name, c.section, c.link, s.id AS subjectId
        FROM classroom_courses c LEFT JOIN classroom_links l USING (accountId, courseId)
        LEFT JOIN subjects s ON s.id = l.subjectId AND s.predefined = 0
        WHERE c.accountId = :accountId AND c.active = 1 ORDER BY c.name COLLATE NOCASE
    """)
    fun observeCourses(accountId: String?): Flow<List<LinkedCourse>>

    @Insert
    suspend fun insertPersonal(task: PersonalTask)

    @Query("UPDATE personal_tasks SET title = :title, subjectId = :subjectId, dueAt = :dueAt WHERE id = :id")
    suspend fun editPersonal(id: String, title: String, subjectId: Long?, dueAt: Long?)

    @Query("DELETE FROM personal_tasks WHERE id = :id")
    suspend fun deletePersonal(id: String)

    @Query("UPDATE personal_tasks SET completed = :completed WHERE id = :id")
    suspend fun completePersonal(id: String, completed: Boolean)

    @Query("UPDATE classroom_work SET completed = :completed WHERE id = :id AND accountId = :accountId")
    suspend fun completeCoursework(id: Long, accountId: String?, completed: Boolean)

    @Query("UPDATE subjects SET meetUrl = :url WHERE id = :subjectId AND predefined = 0")
    suspend fun setMeetUrl(subjectId: Long, url: String?)

    @Upsert
    suspend fun linkCourse(link: ClassroomLink)

    @Query("DELETE FROM classroom_links WHERE accountId = :accountId AND courseId = :courseId")
    suspend fun unlinkCourse(accountId: String, courseId: String)

    @Query("UPDATE classroom_courses SET active = 0 WHERE accountId = :accountId")
    suspend fun deactivateCourses(accountId: String)

    @Upsert
    suspend fun upsertCourses(courses: List<ClassroomCourse>)

    @Query("UPDATE classroom_work SET available = 0 WHERE accountId = :accountId AND courseId = :courseId")
    suspend fun markWorkUnavailable(accountId: String, courseId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWork(work: List<ClassroomWork>)

    @Query("""
        UPDATE classroom_work SET title = :title, updatedAt = :updatedAt, dueAt = :dueAt, link = :link, available = 1
        WHERE accountId = :accountId AND courseId = :courseId AND workId = :workId
    """)
    suspend fun updateWork(accountId: String, courseId: String, workId: String,
        title: String, updatedAt: String, dueAt: Long?, link: String?)
}
