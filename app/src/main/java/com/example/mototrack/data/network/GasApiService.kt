package com.example.mototrack.data.network

import com.example.mototrack.viewmodel.LocationData
import retrofit2.http.GET
import retrofit2.http.Query

data class HistoryRecord(
    val lat: Double,
    val lon: Double,
    val date: String
)

interface GasApiService {
    @GET("https://script.google.com/macros/s/AKfycby5pFvESnJRk0zdLqDqOZ3_ob1ROxqzhSionWot-dkQCEKZOhdxm_IoynRR9l1-bUkSQg/exec")
    suspend fun getLocation(): LocationData

    @GET("https://script.google.com/macros/s/AKfycby5pFvESnJRk0zdLqDqOZ3_ob1ROxqzhSionWot-dkQCEKZOhdxm_IoynRR9l1-bUkSQg/exec")
    suspend fun getHistory(@Query("history") history: String = "true"): List<HistoryRecord>
}