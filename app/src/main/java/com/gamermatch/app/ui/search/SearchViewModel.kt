package com.gamermatch.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamermatch.app.data.model.Match
import com.gamermatch.app.data.model.User
import com.gamermatch.app.data.repository.AuthRepository
import com.gamermatch.app.data.repository.MatchRepository
import com.gamermatch.app.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val matchRepository: MatchRepository
) : ViewModel() {

    private val uid: String get() = authRepository.currentUser?.uid ?: ""
    private val displayName: String get() = authRepository.currentUser?.displayName ?: ""

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow<List<User>>(emptyList())
    val results: StateFlow<List<User>> = _results.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _results.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(300) // debounce
            _isSearching.value = true
            try {
                val users = userRepository.searchByGamerTag(newQuery.lowercase())
                    .filter { it.uid != uid } // exclude self
                _results.value = users
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun challenge(opponent: User, onMatchCreated: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val match = Match(
                    challengerId = uid,
                    challengerName = displayName,
                    opponentId = opponent.uid,
                    opponentName = opponent.displayName
                )
                val matchId = matchRepository.createMatch(match)
                onMatchCreated(matchId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
