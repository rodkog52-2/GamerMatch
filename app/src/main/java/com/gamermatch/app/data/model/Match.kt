package com.gamermatch.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Match(
    @DocumentId
    val matchId: String = "",
    val challengerId: String = "",
    val challengerName: String = "",
    val opponentId: String = "",
    val opponentName: String = "",
    val status: String = STATUS_PENDING,
    val winnerId: String? = null,
    val reportedBy: String? = null,
    val challengerScore: Int? = null,
    val opponentScore: Int? = null,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    val completedAt: Timestamp? = null
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_ACCEPTED = "accepted"
        const val STATUS_DECLINED = "declined"
        const val STATUS_COMPLETED = "completed"
        const val STATUS_DISPUTED = "disputed"
    }
}
