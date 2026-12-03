package com.example.recordatoriosapp.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreReminderRemoteDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userRemindersCollection(userId: String) = firestore
        .collection("users")
        .document(userId)
        .collection("reminders")

    suspend fun saveReminder(userId: String, reminder: CloudReminder): Result<Unit> {
        return try {
            userRemindersCollection(userId)
                .document(reminder.id)
                .set(reminder.copy(userId = userId))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        return try {
            userRemindersCollection(userId)
                .document(reminderId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRemindersOnce(userId: String): Result<List<CloudReminder>> {
        return try {
            val snapshot = userRemindersCollection(userId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(CloudReminder::class.java)
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeReminders(userId: String): Flow<List<CloudReminder>> = callbackFlow {
        val subscription = userRemindersCollection(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val reminders = snapshot
                    ?.documents
                    ?.mapNotNull { it.toObject(CloudReminder::class.java) }
                    ?: emptyList()
                trySend(reminders)
            }
        awaitClose { subscription.remove() }
    }
}