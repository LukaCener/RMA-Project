package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.data.DataRepository
import luka.cener.reserve.models.User

class ProfileViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    private val _user = MutableStateFlow(User())
    val user: StateFlow<User> = _user.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo.asStateFlow()

    private val _showDeleteDialog = MutableStateFlow(false)
    val showDeleteDialog: StateFlow<Boolean> = _showDeleteDialog.asStateFlow()

    private val _showEditDialog = MutableStateFlow(false)
    val showEditDialog: StateFlow<Boolean> = _showEditDialog.asStateFlow()

    init {
        loadUserProfile()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val uid = dataRepository.getCurrentUserId()
                if (uid != null) {
                    val result = dataRepository.getUserProfile(uid)
                    result.onSuccess { user ->
                        _user.value = user
                    }.onFailure { exception ->
                        _error.value = exception.message
                    }
                } else {
                    _error.value = "User not authenticated"
                    _navigateTo.value = "home"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateUserProfile(updatedUser: User, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val uid = dataRepository.getCurrentUserId()
                if (uid != null) {
                    if (updatedUser.email != _user.value.email) {
                        val emailCheckResult = dataRepository.isEmailAlreadyUsed(updatedUser.email)
                        emailCheckResult.onSuccess { isUsed ->
                            if (isUsed) {
                                onError("This email is already in use by another account")
                                _isLoading.value = false
                                return@launch
                            }
                        }.onFailure { exception ->
                            onError("Error checking email availability: ${exception.message}")
                            _isLoading.value = false
                            return@launch
                        }
                    }

                    if (updatedUser.email != _user.value.email) {
                        val authResult = dataRepository.updateAuthEmail(updatedUser.email)
                        authResult.onFailure { exception ->
                            onError("Failed to update email: ${exception.message}")
                            _isLoading.value = false
                            return@launch
                        }
                    }

                    val result = dataRepository.updateUserProfile(updatedUser)
                    result.onSuccess {
                        _user.value = updatedUser
                        _showEditDialog.value = false
                    }.onFailure { exception ->
                        onError(exception.message ?: "Failed to update profile")

                        if (updatedUser.email != _user.value.email) {
                            viewModelScope.launch {
                                dataRepository.updateAuthEmail(_user.value.email)
                            }
                        }
                    }
                } else {
                    _error.value = "User not authenticated"
                }
            } catch (e: Exception) {
                onError(e.message ?: "An unexpected error occurred")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = dataRepository.deleteAccount()
                result.onSuccess {
                    dataRepository.signOut()
                    _navigateTo.value = "home"
                }.onFailure { exception ->
                    _error.value = exception.message
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
                _showDeleteDialog.value = false
            }
        }
    }

    fun showDeleteDialog() {
        _showDeleteDialog.value = true
    }

    fun hideDeleteDialog() {
        _showDeleteDialog.value = false
    }

    fun showEditDialog() {
        _showEditDialog.value = true
    }

    fun hideEditDialog() {
        _showEditDialog.value = false
    }

    fun clearError() {
        _error.value = null
    }

    fun resetNavigation() {
        _navigateTo.value = null
    }
}