package com.gamermatch.app.ui.gamertag

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamermatch.app.data.repository.AuthRepository
import com.gamermatch.app.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GamerTagViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun setGamerTag(tag: String, onComplete: () -> Unit) {
        val trimmed = tag.trim()
        if (trimmed.length < 3) {
            _error.value = "Gamer tag must be at least 3 characters"
            return
        }
        if (trimmed.length > 20) {
            _error.value = "Gamer tag must be 20 characters or less"
            return
        }
        if (!trimmed.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            _error.value = "Only letters, numbers, and underscores allowed"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val lowerTag = trimmed.lowercase()
                if (userRepository.isGamerTagTaken(lowerTag)) {
                    _error.value = "That gamer tag is already taken"
                    return@launch
                }
                val firebaseUser = authRepository.currentUser
                    ?: throw IllegalStateException("Not signed in")
                userRepository.createUser(firebaseUser, lowerTag)
                onComplete()
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to set gamer tag"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
