package com.studydesk.android.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val OptionalTaskSubjectMigration = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE personal_tasks_new (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, subjectId INTEGER,
                dueAt INTEGER, completed INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("INSERT INTO personal_tasks_new (id, title, subjectId, dueAt, completed) SELECT id, title, subjectId, dueAt, completed FROM personal_tasks")
        db.execSQL("DROP TABLE personal_tasks")
        db.execSQL("ALTER TABLE personal_tasks_new RENAME TO personal_tasks")
    }
}

internal val StudyDeskMigration = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subjects ADD COLUMN meetUrl TEXT")
        db.execSQL("""
            CREATE TABLE personal_tasks (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, subjectId INTEGER NOT NULL,
                dueAt INTEGER, completed INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE classroom_courses (
                accountId TEXT NOT NULL, courseId TEXT NOT NULL, name TEXT NOT NULL, section TEXT,
                link TEXT, active INTEGER NOT NULL, PRIMARY KEY(accountId, courseId)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE classroom_links (
                accountId TEXT NOT NULL, courseId TEXT NOT NULL, subjectId INTEGER NOT NULL,
                PRIMARY KEY(accountId, courseId),
                FOREIGN KEY(accountId, courseId) REFERENCES classroom_courses(accountId, courseId)
                    ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(subjectId) REFERENCES subjects(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX index_classroom_links_subjectId ON classroom_links(subjectId)")
        db.execSQL("""
            CREATE TABLE classroom_work (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, accountId TEXT NOT NULL, courseId TEXT NOT NULL,
                workId TEXT NOT NULL, title TEXT NOT NULL, updatedAt TEXT NOT NULL, dueAt INTEGER, link TEXT,
                available INTEGER NOT NULL, completed INTEGER NOT NULL,
                FOREIGN KEY(accountId, courseId) REFERENCES classroom_courses(accountId, courseId)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX index_classroom_work_accountId_courseId_workId ON classroom_work(accountId, courseId, workId)")
    }
}
