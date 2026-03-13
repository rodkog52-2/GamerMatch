package com.gamermatch.app.data.repository

import com.gamermatch.app.data.model.User
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val usersCollection = firestore.collection("users")

    suspend fun getUser(uid: String): User? {
        val doc = usersCollection.document(uid).get().await()
        return doc.toObject(User::class.java)
    }

    fun observeUser(uid: String): Flow<User?> = callbackFlow {
        val listener = usersCollection.document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(User::class.java))
            }
        awaitClose { listener.remove() }
    }

    suspend fun createUser(firebaseUser: FirebaseUser, gamerTag: String) {
        val user = User(
            uid = firebaseUser.uid,
            displayName = firebaseUser.displayName ?: "",
            photoUrl = firebaseUser.photoUrl?.toString(),
            gamerTag = gamerTag,
            wins = 0,
            losses = 0,
            createdAt = Timestamp.now()
        )
        usersCollection.document(firebaseUser.uid).set(user).await()
    }

    suspend fun updateFcmToken(uid: String, token: String) {
        usersCollection.document(uid).update("fcmToken", token).await()
    }

    suspend fun isGamerTagTaken(gamerTag: String): Boolean {
        val result = usersCollection
            .whereEqualTo("gamerTag", gamerTag)
            .limit(1)
            .get()
            .await()
        return !result.isEmpty
    }

    suspend fun searchByGamerTag(query: String): List<User> {
        if (query.isBlank()) return emptyList()
        val end = query + "\uf8ff"
        val result = usersCollection
            .whereGreaterThanOrEqualTo("gamerTag", query)
            .whereLessThanOrEqualTo("gamerTag", end)
            .limit(20)
            .get()
            .await()
        return result.toObjects(User::class.java)
    }

    suspend fun incrementWins(uid: String) {
        firestore.runTransaction { transaction ->
            val ref = usersCollection.document(uid)
            val snapshot = transaction.get(ref)
            val currentWins = snapshot.getLong("wins") ?: 0
            transaction.update(ref, "wins", currentWins + 1)
        }.await()
    }

    suspend fun incrementLosses(uid: String) {
        firestore.runTransaction { transaction ->
            val ref = usersCollection.document(uid)
            val snapshot = transaction.get(ref)
            val currentLosses = snapshot.getLong("losses") ?: 0
            transaction.update(ref, "losses", currentLosses + 1)
        }.await()
    }
}
