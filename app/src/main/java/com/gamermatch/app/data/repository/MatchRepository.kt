package com.gamermatch.app.data.repository

import com.gamermatch.app.data.model.Match
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MatchRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val matchesCollection = firestore.collection("matches")

    suspend fun createMatch(match: Match): String {
        val docRef = matchesCollection.document()
        val matchWithId = match.copy(matchId = docRef.id)
        docRef.set(matchWithId).await()
        return docRef.id
    }

    fun observeMatch(matchId: String): Flow<Match?> = callbackFlow {
        val listener = matchesCollection.document(matchId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(Match::class.java))
            }
        awaitClose { listener.remove() }
    }

    fun observeIncomingRequests(userId: String): Flow<List<Match>> = callbackFlow {
        val listener = matchesCollection
            .whereEqualTo("opponentId", userId)
            .whereEqualTo("status", Match.STATUS_PENDING)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val matches = snapshot?.toObjects(Match::class.java) ?: emptyList()
                trySend(matches)
            }
        awaitClose { listener.remove() }
    }

    fun observeUserMatches(userId: String): Flow<List<Match>> = callbackFlow {
        // Firestore doesn't support OR queries with whereIn on different fields,
        // so we listen to both and merge
        val challengerListener = matchesCollection
            .whereEqualTo("challengerId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val challengerMatches = snapshot?.toObjects(Match::class.java) ?: emptyList()
                trySend(challengerMatches)
            }

        // We use a separate query for opponent matches — the HomeViewModel merges them
        awaitClose { challengerListener.remove() }
    }

    fun observeOpponentMatches(userId: String): Flow<List<Match>> = callbackFlow {
        val opponentListener = matchesCollection
            .whereEqualTo("opponentId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val opponentMatches = snapshot?.toObjects(Match::class.java) ?: emptyList()
                trySend(opponentMatches)
            }
        awaitClose { opponentListener.remove() }
    }

    suspend fun acceptMatch(matchId: String) {
        matchesCollection.document(matchId)
            .update("status", Match.STATUS_ACCEPTED)
            .await()
    }

    suspend fun declineMatch(matchId: String) {
        matchesCollection.document(matchId)
            .update("status", Match.STATUS_DECLINED)
            .await()
    }

    suspend fun reportScore(
        matchId: String,
        reportedByUid: String,
        winnerId: String,
        challengerScore: Int,
        opponentScore: Int
    ) {
        matchesCollection.document(matchId).update(
            mapOf(
                "reportedBy" to reportedByUid,
                "winnerId" to winnerId,
                "challengerScore" to challengerScore,
                "opponentScore" to opponentScore
            )
        ).await()
    }

    suspend fun confirmResult(matchId: String) {
        matchesCollection.document(matchId).update(
            mapOf(
                "status" to Match.STATUS_COMPLETED,
                "completedAt" to Timestamp.now()
            )
        ).await()
    }

    suspend fun disputeResult(matchId: String) {
        matchesCollection.document(matchId).update(
            "status", Match.STATUS_DISPUTED
        ).await()
    }
}
