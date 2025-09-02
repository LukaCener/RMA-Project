package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import luka.cener.reserve.models.Club
import luka.cener.reserve.data.DataRepository

class SearchViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    private val _clubs = MutableStateFlow<List<Club>>(emptyList())

    private val _filteredClubs = MutableStateFlow<List<Club>>(emptyList())
    val filteredClubs: StateFlow<List<Club>> = _filteredClubs.asStateFlow()

    private val _selectedCity = MutableStateFlow<String?>("All cities")
    val selectedCity: StateFlow<String?> = _selectedCity.asStateFlow()

    val uniqueCities: List<String>
        get() = _clubs.value.map { it.city }.distinct().sorted()

    init {
        loadClubs()
    }

    private fun loadClubs() {
        viewModelScope.launch {
            try {
                val clubsList = dataRepository.getClubs()
                _clubs.value = clubsList
                filterClubsByCity()
            } catch (e: Exception) {
                println("Error loading clubs: ${e.message}")
                _clubs.value = emptyList()
            }
        }
    }

    fun filterClubs(query: String) {
        val currentClubs = if (_selectedCity.value == "All cities" || _selectedCity.value == null) {
            _clubs.value
        } else {
            _clubs.value.filter { it.city == _selectedCity.value }
        }

        _filteredClubs.value = if (query.isBlank()) {
            currentClubs
        } else {
            currentClubs.filter { club ->
                club.name.contains(query, ignoreCase = true) ||
                        club.address.contains(query, ignoreCase = true) ||
                        club.city.contains(query, ignoreCase = true)
            }
        }
    }

    fun setCity(city: String) {
        _selectedCity.value = city
        filterClubsByCity()
    }

    private fun filterClubsByCity() {
        _filteredClubs.value = if (_selectedCity.value == "All cities" || _selectedCity.value == null) {
            _clubs.value
        } else {
            _clubs.value.filter { it.city == _selectedCity.value }
        }
    }
}