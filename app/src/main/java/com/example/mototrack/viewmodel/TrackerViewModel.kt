package com.example.mototrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class LocationData(
    val latitude: Double = 14.59950,
    val longitude: Double = 120.98420,
    val lastUpdated: String = "Just now"
)

interface GasApiService {
    @GET("exec")
    suspend fun getLocation(): LocationData
}

class TrackerViewModel : ViewModel() {
    private val _locationState = MutableStateFlow(LocationData())
    val locationState: StateFlow<LocationData> = _locationState.asStateFlow()

    private val apiService = Retrofit.Builder()
        .baseUrl("https://script.google.com/macros/s/AKfycby5pFvESnJRk0zdLqDqOZ3_ob1ROxqzhSionWot-dkQCEKZOhdxm_IoynRR9l1-bUkSQg/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(GasApiService::class.java)

    init {
        startFetchingLocation()
    }

    private fun startFetchingLocation() {
        viewModelScope.launch {
            while (true) {
                try {
                    val newLocation = apiService.getLocation()

                    if (newLocation.latitude != _locationState.value.latitude || newLocation.longitude != _locationState.value.longitude) {
                        _locationState.value = newLocation
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(10000)
            }
        }
    }
}