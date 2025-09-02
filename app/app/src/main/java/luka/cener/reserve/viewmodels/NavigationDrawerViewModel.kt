package luka.cener.reserve.viewmodels

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.data.DataRepository

class NavigationDrawerViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo

    private val _userName = mutableStateOf<String?>(null)
    val userName: String get() = _userName.value ?: "Name"

    private val _userSurname = mutableStateOf<String?>(null)
    val userSurname: String get() = _userSurname.value ?: "Surname"

    private val _userEmail = mutableStateOf<String?>(null)
    val userEmail: String get() = _userEmail.value ?: "user@example.com"

    init {
        loadUserData()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            val uid = dataRepository.getCurrentUserId()
            if (uid != null) {
                val result = dataRepository.getUserProfile(uid)
                result.onSuccess { user ->
                    _userName.value = user.name
                    _userSurname.value = user.surname
                    _userEmail.value = user.email
                }
            }
        }
    }

    fun navigateTo(route: String) {
        _navigateTo.value = route
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            dataRepository.signOut()
            _navigateTo.value = "home"
            _userName.value = null
            _userSurname.value = null
            _userEmail.value = null
        }
    }

    fun resetNavigation() {
        _navigateTo.value = null
    }
}