package com.gamermatch.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamermatch.app.data.model.Match
import com.gamermatch.app.data.repository.AuthRepository
import com.gamermatch.app.data.repository.MatchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val matchRepository: MatchRepository
) : ViewModel() {

    private val uid: String get() = authRepository.currentUser?.uid ?: ""

    private val _incomingRequests = MutableStateFlow<List<Match>>(emptyList())
    val incomingRequests: StateFlow<List<Match>> = _incomingRequests.asStateFlow()

    private val _myMatches = MutableStateFlow<List<Match>>(emptyList())
    val myMatches: StateFlow<List<Match>> = _myMatches.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        observeIncoming()
        observeMyMatches()
    }

    private fun observeIncoming() {
        viewModelScope.launch {
            matchRepository.observeIncomingRequests(uid).collect { matches ->
                _incomingRequests.value = matches
            }
        }
    }

    private fun observeMyMatches() {
        viewModelScope.launch {
            combine(
                matchRepository.observeUserMatches(uid),
                matchRepository.observeOpponentMatches(uid)
            ) { challengerMatches, opponentMatches ->
                (challengerMatches + opponentMatches)
                    .distinctBy { it.matchId }
                    .sortedByDescending { it.createdAt }
            }.collect { merged ->
                _myMatches.value = merged
            }
        }
    }

    fun acceptMatch(matchId: String) {
        viewModelScope.launch {
            try {
                matchRepository.acceptMatch(matchId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun declineMatch(matchId: String) {
        viewModelScope.launch {
            try {
                matchRepository.declineMatch(matchId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
