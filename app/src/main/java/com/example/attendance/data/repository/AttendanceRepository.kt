package com.example.attendance.data.repository

import com.example.attendance.data.model.AttendanceRecord
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AttendanceRepository {
    private val firestore = FirebaseFirestore.getInstance()
    
    private fun getAttendanceCollection(sessionId: String) = 
        firestore.collection("attendance").document(sessionId).collection("records")
    
    fun getAttendanceForSession(sessionId: String): Flow<List<AttendanceRecord>> = callbackFlow {
        val listener = getAttendanceCollection(sessionId)
            .orderBy("markedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                val records = snapshot?.toObjects(AttendanceRecord::class.java) ?: emptyList()
                trySend(records)
            }
        
        awaitClose { listener.remove() }
    }
    
    suspend fun getAttendanceCount(sessionId: String): Int {
        return try {
            getAttendanceCollection(sessionId).get().await().size()
        } catch (e: Exception) {
            0
        }
    }
    
    suspend fun hasStudentMarkedAttendance(sessionId: String, studentEmail: String): Boolean {
        return try {
            val snapshot = getAttendanceCollection(sessionId)
                .whereEqualTo("studentEmail", studentEmail)
                .get()
                .await()
            !snapshot.isEmpty
        } catch (e: Exception) {
            false
        }
    }
}
