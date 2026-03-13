package com.gamermatch.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class User(
    @DocumentId
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val gamerTag: String = "",
    val wins: Int = 0,
    val losses: Int = 0,
    val fcmToken: String = "",
    @ServerTimestamp
    val createdAt: Timestamp? = null
)
