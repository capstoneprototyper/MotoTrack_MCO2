package com.example.mototrack

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.mototrack.ui.screens.*
import com.example.mototrack.ui.theme.MotoTrackTheme
import com.example.mototrack.viewmodel.*
import com.google.firebase.auth.FirebaseAuth
import com.onesignal.OneSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {

    private val ONESIGNAL_APP_ID = "3e90a407-c4ad-446c-b2d0-a3f51448579d"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val osmBasePath = File(cacheDir, "osmdroid").apply { mkdirs() }
        val osmTileCache = File(osmBasePath, "tiles").apply { mkdirs() }

        val osmConfig = Configuration.getInstance()
        osmConfig.load(applicationContext, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        osmConfig.userAgentValue = "MotoTrackApp/1.0 (Android)"
        osmConfig.osmdroidBasePath = osmBasePath
        osmConfig.osmdroidTileCache = osmTileCache

        OneSignal.initWithContext(this, ONESIGNAL_APP_ID)

        CoroutineScope(Dispatchers.Main).launch {
            OneSignal.Notifications.requestPermission(true)
        }

        enableEdgeToEdge()
        setContent {
            MotoTrackTheme {
                RootNavigationGraph()
            }
        }
    }
}

@Composable
fun RootNavigationGraph() {
    val rootNavController = rememberNavController()
    val auth = FirebaseAuth.getInstance()

    NavHost(navController = rootNavController, startDestination = "splash") {

        composable("splash") {
            SplashScreen(onTimeout = {
                val destination = if (auth.currentUser != null) "main_app" else "login"
                rootNavController.navigate(destination) {
                    popUpTo("splash") { inclusive = true }
                }
            })
        }

        composable("login") {
            val loginViewModel: LoginViewModel = viewModel()
            LoginInterfaceScreen(
                viewModel = loginViewModel,
                onNavigateToSignup = { rootNavController.navigate("signup") },
                onNavigateToMap = {
                    rootNavController.navigate("main_app") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("signup") {
            val signupViewModel: SignupViewModel = viewModel()
            SignupInterfaceScreen(
                viewModel = signupViewModel,
                onNavigateToLogin = {
                    rootNavController.navigate("login") {
                        popUpTo("signup") { inclusive = true }
                    }
                }
            )
        }

        composable("main_app") {
            MainAppScreen(
                onLogout = {
                    rootNavController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val scale = remember { Animatable(0.8f) }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    LaunchedEffect(Unit) {
        delay(3000)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "Logo",
            modifier = Modifier
                .size(180.dp)
                .scale(scale.value)
        )
    }
}

@Composable
fun MainAppScreen(onLogout: () -> Unit) {
    val navController = rememberNavController()

    val trackerViewModel: TrackerViewModel = viewModel()
    val context = LocalContext.current
    val historyViewModel = remember { HistoryViewModel(context) }
    val aboutViewModel: AboutViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { MotoTrackBottomNavigation(navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "map",
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable("map") { MapInterfaceScreen(trackerViewModel) }
            composable("history") { HistoryInterfaceScreen(historyViewModel) }
            composable("about") { AboutInterfaceScreen(aboutViewModel) }
            composable("settings") {
                SettingsInterfaceScreen(
                    viewModel = settingsViewModel,
                    trackerViewModel = trackerViewModel,
                    onNavigateToLogin = onLogout
                )
            }
        }
    }
}

@Composable
fun MotoTrackBottomNavigation(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar(
        containerColor = Color.White,
        contentColor = Color.Gray
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.LocationOn, contentDescription = "Map") },
            label = if (currentRoute == "map") { { Text("Map") } } else null,
            selected = currentRoute == "map",
            onClick = {
                navController.navigate("map") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF1C64F2),
                selectedTextColor = Color(0xFF1C64F2),
                indicatorColor = Color(0xFFE1EAFE)
            )
        )

        NavigationBarItem(
            icon = { Icon(Icons.Default.Refresh, contentDescription = "History") },
            label = if (currentRoute == "history") { { Text("History") } } else null,
            selected = currentRoute == "history",
            onClick = {
                navController.navigate("history") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF1C64F2),
                selectedTextColor = Color(0xFF1C64F2),
                indicatorColor = Color(0xFFE1EAFE)
            )
        )

        NavigationBarItem(
            icon = { Icon(Icons.Default.Info, contentDescription = "About") },
            label = if (currentRoute == "about") { { Text("About") } } else null,
            selected = currentRoute == "about",
            onClick = {
                navController.navigate("about") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF1C64F2),
                selectedTextColor = Color(0xFF1C64F2),
                indicatorColor = Color(0xFFE1EAFE)
            )
        )

        NavigationBarItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
            label = if (currentRoute == "settings") { { Text("Settings") } } else null,
            selected = currentRoute == "settings",
            onClick = {
                navController.navigate("settings") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF1C64F2),
                selectedTextColor = Color(0xFF1C64F2),
                indicatorColor = Color(0xFFE1EAFE)
            )
        )
    }
}