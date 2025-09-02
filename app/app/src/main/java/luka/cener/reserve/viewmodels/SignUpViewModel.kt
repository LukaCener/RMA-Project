package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.data.DataRepository
import luka.cener.reserve.models.User

class SignUpViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    var name = MutableStateFlow("")
        private set
    var surname = MutableStateFlow("")
        private set
    var email = MutableStateFlow("")
        private set
    var password = MutableStateFlow("")
        private set
    var repeatPassword = MutableStateFlow("")
        private set

    private val _isPasswordVisible = MutableStateFlow(false)
    val isPasswordVisible: StateFlow<Boolean> = _isPasswordVisible

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _success = MutableStateFlow<String?>(null)
    val success: StateFlow<String?> = _success

    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo

    fun onNameChange(value: String) { name.value = value }
    fun onSurnameChange(value: String) { surname.value = value }
    fun onEmailChange(value: String) { email.value = value }
    fun onPasswordChange(value: String) { password.value = value }
    fun onRepeatPasswordChange(value: String) { repeatPassword.value = value }

    fun togglePasswordVisibility() {
        _isPasswordVisible.value = !_isPasswordVisible.value
    }

    fun onSignUpClick() {
        viewModelScope.launch {
            _error.value = null
            _success.value = null

            if (name.value.isBlank() || surname.value.isBlank() || email.value.isBlank() ||
                password.value.isBlank() || repeatPassword.value.isBlank()) {
                _error.value = "All fields are required"
                return@launch
            }
            if (password.value != repeatPassword.value) {
                _error.value = "Passwords do not match"
                return@launch
            }

            val signUpResult = dataRepository.signUp(email.value.trim(), password.value)
            if (signUpResult.isSuccess) {
                val user = User(
                    uid = dataRepository.getCurrentUserId() ?: "",
                    name = name.value,
                    surname = surname.value,
                    email = email.value.trim()
                )
                val profileResult = dataRepository.createUserProfile(user)
                if (profileResult.isSuccess) {
                    _success.value = "Signup successful!"
                    name.value = ""
                    surname.value = ""
                    email.value = ""
                    password.value = ""
                    repeatPassword.value = ""
                } else {
                    _error.value = profileResult.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
                    dataRepository.signOut()
                }
            } else {
                _error.value = signUpResult.exceptionOrNull()?.localizedMessage ?: "Signup failed"
            }
        }
    }

    fun onGoHome() {
        _navigateTo.value = "home"
    }

    fun resetNavigation() {
        _navigateTo.value = null
    }
}