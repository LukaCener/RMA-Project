package luka.cener.reserve.models

data class Club(
    val id: String = "",
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageUrl: String? = null
)