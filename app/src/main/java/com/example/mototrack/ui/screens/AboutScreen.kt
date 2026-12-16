package com.example.mototrack.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mototrack.R
import com.example.mototrack.viewmodel.AboutData
import com.example.mototrack.viewmodel.AboutViewModel
import com.example.mototrack.viewmodel.MotorcycleData

@Composable
fun AboutInterfaceScreen(viewModel: AboutViewModel) {
    val aboutData by viewModel.aboutState.collectAsState()

    Scaffold(
        containerColor = Color(0xFFF2F6F9)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {

            AboutHeaderBanner()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                MainAppInfoCard(aboutData)

                Spacer(modifier = Modifier.height(16.dp))

                MotorcycleDetailsCard(viewModel)

                Spacer(modifier = Modifier.height(16.dp))

                ApplicationDetailsCard(aboutData)

                Spacer(modifier = Modifier.height(16.dp))

                HelpDocumentationCard()

                Spacer(modifier = Modifier.height(48.dp))

                Text(
                    text = aboutData.copyright,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun AboutHeaderBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Color(0xFF1C64F2))
            .statusBarsPadding()
            .padding(top = 24.dp, bottom = 24.dp, start = 24.dp, end = 24.dp)
    ) {
        Column {
            Text(
                text = "About App",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Learn more about us.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun MainAppInfoCard(data: AboutData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "App Logo",
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = data.appName,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF111827)
            )

            Text(
                text = data.version,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1C64F2),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = data.description,
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = Color(0xFF6B7280),
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun MotorcycleDetailsCard(viewModel: AboutViewModel) {
    val motorcycleData by viewModel.motorcycleState.collectAsState()
    var isEditing by remember { mutableStateOf(false) }

    var owner by remember(motorcycleData) { mutableStateOf(motorcycleData.owner) }
    var plateNo by remember(motorcycleData) { mutableStateOf(motorcycleData.plateNo) }
    var unitModel by remember(motorcycleData) { mutableStateOf(motorcycleData.unitModel) }
    var color by remember(motorcycleData) { mutableStateOf(motorcycleData.color) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TwoWheeler,
                    contentDescription = "Motorcycle Details",
                    tint = Color(0xFF1C64F2),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Motorcycle Details",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF111827)
                )
                Spacer(modifier = Modifier.weight(1f))

                if (isEditing) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF3F4F6),
                        modifier = Modifier.clickable {
                            owner = motorcycleData.owner
                            plateNo = motorcycleData.plateNo
                            unitModel = motorcycleData.unitModel
                            color = motorcycleData.color
                            isEditing = false
                        }
                    ) {
                        Text(
                            text = "Cancel",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF4B5563)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.saveMotorcycleDetails(
                                MotorcycleData(owner, plateNo, unitModel, color)
                            )
                            isEditing = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontSize = 12.sp)
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF0F5FF),
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { isEditing = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Details",
                                tint = Color(0xFF1C64F2),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF3F4F6), thickness = 1.dp)

            if (isEditing) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EditTextFieldRow(label = "OWNER NAME", value = owner, onValueChange = { owner = it })
                    Spacer(modifier = Modifier.height(12
                        .dp))
                    EditTextFieldRow(label = "PLATE NUMBER", value = plateNo, onValueChange = { plateNo = it })
                    Spacer(modifier = Modifier.height(12.dp))
                    EditTextFieldRow(label = "UNIT / MODEL", value = unitModel, onValueChange = { unitModel = it })
                    Spacer(modifier = Modifier.height(12.dp))
                    EditTextFieldRow(label = "COLOR", value = color, onValueChange = { color = it })
                }
            } else {
                Column {
                    DetailRow(
                        icon = Icons.Default.Person,
                        label = "Owner",
                        value = motorcycleData.owner.ifEmpty { "Not Set" }
                    )
                    DetailRow(
                        icon = Icons.Default.Tag,
                        label = "Plate No.",
                        value = motorcycleData.plateNo.ifEmpty { "Not Set" }
                    )
                    DetailRow(
                        icon = Icons.Default.TwoWheeler,
                        label = "Unit/Model",
                        value = motorcycleData.unitModel.ifEmpty { "Not Set" }
                    )
                    DetailRow(
                        icon = Icons.Default.Palette,
                        label = "Color",
                        value = motorcycleData.color.ifEmpty { "Not Set" }
                    )
                }
            }
        }
    }
}

