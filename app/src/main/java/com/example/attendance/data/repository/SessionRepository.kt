package com.example.attendance.data.repository

import android.util.Log
import com.example.attendance.data.model.Session
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class SessionRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val sessionsCollection = firestore.collection("sessions")
    
    fun getActiveSessions(): Flow<List<Session>> = callbackFlow {
        val userId = auth.currentUser?.uid ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        // Query without complex ordering to avoid index requirement
        val listener = sessionsCollection
            .whereEqualTo("teacherId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SessionRepository", "Error loading active sessions", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                val sessions = snapshot?.toObjects(Session::class.java)
                    ?.filter { it.isActive }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(sessions)
            }
        
        awaitClose { listener.remove() }
    }
    
    fun getSessionsByClass(classId: String): Flow<List<Session>> = callbackFlow {
        val listener = sessionsCollection
            .whereEqualTo("classId", classId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SessionRepository", "Error loading sessions by class", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                val sessions = snapshot?.toObjects(Session::class.java)
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(sessions)
            }
        
        awaitClose { listener.remove() }
    }
    
    fun getAllSessions(): Flow<List<Session>> = callbackFlow {
        val userId = auth.currentUser?.uid ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        val listener = sessionsCollection
            .whereEqualTo("teacherId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SessionRepository", "Error loading all sessions", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                val sessions = snapshot?.toObjects(Session::class.java)
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(sessions)
            }
        
        awaitClose { listener.remove() }
    }
    
    suspend fun createSession(
        classId: String,
        className: String,
        durationMinutes: Int,
        gracePeriodMinutes: Int
    ): Result<Session> {
        return try {
            val userId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            
            val now = Date()
            // Handle unlimited duration (-1) by setting expiry to 100 years in the future
            val expiresAt = if (durationMinutes == -1) {
                Date(now.time + 100L * 365 * 24 * 60 * 60 * 1000L)
            } else {
                Date(now.time + durationMinutes * 60 * 1000L)
            }
            val graceExpiresAt = Date(expiresAt.time + gracePeriodMinutes * 60 * 1000L)
            
            val session = Session(
                classId = classId,
                className = className,
                teacherId = userId,
                createdAt = Timestamp(now),
                expiresAt = Timestamp(expiresAt),
                graceExpiresAt = Timestamp(graceExpiresAt),
                isActive = true
            )
            
            val docRef = sessionsCollection.add(session).await()
            Result.success(session.copy(id = docRef.id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun endSession(sessionId: String): Result<Unit> {
        return try {
            sessionsCollection.document(sessionId).update("isActive", false).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deleteSession(sessionId: String): Result<Unit> {
        return try {
            // Delete attendance records first
            val attendanceRef = firestore.collection("attendance").document(sessionId)
            val records = attendanceRef.collection("records").get().await()
            for (doc in records.documents) {
                doc.reference.delete().await()
            }
            attendanceRef.delete().await()
            
            // Then delete the session
            sessionsCollection.document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deleteAllSessions(): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            val sessions = sessionsCollection.whereEqualTo("teacherId", userId).get().await()
            
            for (sessionDoc in sessions.documents) {
                deleteSession(sessionDoc.id)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getSessionById(sessionId: String): Session? {
        return try {
            sessionsCollection.document(sessionId).get().await().toObject(Session::class.java)
        } catch (e: Exception) {
            null
        }
    }
}
