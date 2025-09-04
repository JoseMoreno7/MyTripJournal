package com.idat.mytripjournal.ui.home

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.idat.mytripjournal.data.repository.WeatherRepository
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {
    private val repo = WeatherRepository()
    val weatherText = MutableLiveData<String>()

    fun search(city: String) {
        if (city.isBlank()) {
            weatherText.value = "Ingresa una ciudad."
            return
        }
        weatherText.value = "Buscando clima de $city ..."
        viewModelScope.launch {
            try {
                val txt = repo.currentByCity(city)
                weatherText.postValue(txt)
            } catch (e: Exception) {
                weatherText.postValue("Error: ${e.localizedMessage ?: "desconocido"}")
            }
        }
    }
}