@Composable
fun EditTextFieldRow(label: String, value: String, onValueChange: (String) -> Unit) {
    Column {
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF6B7280),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color(0xFFE5E7EB),
                focusedBorderColor = Color(0xFF1C64F2),
                unfocusedContainerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent
            ),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
        )
    }
}

@Composable
fun ApplicationDetailsCard(data: AboutData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Details",
                    tint = Color(0xFF1C64F2),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Application Details",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF111827)
                )
            }

            HorizontalDivider(color = Color(0xFFF3F4F6), thickness = 1.dp)

            DetailRow(
                icon = Icons.Default.Public,
                label = "Website",
                value = data.website
            )

            DetailRow(
                icon = Icons.Default.Email,
                label = "Email",
                value = data.email
            )
        }
    }
}

@Composable
fun HelpDocumentationCard() {
    var isExpanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    val arrowRotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.HelpCenter,
                    contentDescription = "Help",
                    tint = Color(0xFF1C64F2),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Help & Documentation",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF111827),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(arrowRotation),
                    tint = Color.Gray
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(16.dp)) {
                    HorizontalDivider(color = Color(0xFFF3F4F6), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF3F4F6))
                            .padding(4.dp)
                    ) {
                        TabButton(
                            text = "Transmitter",
                            isSelected = selectedTab == 0,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedTab = 0 }
                        )
                        TabButton(
                            text = "Receiver",
                            isSelected = selectedTab == 1,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedTab = 1 }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedTab == 0) {
                        InstructionContent(
                            listOf(
                                "Flip the rocker switch to power the transmitter node.",
                                "Wait for GPS Signal Lock for at least 10 seconds.",
                                "The system continuously monitors motion or vibration without requiring user input.",
                                "When motion exceeds the set threshold, the system identifies it as a possible theft or disturbance event.",
                                "The transmitter sends the GPS coordinates via GSM and activates the buzzer as an alert indicator."
                            )
                        )
                    } else {
                        InstructionContent(
                            listOf(
                                "Flip the rocker switch to power the receiver node.",
                                "Connect the Android device to the receiver node's Wi-Fi Access Point (SSID) to access the captive portal and connect the receiver node's ESP8266 to the internet.",
                                "Wait for the GSM module to become ready for receiving messages for at least 5 seconds.",
                                "The receiver automatically detects incoming SMS messages sent by the transmitter.",
                                "The processed location can be displayed or forwarded to a connected mobile application for real-time tracking.",
                                "Make sure the cellphone has internet access and that the RX Device is also connected to the internet."
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(text: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Color.White else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color(0xFF1C64F2) else Color.Gray
        )
    }
}

@Composable
fun InstructionContent(steps: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { index, step ->
            Row {
                Text(
                    text = "${index + 1}.",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C64F2),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = step,
                    fontSize = 14.sp,
                    color = Color(0xFF4B5563),
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun DetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFF0F5FF),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color(0xFF1C64F2),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = label,
            fontSize = 14.sp,
            color = Color(0xFF4B5563),
            modifier = Modifier.weight(1f)
        )

        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF111827)
        )
    }
}

@Composable
fun CustomBottomNavigationAbout() {
    NavigationBar(
        containerColor = Color.White,
        contentColor = Color.Gray
    ) {
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Default.LocationOn, contentDescription = "Map") },
            label = null
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Default.Refresh, contentDescription = "History") },
            label = null
        )
        NavigationBarItem(
            selected = true,
            onClick = { },
            icon = { Icon(Icons.Default.Info, contentDescription = "About") },
            label = { Text("About") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF1C64F2),
                selectedTextColor = Color(0xFF1C64F2),
                indicatorColor = Color(0xFFE1EAFE)
            )
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
            label = null
        )
    }
}