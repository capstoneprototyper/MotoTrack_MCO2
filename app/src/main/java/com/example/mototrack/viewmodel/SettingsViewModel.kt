package com.example.mototrack.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EmergencyContact(
    val name: String = "",
    val number: String = ""
)

data class MotorcycleInfo(
    val owner: String = "",
    val plateNo: String = "",
    val unitModel: String = "",
    val color: String = ""
)

data class UserProfileState(
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val motorcycleInfo: MotorcycleInfo = MotorcycleInfo(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoggedOut: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(UserProfileState())
    val uiState: StateFlow<UserProfileState> = _uiState.asStateFlow()

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                loadUserData()
            }
        }
    }

    private fun loadUserData() {
        val user = auth.currentUser
        if (user != null) {
            firestore.collection("Users").document(user.uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        try {
                            val contactsListRaw = document.get("emergencyContacts") as? List<Map<String, Any>> ?: emptyList()
                            val contacts = contactsListRaw.map {
                                EmergencyContact(
                                    name = it["name"]?.toString() ?: "",
                                    number = it["number"]?.toString() ?: ""
                                )
                            }

                            val detailsRaw = document.get("motorcycleDetails") as? Map<String, Any>
                            val motorcycleInfo = if (detailsRaw != null) {
                                MotorcycleInfo(
                                    owner = detailsRaw["owner"]?.toString() ?: "",
                                    plateNo = detailsRaw["plateNo"]?.toString() ?: "",
                                    unitModel = detailsRaw["unitModel"]?.toString() ?: "",
                                    color = detailsRaw["color"]?.toString() ?: ""
                                )
                            } else {
                                MotorcycleInfo()
                            }

                            _uiState.update {
                                it.copy(
                                    emergencyContacts = contacts,
                                    motorcycleInfo = motorcycleInfo
                                )
                            }
                        } catch (e: Exception) {
                            _uiState.update { state -> state.copy(errorMessage = "Failed to parse data.") }
                        }
                    }
                }
                .addOnFailureListener {
                    _uiState.update { state -> state.copy(errorMessage = "Failed to load user data.") }
                }
        }
    }

    private fun saveContactsToFirestore(contacts: List<EmergencyContact>) {
        val user = auth.currentUser ?: return
        val contactsToSave = contacts.map {
            mapOf("name" to it.name, "number" to it.number)
        }

        firestore.collection("Users").document(user.uid)
            .set(mapOf("emergencyContacts" to contactsToSave), SetOptions.merge())
            .addOnFailureListener {
                _uiState.update { state -> state.copy(errorMessage = "Failed to update contacts.") }
            }
    }

    fun addEmergencyContact(name: String, number: String) {
        val newContact = EmergencyContact(name, number)
        val currentContacts = _uiState.value.emergencyContacts.toMutableList()
        currentContacts.add(newContact)

        _uiState.update { it.copy(emergencyContacts = currentContacts) }
        saveContactsToFirestore(currentContacts)
    }

    fun editEmergencyContact(oldContact: EmergencyContact, newName: String, newNumber: String) {
        val currentContacts = _uiState.value.emergencyContacts.toMutableList()
        val index = currentContacts.indexOf(oldContact)

        if (index != -1) {
            currentContacts[index] = EmergencyContact(name = newName, number = newNumber)
            _uiState.update { it.copy(emergencyContacts = currentContacts) }
            saveContactsToFirestore(currentContacts)
        }
    }

    fun deleteEmergencyContact(contact: EmergencyContact) {
        val currentContacts = _uiState.value.emergencyContacts.toMutableList()
        currentContacts.remove(contact)

        _uiState.update { it.copy(emergencyContacts = currentContacts) }
        saveContactsToFirestore(currentContacts)
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearTrackingLogs(onSuccess: () -> Unit) {
        val user = auth.currentUser

        if (user != null) {
            viewModelScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val scriptUrl = "https://script.google.com/macros/s/AKfycby5pFvESnJRk0zdLqDqOZ3_ob1ROxqzhSionWot-dkQCEKZOhdxm_IoynRR9l1-bUkSQg/exec?action=clear"

                        val url = java.net.URL(scriptUrl)
                        val connection = url.openConnection() as java.net.HttpURLConnection
                        connection.requestMethod = "GET"

                        connection.connect()

                        val responseCode = connection.responseCode
                        if (responseCode != 200) {
                            throw Exception("Failed with server code: $responseCode")
                        }
                        connection.disconnect()
                    }
                    withContext(Dispatchers.Main) {
                        onSuccess()
                    }

                } catch (e: Exception) {
                    _uiState.update { it.copy(errorMessage = "Failed to clear logs: ${e.message}") }
                }
            }
        } else {
            _uiState.update { it.copy(errorMessage = "User not logged in.") }
        }
    }

    fun logout() {
        auth.signOut()
        _uiState.update { UserProfileState(isLoggedOut = true) }
    }
}