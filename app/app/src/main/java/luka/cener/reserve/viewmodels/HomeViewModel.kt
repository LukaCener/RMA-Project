package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.data.DataRepository

class HomeViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo.asStateFlow()

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _initializationError = MutableStateFlow<String?>(null)
    val initializationError: StateFlow<String?> = _initializationError.asStateFlow()

    init {
        initializeApp()
    }

    private fun initializeApp() {
        viewModelScope.launch {
            try {
                val resetResult = dataRepository.checkAndResetAllClubsForNewDay()

                if (resetResult.isFailure) {
                    _initializationError.value = "Failed to initialize reservations: ${resetResult.exceptionOrNull()?.message}"
                    return@launch
                }

                checkIfLoggedIn()

            } catch (e: Exception) {
                _initializationError.value = "Failed to initialize app: ${e.message}"
            } finally {
                _isInitializing.value = false
            }
        }
    }

    private fun checkIfLoggedIn() {
        if (dataRepository.isUserLoggedIn()) {
            _navigateTo.value = "map"
        }
    }

    fun onLoginClick() {
        if (!_isInitializing.value) {
            _navigateTo.value = "login"
        }
    }

    fun onSignUpClick() {
        if (!_isInitializing.value) {
            _navigateTo.value = "signup"
        }
    }

    fun resetNavigation() {
        _navigateTo.value = null
    }

    fun retryInitialization() {
        _initializationError.value = null
        _isInitializing.value = true
        initializeApp()
    }
}