package com.tallyo.android.data.local

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AcademicCatalogMigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun upgradesExistingSchemasAndPreservesStudentData() = runBlocking {
        for (version in 1..6) {
            val name = "academic-migration-$version-${UUID.randomUUID()}.db"
            try {
                createLegacyDatabase(name, version)
                val database = Room.databaseBuilder(context, TallyDatabase::class.java, name)
                    .addMigrations(StudentProfileMigration, DailyScheduleMigration, AcademicCatalogMigration,
                        AttendancePersistenceMigration, OfflineAttendanceMigration)
                    .build()
                try {
                    database.seedAcademicCatalog()
                    val students = database.studentDao()
                    assertEquals("Legacy Student", students.observeStudent("legacy-student").first()?.name)
                    assertEquals(7, students.observeClasses(DefaultStudentId).first().size)
                    val meetings = database.academicCatalogDao().observeStudentMeetings(DefaultStudentId).first()
                    assertEquals(14, meetings.size)
                    assertEquals(2, meetings.count { it.subjectId == MobileComputingClassId })
                } finally {
                    database.close()
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }

    private fun createLegacyDatabase(name: String, version: Int) {
        val schemaFile = "com.tallyo.android.data.local.TallyDatabase/$version.json"
        val schema = instrumentation.context.assets.open(schemaFile).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        val path = context.getDatabasePath(name)
        path.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(path, null).use { database ->
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val schemaEntity = entities.getJSONObject(index)
                val nameForTable = schemaEntity.getString("tableName")
                val placeholder = "${'$'}{TABLE_NAME}"
                database.execSQL(schemaEntity.getString("createSql").replace(placeholder, nameForTable))
                val indices = schemaEntity.optJSONArray("indices") ?: continue
                for (entryIndex in 0 until indices.length()) {
                    val createIndex = indices.getJSONObject(entryIndex).getString("createSql")
                    database.execSQL(createIndex.replace(placeholder, nameForTable))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (index in 0 until setup.length()) database.execSQL(setup.getString(index))

            database.execSQL("""
                INSERT INTO teacher_profiles (id, name, employeeId, department, photoFile)
                VALUES (1, 'Legacy Teacher', 'legacy', 'Department', 'legacy-photo.png')
            """.trimIndent())
            database.execSQL("""
                INSERT INTO subjects (id, code, name, section, weekday, startsAt, endsAt)
                VALUES (1, 'CS 312', 'Legacy Subject', 'Section', 1, 420, 510)
            """.trimIndent())
            database.execSQL("INSERT INTO students (id, name) VALUES ('legacy-student', 'Legacy Student')")
            database.execSQL("INSERT INTO enrollments (subjectId, studentId) VALUES (1, 'legacy-student')")
            database.execSQL("INSERT INTO attendance_sessions (id, subjectId, day, startsAt, endsAt) VALUES (1, 1, 1, 420, 510)")
            database.execSQL("INSERT INTO attendance_records (sessionId, subjectId, studentId, status) VALUES (1, 1, 'legacy-student', 'PRESENT')")
            database.version = version
        }
    }
}
