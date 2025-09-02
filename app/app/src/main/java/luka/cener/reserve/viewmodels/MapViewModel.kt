package luka.cener.reserve.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import luka.cener.reserve.data.DataRepository
import luka.cener.reserve.models.Club

class MapViewModel(
    private val dataRepository: DataRepository = DataRepository()
) : ViewModel() {

    val cameraPositionState = CameraPositionState().apply {
        position = CameraPosition.fromLatLngZoom(LatLng(44.4473, 16.43), 6.5f)
    }

    private val _selectedCity = MutableStateFlow("All cities")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _clubs = MutableStateFlow<List<Club>>(emptyList())
    val clubs: StateFlow<List<Club>> = _clubs.asStateFlow()

    private val _uniqueCities = MutableStateFlow<List<String>>(emptyList())
    val uniqueCities: StateFlow<List<String>> = _uniqueCities.asStateFlow()

    private val _selectedClub = MutableStateFlow<Club?>(null)
    val selectedClub: StateFlow<Club?> = _selectedClub.asStateFlow()

    private val _showClubDialog = MutableStateFlow(false)
    val showClubDialog: StateFlow<Boolean> = _showClubDialog.asStateFlow()

    private var cameraAnimationJob: Job? = null

    init {
        fetchClubs()
    }

    private fun fetchClubs() {
        viewModelScope.launch {
            val fetchedClubs = dataRepository.getClubs()
            _clubs.value = fetchedClubs
            _uniqueCities.value = listOf("All cities") + fetchedClubs.map { it.city }.distinct()
            updateMapBasedOnCity()
        }
    }

    fun setCity(city: String) {
        _selectedCity.value = city
        updateMapBasedOnCity()
    }

    fun onMarkerClick(club: Club) {
        _selectedClub.value = club
        _showClubDialog.value = true
        zoomToClub(club)
    }

    fun hideClubDialog() {
        _showClubDialog.value = false
        _selectedClub.value = null
    }

    private fun updateMapBasedOnCity() {
        val city = _selectedCity.value
        val relevantClubs = if (city == "All cities") _clubs.value else _clubs.value.filter { it.city == city }

        if (relevantClubs.isNotEmpty()) {
            if (city == "All cities") {
                animateCameraTo(LatLng(44.4473, 16.43), 6.5f)
            } else {
                val avgLat = relevantClubs.map { it.latitude }.average()
                val avgLon = relevantClubs.map { it.longitude }.average()
                animateCameraTo(LatLng(avgLat, avgLon), 10f)
            }
        }
    }

    private fun zoomToClub(club: Club) {
        animateCameraTo(LatLng(club.latitude, club.longitude), 15f)
    }

    private fun animateCameraTo(target: LatLng, zoom: Float) {
        cameraAnimationJob?.cancel()

        cameraAnimationJob = viewModelScope.launch {
            try {
                delay(50)
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(target, zoom),
                    durationMs = 1000
                )
            } catch (_: Exception) {
                try {
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(target, zoom)
                } catch (_: Exception) {
                }
            }
        }
    }
}