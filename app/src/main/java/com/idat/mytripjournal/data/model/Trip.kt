package com.idat.mytripjournal.data.model

data class Trip(
    var id: String = "",
    var uid: String = "",
    var title: String = "",
    var description: String = "",
    var city: String = "",
    var date: Long = System.currentTimeMillis(),
    var imageUrl: String = "",
    var createdAt: Long = 0L,
    var updatedAt: Long = 0L,
    var lat: Double? = null,
    var lng: Double? = null
)
