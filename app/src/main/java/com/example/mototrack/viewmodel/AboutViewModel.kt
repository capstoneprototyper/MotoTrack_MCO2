package com.example.mototrack.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AboutData(
    val appName: String = "MotoTrack",
    val version: String = "VERSION 1.0.0",
    val description: String = "MotoTrack is an Internet-of-Things (IoT) motorcycle anti-theft system powered by an ESP8266 microcontroller. It uses a GPS module to detect and track the real-time location of the motorcycle.",
    val website: String = "github.com/capstoneprototyper",
    val email: String = "quizanbridget@gmail.com",
    val copyright: String = "© 2026 MotoTrack Technologies. All rights reserved."
)

data class MotorcycleData(
    var owner: String = "",
    var plateNo: String = "",
    var unitModel: String = "",
    var color: String = ""
)

class AboutViewModel : ViewModel() {
    private val _aboutState = MutableStateFlow(AboutData())
    val aboutState: StateFlow<AboutData> = _aboutState.asStateFlow()

    private val _motorcycleState = MutableStateFlow(MotorcycleData())
    val motorcycleState: StateFlow<MotorcycleData> = _motorcycleState.asStateFlow()

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                loadMotorcycleDetails()
            } else {
                _motorcycleState.value = MotorcycleData()
            }
        }
    }

    private fun loadMotorcycleDetails() {
        val user = auth.currentUser ?: return

        firestore.collection("Users").document(user.uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    try {
                        val detailsRaw = document.get("motorcycleDetails") as? Map<String, Any>
                        if (detailsRaw != null) {
                            val data = MotorcycleData(
                                owner = detailsRaw["owner"]?.toString() ?: "",
                                plateNo = detailsRaw["plateNo"]?.toString() ?: "",
                                unitModel = detailsRaw["unitModel"]?.toString() ?: "",
                                color = detailsRaw["color"]?.toString() ?: ""
                            )
                            _motorcycleState.value = data
                        }
                    } catch (e: Exception) {
                        Log.e("AboutViewModel", "Failed to parse motorcycle details.", e)
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.e("AboutViewModel", "Failed to load motorcycle details.", error)
            }
    }

    fun saveMotorcycleDetails(data: MotorcycleData) {
        val user = auth.currentUser ?: return

        _motorcycleState.value = data

        val detailsMap = mapOf(
            "owner" to data.owner,
            "plateNo" to data.plateNo,
            "unitModel" to data.unitModel,
            "color" to data.color
        )

        firestore.collection("Users").document(user.uid)
            .set(mapOf("motorcycleDetails" to detailsMap), SetOptions.merge())
            .addOnSuccessListener {
                Log.d("AboutViewModel", "Successfully saved motorcycle details to Firestore.")
            }
            .addOnFailureListener { error ->
                Log.e("AboutViewModel", "Failed to save motorcycle details.", error)
            }
    }
}