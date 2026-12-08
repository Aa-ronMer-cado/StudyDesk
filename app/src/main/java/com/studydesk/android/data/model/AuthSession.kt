package com.studydesk.android.data.model

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AuthSession {
    val uid: String

    @Serializable
    data class Teacher(override val uid: String, val attendanceOwnerUid: String = uid) : AuthSession

    @Serializable
    data class Student(override val uid: String, val studentId: String) : AuthSession
}
