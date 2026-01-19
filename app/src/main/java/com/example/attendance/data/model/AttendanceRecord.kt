package com.example.attendance.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

enum class AttendanceStatus {
    PRESENT, LATE
}

data class AttendanceRecord(
    @DocumentId
    val id: String = "",
    val sessionId: String = "",
    val classId: String = "",
    val studentEmail: String = "",
    val studentName: String = "",
    val markedAt: Timestamp = Timestamp.now(),
    val status: String = AttendanceStatus.PRESENT.name
)
