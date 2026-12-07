package com.tallyo.android.data.local

import androidx.room.withTransaction
import java.time.LocalTime

internal const val DemoTeacherId = 201L
internal const val MobileComputingClassId = 10001L
private const val MobileComputingSection = "CS - 3102"
private const val DataAnalysisClassId = 10002L
private const val WebSystemsClassId = 10003L
private const val ContemporaryClassId = 10004L
private const val AutomataClassId = 10005L
private const val HumanComputerInteractionClassId = 10006L
private const val ApplicationDevelopmentClassId = 10007L

private data class CatalogClass(
    val id: Long,
    val code: String,
    val title: String,
    val professorId: Long,
    val professorName: String,
)

private val classes = listOf(
    CatalogClass(MobileComputingClassId, "CS 312", "Mobile Computing", DemoTeacherId, "John Andrei Barican"),
    CatalogClass(DataAnalysisClassId, "MATH 408", "Data Analysis", 202, "Migi Czean Carin"),
    CatalogClass(WebSystemsClassId, "IT 314", "Web Systems", 203, "Darlene Opena"),
    CatalogClass(ContemporaryClassId, "GED 104", "Contemporary", 204, "Hannah Carmela Marquez"),
    CatalogClass(AutomataClassId, "CS 311", "Automata Theory", 205, "Dominic Miko Valdez"),
    CatalogClass(HumanComputerInteractionClassId, "IT 321", "Human-Computer Interaction", 206, "Jhomari Ramirez"),
    CatalogClass(ApplicationDevelopmentClassId, "IT 331", "Application Development", 207, "Maurice Oliver Dela Cruz"),
)

internal const val DefaultStudentId = "24-04698"
internal val academicSubjectIds = classes.map { it.id }.toSet()
private val defaultStudent = Student(DefaultStudentId, "Aaron Daniel L. Mercado")

private val meetings = listOf(
    meeting(HumanComputerInteractionClassId, 1, "07:00", "08:30", "OL"),
    meeting(ContemporaryClassId, 1, "08:30", "10:00", "OL"),
    meeting(DataAnalysisClassId, 1, "12:00", "13:30", "OL"),
    meeting(AutomataClassId, 1, "13:30", "15:00", "OL"),
    meeting(ContemporaryClassId, 2, "07:00", "08:30", "103"),
    meeting(AutomataClassId, 2, "08:30", "10:00", "103"),
    meeting(HumanComputerInteractionClassId, 2, "10:00", "11:30", "104"),
    meeting(MobileComputingClassId, 2, "13:00", "16:00", "LAB 3"),
    meeting(ApplicationDevelopmentClassId, 3, "07:00", "10:00", "ITL"),
    meeting(WebSystemsClassId, 3, "10:00", "13:00", "ITL"),
    meeting(DataAnalysisClassId, 3, "14:30", "16:00", "101"),
    meeting(WebSystemsClassId, 4, "07:00", "09:00", "OL"),
    meeting(ApplicationDevelopmentClassId, 4, "09:00", "11:00", "OL"),
    meeting(MobileComputingClassId, 4, "14:00", "16:00", "OL"),
)

internal suspend fun TallyDatabase.seedAcademicCatalog() = withTransaction {
    val dao = academicCatalogDao()
    // The marker and all catalog rows commit together. Later launches preserve user data.
    if (dao.findProfessor(DemoTeacherId) == null) {
        dao.insertProfessors(classes.map {
            TeacherProfile(it.professorId, it.professorName, employeeId = "", department = "")
        })
        dao.insertMissingSubjects(classes.map { course ->
            val firstMeeting = meetings.first { it.subjectId == course.id }
            Subject(
                id = course.id,
                code = course.code,
                name = course.title,
                section = if (course.id == MobileComputingClassId) MobileComputingSection else "",
                weekday = firstMeeting.weekday,
                startsAt = firstMeeting.startsAt,
                endsAt = firstMeeting.endsAt,
                teacherId = course.professorId,
                predefined = true,
            )
        })
        dao.insertMeetings(meetings)
    } else {
        dao.fillMissingSubjectSection(MobileComputingClassId, MobileComputingSection)
    }
    dao.insertStudent(defaultStudent)
    dao.insertMissingEnrollments(classes.map { Enrollment(it.id, DefaultStudentId) })
}

private fun meeting(subjectId: Long, weekday: Int, start: String, end: String, room: String = "") =
    WeeklyClassMeeting(
        subjectId, weekday, LocalTime.parse(start).toSecondOfDay() / 60,
        LocalTime.parse(end).toSecondOfDay() / 60, room,
    )
