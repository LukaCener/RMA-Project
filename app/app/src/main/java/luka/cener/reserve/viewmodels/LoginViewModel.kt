package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import luka.cener.reserve.data.DataRepository

class LoginViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    var email = MutableStateFlow("")
        private set

    var password = MutableStateFlow("")
        private set

    private val _isPasswordVisible = MutableStateFlow(false)
    val isPasswordVisible: StateFlow<Boolean> = _isPasswordVisible

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo

    fun onEmailChange(value: String) {
        email.value = value
    }

    fun onPasswordChange(value: String) {
        password.value = value
    }

    fun onLoginClick() {
        viewModelScope.launch {
            val result = dataRepository.signIn(email.value.trim(), password.value)
            if (result.isSuccess) {
                _navigateTo.value = "map"
            } else {
                _error.value = result.exceptionOrNull()?.localizedMessage ?: "Login failed"
            }
        }
    }

    fun onGoHome() {
        _navigateTo.value = "home"
    }

    fun resetNavigation() {
        _navigateTo.value = null
    }

    fun togglePasswordVisibility() {
        _isPasswordVisible.value = !_isPasswordVisible.value
    }
}