package com.example.attendance.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class Class(
    @DocumentId
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val teacherId: String = "",
    val createdAt: Timestamp = Timestamp.now()
)
