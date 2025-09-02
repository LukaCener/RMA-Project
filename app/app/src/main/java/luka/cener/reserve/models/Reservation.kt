package luka.cener.reserve.models

data class Reservation(
    val courtId: String = "",
    val date: String = "", // "DD.MM.YYYY"
    val startTime: String = "", // "HH:MM"
    val endTime: String = "", // "HH:MM"
    val status: String = "", // "available", "unavailable", "reserved", "my reservation"
    val userId: String = "",
    val userName: String = ""
)