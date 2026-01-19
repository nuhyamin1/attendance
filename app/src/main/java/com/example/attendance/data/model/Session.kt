package com.example.attendance.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class Session(
    @DocumentId
    val id: String = "",
    val classId: String = "",
    val className: String = "",
    val teacherId: String = "",
    val createdAt: Timestamp = Timestamp.now(),
    val expiresAt: Timestamp = Timestamp.now(),
    val graceExpiresAt: Timestamp = Timestamp.now(),
    val isActive: Boolean = true
)
