package com.gamermatch.app.ui.matchdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamermatch.app.data.model.Match
import com.gamermatch.app.data.repository.AuthRepository
import com.gamermatch.app.data.repository.MatchRepository
import com.gamermatch.app.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MatchDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val matchRepository: MatchRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val matchId: String = savedStateHandle.get<String>("matchId") ?: ""
    val uid: String get() = authRepository.currentUser?.uid ?: ""

    private val _match = MutableStateFlow<Match?>(null)
    val match: StateFlow<Match?> = _match.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        observeMatch()
    }

    private fun observeMatch() {
        viewModelScope.launch {
            matchRepository.observeMatch(matchId).collect { match ->
                _match.value = match
            }
        }
    }

    fun acceptMatch() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                matchRepository.acceptMatch(matchId)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun declineMatch() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                matchRepository.declineMatch(matchId)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun reportScore(
        winnerId: String,
        challengerScore: Int,
        opponentScore: Int
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                matchRepository.reportScore(
                    matchId = matchId,
                    reportedByUid = uid,
                    winnerId = winnerId,
                    challengerScore = challengerScore,
                    opponentScore = opponentScore
                )
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun confirmResult() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val m = _match.value ?: return@launch
                matchRepository.confirmResult(matchId)
                // Update win/loss counters
                val winnerId = m.winnerId ?: return@launch
                val loserId = if (winnerId == m.challengerId) m.opponentId else m.challengerId
                userRepository.incrementWins(winnerId)
                userRepository.incrementLosses(loserId)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun disputeResult() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                matchRepository.disputeResult(matchId)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
