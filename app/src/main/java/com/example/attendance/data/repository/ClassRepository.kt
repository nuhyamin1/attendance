package com.example.attendance.data.repository

import com.example.attendance.data.model.Class
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ClassRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val classesCollection = firestore.collection("classes")
    
    fun getClasses(): Flow<List<Class>> = callbackFlow {
        val userId = auth.currentUser?.uid ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        // Simple query without ordering to avoid needing a composite index
        val listener = classesCollection
            .whereEqualTo("teacherId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Log error but don't crash - just return empty list
                    android.util.Log.e("ClassRepository", "Error loading classes", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                val classes = snapshot?.toObjects(Class::class.java)
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(classes)
            }
        
        awaitClose { listener.remove() }
    }
    
    suspend fun addClass(name: String, description: String): Result<Class> {
        return try {
            val userId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            
            val newClass = Class(
                name = name,
                description = description,
                teacherId = userId,
                createdAt = Timestamp.now()
            )
            
            val docRef = classesCollection.add(newClass).await()
            Result.success(newClass.copy(id = docRef.id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateClass(classId: String, name: String, description: String): Result<Unit> {
        return try {
            classesCollection.document(classId).update(
                mapOf(
                    "name" to name,
                    "description" to description
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deleteClass(classId: String): Result<Unit> {
        return try {
            classesCollection.document(classId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getClassById(classId: String): Class? {
        return try {
            classesCollection.document(classId).get().await().toObject(Class::class.java)
        } catch (e: Exception) {
            null
        }
    }
}
