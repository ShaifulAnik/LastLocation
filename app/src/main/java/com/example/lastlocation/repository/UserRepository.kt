package com.example.lastlocation.repository

import com.example.lastlocation.data.AppUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class UserRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Save user info to Cloud Firestore
    suspend fun saveUserData(user: AppUser): Boolean {
        return try {
            db.collection("AppUsers").document(user.userId).set(user).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    // Fetch all saved users from Cloud Firestore
    suspend fun getAllUsers(): List<AppUser> {
        return try {
            val snapshot = db.collection("AppUsers").get().await()
            snapshot.toObjects(AppUser::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Update display name
    suspend fun updateDisplayName(userId: String, name: String): Boolean {
        return try {
            db.collection("AppUsers").document(userId).update("displayName", name).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getCurrentUserId(): String? = auth.currentUser?.uid
}