package com.example.mototrack.viewmodel

import android.content.Context
import android.location.Geocoder
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mototrack.data.network.GasApiService
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HistoryItemUI(
    val latitude: Double,
    val longitude: Double,
    val timestamp: String,
    val address: String
)

class HistoryViewModel(private val context: Context) : ViewModel() {
    private val _historyList = MutableStateFlow<List<HistoryItemUI>>(emptyList())
    val historyList: StateFlow<List<HistoryItemUI>> = _historyList.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var isFetching = false
    private var hasLoadedOnce = false
    private val addressCache = ConcurrentHashMap<String, String>()

    private val gson = GsonBuilder().setLenient().create()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val apiService = Retrofit.Builder()
        .baseUrl("https://script.google.com/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(GasApiService::class.java)

    init {
        fetchHistory()
    }

    fun fetchHistory() {
        if (isFetching) return
        viewModelScope.launch {
            isFetching = true
            val showLoading = !hasLoadedOnce
            if (showLoading) {
                _isLoading.value = true
                _errorMessage.value = null
            }
            try {
                val rawHistory = apiService.getHistory("true")

                if (rawHistory.isNotEmpty()) {
                    val processedList = withContext(Dispatchers.IO) {
                        rawHistory.map { record ->
                            val cacheKey = "${record.lat},${record.lon}"
                            val address = addressCache[cacheKey] ?: getAddressFromLatLng(record.lat, record.lon).also { resolved ->
                                if (resolved != "Unknown Location") {
                                    addressCache[cacheKey] = resolved
                                }
                            }
                            HistoryItemUI(
                                latitude = record.lat,
                                longitude = record.lon,
                                timestamp = record.date,
                                address = address
                            )
                        }
                    }
                    _historyList.value = processedList
                } else {
                    _historyList.value = emptyList()
                }
                _errorMessage.value = null
            } catch (e: Exception) {
                val errorMsg = e.localizedMessage ?: e.toString()
                Log.e("HistoryViewModel", "API Error: $errorMsg", e)
                if (_historyList.value.isEmpty()) {
                    _errorMessage.value = errorMsg
                }
            } finally {
                hasLoadedOnce = true
                _isLoading.value = false
                isFetching = false
            }
        }
    }

    private fun getAddressFromLatLng(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val city = address.locality ?: address.subAdminArea ?: "Unknown Area"
                val feature = address.featureName ?: address.thoroughfare ?: ""
                if (feature.isNotEmpty() && feature != city) "$feature, $city" else city
            } else {
                "Unknown Location"
            }
        } catch (e: Exception) {
            "Unknown Location"
        }
    }
}