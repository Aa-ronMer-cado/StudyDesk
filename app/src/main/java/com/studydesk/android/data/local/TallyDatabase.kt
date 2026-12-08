package com.studydesk.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val StudentProfileMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE students ADD COLUMN department TEXT")
        db.execSQL("ALTER TABLE students ADD COLUMN year TEXT")
        db.execSQL("ALTER TABLE students ADD COLUMN photoFile TEXT")
    }
}

internal val DailyScheduleMigration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subjects ADD COLUMN teacherId INTEGER REFERENCES teacher_profiles(id)")
        db.execSQL("ALTER TABLE subjects ADD COLUMN testRole TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_subjects_teacherId ON subjects(teacherId)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_subjects_testRole ON subjects(testRole)")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS class_schedules (
                subjectId INTEGER NOT NULL, day INTEGER NOT NULL, startsAt INTEGER NOT NULL, endsAt INTEGER NOT NULL,
                PRIMARY KEY(subjectId, day),
                FOREIGN KEY(subjectId) REFERENCES subjects(id) ON UPDATE NO ACTION ON DELETE NO ACTION
            )
        """.trimIndent())
    }
}

internal val AcademicCatalogMigration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE students ADD COLUMN email TEXT")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_students_email ON students(email)")
        db.execSQL("ALTER TABLE subjects ADD COLUMN predefined INTEGER NOT NULL DEFAULT 0")
        db.execSQL("DROP INDEX IF EXISTS index_subjects_code")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_subjects_code_predefined ON subjects(code, predefined)")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS weekly_class_meetings (
                subjectId INTEGER NOT NULL, weekday INTEGER NOT NULL, startsAt INTEGER NOT NULL,
                endsAt INTEGER NOT NULL, room TEXT NOT NULL, PRIMARY KEY(subjectId, weekday, startsAt),
                FOREIGN KEY(subjectId) REFERENCES subjects(id) ON UPDATE NO ACTION ON DELETE NO ACTION
            )
        """.trimIndent())
        createCloudAttendanceCache(db)
    }
}

internal val AttendancePersistenceMigration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) = createAttendancePersistence(db)
}

internal val OfflineAttendanceMigration = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) = createOfflineAttendance(db)
}

@Database(
    entities = [
        TeacherProfile::class, Subject::class, Student::class, Enrollment::class,
        AttendanceSession::class, AttendanceRecord::class, ClassSchedule::class,
        WeeklyClassMeeting::class, CloudAttendanceRow::class,
        TeacherAttendanceCache::class, AttendanceOperation::class, OfflineAttendanceEntry::class,
        PersonalTask::class, ClassroomCourse::class, ClassroomLink::class, ClassroomWork::class,
    ],
    version = 8,
)
abstract class TallyDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun academicCatalogDao(): AcademicCatalogDao
    abstract fun studyTaskDao(): StudyTaskDao

    companion object {
        @Volatile private var instance: TallyDatabase? = null

        fun get(context: Context): TallyDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, TallyDatabase::class.java, "tally-o.db",
            ).addMigrations(
                StudentProfileMigration, DailyScheduleMigration, AcademicCatalogMigration, AttendancePersistenceMigration,
                OfflineAttendanceMigration, StudyDeskMigration, OptionalTaskSubjectMigration,
            ).build().also { instance = it }
        }
    }
}
