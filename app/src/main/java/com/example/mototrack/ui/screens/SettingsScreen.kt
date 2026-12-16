package com.example.mototrack.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mototrack.viewmodel.EmergencyContact
import com.example.mototrack.viewmodel.MotorcycleInfo
import com.example.mototrack.viewmodel.SettingsViewModel
import com.example.mototrack.viewmodel.TrackerViewModel

@Composable
fun SettingsInterfaceScreen(
    viewModel: SettingsViewModel,
    trackerViewModel: TrackerViewModel,
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val locationState by trackerViewModel.locationState.collectAsState()
    val context = LocalContext.current

    var showClearLogsDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }

    var contactWithOptions by remember { mutableStateOf<EmergencyContact?>(null) }
    var contactToEdit by remember { mutableStateOf<EmergencyContact?>(null) }

    val googleAppsScriptUrl = "https://script.google.com/macros/s/AKfycby5pFvESnJRk0zdLqDqOZ3_ob1ROxqzhSionWot-dkQCEKZOhdxm_IoynRR9l1-bUkSQg/exec?export=csv"

    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) {
            onNavigateToLogin()
        }
    }

    Scaffold(
        containerColor = Color(0xFFF2F6F9)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            SettingsHeaderBanner()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item { Spacer(modifier = Modifier.height(24.dp)) }

                item {
                    EmergencyContactsCard(
                        contacts = uiState.emergencyContacts,
                        onAddClick = { showAddContactDialog = true },
                        onContactClick = { contact -> contactWithOptions = contact },
                        onMessageClick = { contactNumber ->
                            val cleanNumber = contactNumber.replace(Regex("[^0-9+]"), "")
                            val message = getEmergencyMessage(
                                latitude = locationState.latitude,
                                longitude = locationState.longitude,
                                lastUpdated = locationState.lastUpdated,
                                motorcycleInfo = uiState.motorcycleInfo
                            )

                            try {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("smsto:$cleanNumber")
                                    putExtra("sms_body", message)
                                    putExtra(Intent.EXTRA_TEXT, message)
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                try {
                                    val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                                        data = Uri.parse("sms:$cleanNumber")
                                        putExtra("sms_body", message)
                                        putExtra(Intent.EXTRA_TEXT, message)
                                    }
                                    context.startActivity(fallbackIntent)
                                } catch (e2: Exception) {
                                    Toast.makeText(context, "No messaging app installed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onCallClick = { contactNumber ->
                            val cleanNumber = contactNumber.replace(Regex("[^0-9+]"), "")
                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:$cleanNumber")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dialer app not found", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                item {
                    ActionsCard(
                        onClearLogsClick = { showClearLogsDialog = true },
                        onExportCsvClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(googleAppsScriptUrl))
                            context.startActivity(intent)
                            Toast.makeText(context, "Exporting CSV...", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(32.dp)) }
                item { LogoutButton(onLogoutClick = { showLogoutDialog = true }) }
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }

    if (showAddContactDialog) {
        AddEmergencyContactDialog(
            onDismiss = { showAddContactDialog = false },
            onSave = { name, number ->
                viewModel.addEmergencyContact(name, number)
                showAddContactDialog = false
                Toast.makeText(context, "Contact Added", Toast.LENGTH_SHORT).show()
            }
        )
    }

    contactWithOptions?.let { contact ->
        ContactOptionsDialog(
            contactName = contact.name,
            onDismiss = { contactWithOptions = null },
            onEdit = {
                contactToEdit = contact
                contactWithOptions = null
            },
            onDelete = {
                viewModel.deleteEmergencyContact(contact)
                contactWithOptions = null
                Toast.makeText(context, "Contact Deleted", Toast.LENGTH_SHORT).show()
            }
        )
    }

    contactToEdit?.let { contact ->
        EditEmergencyContactDialog(
            initialName = contact.name,
            initialNumber = contact.number,
            onDismiss = { contactToEdit = null },
            onSave = { newName, newNumber ->
                viewModel.editEmergencyContact(contact, newName, newNumber)
                contactToEdit = null
                Toast.makeText(context, "Contact Updated", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showClearLogsDialog) {
        MotoTrackConfirmationDialog(
            title = "Clear Logs",
            message = "Are you sure you want to clear logs?",
            onConfirm = {
                viewModel.clearTrackingLogs {
                    Toast.makeText(context, "Logs cleared", Toast.LENGTH_SHORT).show()
                    showClearLogsDialog = false
                }
            },
            onDismiss = { showClearLogsDialog = false }
        )
    }

    if (showLogoutDialog) {
        MotoTrackConfirmationDialog(
            title = "Logout",
            message = "Are you sure you want to logout?",
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

fun getEmergencyMessage(latitude: Double, longitude: Double, lastUpdated: String, motorcycleInfo: MotorcycleInfo): String {
    return "EMERGENCY ALERT!\n\n" +
            "Motorcycle Details:\n" +
            "Owner: ${motorcycleInfo.owner.ifEmpty { "Not Set" }}\n" +
            "Plate No: ${motorcycleInfo.plateNo.ifEmpty { "Not Set" }}\n" +
            "Unit/Model: ${motorcycleInfo.unitModel.ifEmpty { "Not Set" }}\n" +
            "Color: ${motorcycleInfo.color.ifEmpty { "Not Set" }}\n\n" +
            "Last Location:\n" +
            "Latitude: $latitude\n" +
            "Longitude: $longitude\n" +
            "Time: $lastUpdated\n\n" +
            "Open Google Maps and search:\n" +
            "$latitude,$longitude"
}

@Composable
fun AddEmergencyContactDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var contactName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Add Emergency Contact",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Contact Name") },
                    placeholder = { Text("e.g. Juan Dela Cruz", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number") },
                    placeholder = { Text("e.g. 09123456789", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF3F4F6)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel", color = Color(0xFF4B5563), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Button(
                        onClick = {
                            if(contactName.isNotBlank() && phoneNumber.isNotBlank()) {
                                onSave(contactName, phoneNumber)
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C64F2)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun EditEmergencyContactDialog(
    initialName: String,
    initialNumber: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var contactName by remember { mutableStateOf(initialName) }
    var phoneNumber by remember { mutableStateOf(initialNumber) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Edit Emergency Contact",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Contact Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF3F4F6)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel", color = Color(0xFF4B5563), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Button(
                        onClick = {
                            if(contactName.isNotBlank() && phoneNumber.isNotBlank()) {
                                onSave(contactName, phoneNumber)
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C64F2)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ContactOptionsDialog(
    contactName: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Options for $contactName",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937),
                    modifier = Modifier.padding(bottom = 24.dp),
                    textAlign = TextAlign.Center
                )

                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF1C64F2).copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1C64F2))
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Contact", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
                ) {
                    Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete Contact", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EmergencyContactsCard(
    contacts: List<EmergencyContact>,
    onAddClick: () -> Unit,
    onContactClick: (EmergencyContact) -> Unit,
    onMessageClick: (String) -> Unit,
    onCallClick: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFFEE2E2), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WarningAmber, null, tint = Color.Red, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "EMERGENCY CONTACTS",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color.Red,
                        letterSpacing = 1.sp
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xFFEFF6FF),
                    modifier = Modifier
                        .size(32.dp)
                        .clickable { onAddClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, null, tint = Color(0xFF1C64F2), modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (contacts.isEmpty()) {
                Text(
                    text = "No emergency contacts added yet.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            } else {
                contacts.forEach { contact ->
                    EmergencyContactRow(
                        contact = contact,
                        onRowClick = { onContactClick(contact) },
                        onMessageClick = onMessageClick,
                        onCallClick = onCallClick
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun EmergencyContactRow(
    contact: EmergencyContact,
    onRowClick: () -> Unit,
    onMessageClick: (String) -> Unit,
    onCallClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).clickable { onRowClick() }
        ) {
            Surface(shape = CircleShape, color = Color(0xFFEFF6FF), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = Color(0xFF1C64F2), modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(contact.name, fontSize = 16.sp, color = Color(0xFF111827), fontWeight = FontWeight.Bold)
                Text(contact.number, fontSize = 12.sp, color = Color(0xFF6B7280))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFF3F4F6),
                modifier = Modifier
                    .size(36.dp)
                    .clickable { onMessageClick(contact.number) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, tint = Color(0xFF1C64F2), modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = Color(0xFFF0FDF4),
                modifier = Modifier
                    .size(36.dp)
                    .clickable { onCallClick(contact.number) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Call, null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun MotoTrackConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFEBEE),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFEF5350),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = message,
                    fontSize = 15.sp,
                    color = Color(0xFF6B7280),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF3F4F6)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("No", color = Color(0xFF4B5563), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Yes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsHeaderBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Color(0xFF1C64F2))
            .statusBarsPadding()
            .padding(top = 24.dp, bottom = 24.dp, start = 24.dp, end = 24.dp)

    ) {
        Column {
            Text("Settings", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Manage your preferences.", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
        }
    }
}

@Composable
fun ActionsCard(onClearLogsClick: () -> Unit, onExportCsvClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            ActionRow(Icons.Default.DeleteOutline, Color(0xFFEF4444), "Clear Tracking Logs", onClearLogsClick)
            HorizontalDivider(color = Color(0xFFF3F4F6))
            ActionRow(Icons.Default.Download, Color(0xFF1C64F2), "Export to CSV", onExportCsvClick, isDownload = true)
        }
    }
}

@Composable
fun ActionRow(icon: ImageVector, iconTint: Color, title: String, onClick: () -> Unit, isDownload: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = iconTint.copy(alpha = 0.1f), modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
                if (isDownload) Text("↓", color = iconTint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                else Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(title, fontSize = 16.sp, color = Color(0xFF111827), modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(20.dp))
    }
}

@Composable
fun LogoutButton(onLogoutClick: () -> Unit) {
    OutlinedButton(
        onClick = onLogoutClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Logout", fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}