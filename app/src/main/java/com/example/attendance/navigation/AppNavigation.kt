package com.example.attendance.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.attendance.data.model.Class
import com.example.attendance.ui.auth.AuthViewModel
import com.example.attendance.ui.auth.AuthViewModelFactory
import com.example.attendance.ui.auth.LoginScreen
import com.example.attendance.ui.classes.ClassListScreen
import com.example.attendance.ui.classes.ClassViewModel
import com.example.attendance.ui.classes.ClassViewModelFactory
import com.example.attendance.ui.session.CreateSessionScreen
import com.example.attendance.ui.session.SessionHistoryScreen
import com.example.attendance.ui.session.SessionViewModel
import com.example.attendance.ui.session.SessionViewModelFactory
import com.example.attendance.ui.session.ViewSessionScreen
import com.example.attendance.ui.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Classes : Screen("classes")
    object History : Screen("history")
    object Settings : Screen("settings")
    object CreateSession : Screen("session/{classId}/{className}") {
        fun createRoute(classId: String, className: String) = 
            "session/$classId/${java.net.URLEncoder.encode(className, "UTF-8")}"
    }
    object ViewSession : Screen("view_session/{sessionId}") {
        fun createRoute(sessionId: String) = "view_session/$sessionId"
    }
}

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Classes : BottomNavItem("classes", Icons.Default.School, "Classes")
    object History : BottomNavItem("history", Icons.Default.History, "History")
    object Settings : BottomNavItem("settings", Icons.Default.Settings, "Settings")
}

// Your Firebase Hosting URL - update this after deploying
const val WEB_APP_URL = "https://attendance-ed315.web.app"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory(context))
    val authUiState by authViewModel.uiState.collectAsState()
    
    val bottomNavItems = listOf(
        BottomNavItem.Classes,
        BottomNavItem.History,
        BottomNavItem.Settings
    )
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }
    
    Scaffold(
        bottomBar = {
            if (showBottomBar && authUiState.isSignedIn) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (authUiState.isSignedIn) Screen.Classes.route else Screen.Login.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Screen.Classes.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
            
            composable(Screen.Classes.route) {
                val classViewModel: ClassViewModel = viewModel(factory = ClassViewModelFactory())
                val classUiState by classViewModel.uiState.collectAsState()
                
                ClassListScreen(
                    onClassClick = { /* TODO: Show class details */ },
                    onCreateSession = { classItem ->
                        navController.navigate(
                            Screen.CreateSession.createRoute(classItem.id, classItem.name)
                        )
                    },
                    viewModel = classViewModel
                )
            }
            
            composable(Screen.History.route) {
                val sessionViewModel: SessionViewModel = viewModel(factory = SessionViewModelFactory(context))
                val sessionUiState by sessionViewModel.uiState.collectAsState()
                
                SessionHistoryScreen(
                    sessions = sessionUiState.allSessions,
                    isLoading = sessionUiState.isLoading,
                    onSessionClick = { session ->
                        // Navigate to view existing session
                        navController.navigate(Screen.ViewSession.createRoute(session.id))
                    },
                    onDeleteSession = { sessionId ->
                        sessionViewModel.deleteSession(sessionId)
                    },
                    onDeleteAllSessions = {
                        sessionViewModel.deleteAllSessions()
                    }
                )
            }
            
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onSignOut = {
                        authViewModel.signOut()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            
            // Create new session
            composable(
                route = Screen.CreateSession.route,
                arguments = listOf(
                    navArgument("classId") { type = NavType.StringType },
                    navArgument("className") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val classId = backStackEntry.arguments?.getString("classId") ?: ""
                val className = java.net.URLDecoder.decode(
                    backStackEntry.arguments?.getString("className") ?: "",
                    "UTF-8"
                )
                
                val sessionViewModel: SessionViewModel = viewModel(factory = SessionViewModelFactory(context))
                val sessionUiState by sessionViewModel.uiState.collectAsState()
                
                val selectedClass = Class(id = classId, name = className)
                
                CreateSessionScreen(
                    selectedClass = selectedClass,
                    session = sessionUiState.currentSession,
                    shareLink = sessionUiState.shareLink,
                    attendanceRecords = sessionUiState.attendanceRecords,
                    isLoading = sessionUiState.isLoading,
                    onCreateSession = { 
                        sessionViewModel.createSession(selectedClass, WEB_APP_URL) 
                    },
                    onEndSession = { 
                        sessionUiState.currentSession?.let { 
                            sessionViewModel.endSession(it.id) 
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            
            // View existing session (from History)
            composable(
                route = Screen.ViewSession.route,
                arguments = listOf(
                    navArgument("sessionId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
                
                val sessionViewModel: SessionViewModel = viewModel(factory = SessionViewModelFactory(context))
                val sessionUiState by sessionViewModel.uiState.collectAsState()
                
                // Load the session when entering this screen
                LaunchedEffect(sessionId) {
                    sessionViewModel.loadExistingSession(sessionId, WEB_APP_URL)
                }
                
                ViewSessionScreen(
                    session = sessionUiState.currentSession,
                    attendanceRecords = sessionUiState.attendanceRecords,
                    shareLink = sessionUiState.shareLink,
                    isLoading = sessionUiState.isLoading,
                    onEndSession = { 
                        sessionUiState.currentSession?.let { 
                            sessionViewModel.endSession(it.id) 
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
