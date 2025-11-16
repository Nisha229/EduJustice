package com.example.edujusticeai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.rememberNavController
import com.example.edujusticeai.services.FirebaseService
import com.example.edujusticeai.ui.screens.EmotionScannerScreen
import com.example.edujusticeai.ui.screens.LoginScreen
import com.example.edujusticeai.ui.screens.MyComplaintsScreen
import com.example.edujusticeai.ui.screens.RegisterScreen
import com.example.edujusticeai.ui.screens.SettingsScreen
import com.example.edujusticeai.ui.screens.LegalAssistantScreen
import com.example.edujusticeai.ui.screens.CounsellorScreen
import com.example.edujusticeai.ui.screens.ForumScreen
import com.example.edujusticeai.ui.screens.GeoRiskScreen
import com.example.edujusticeai.ui.screens.AdminTimelineScreen
import com.example.edujusticeai.ui.screens.AdminDashboardScreen
import com.example.edujusticeai.ui.screens.AdminComplaintManagementScreen
import com.example.edujusticeai.ui.screens.ProfileScreen
import com.example.edujusticeai.ui.screens.NgoDirectoryScreen
import com.example.edujusticeai.ui.screens.InfoScreen
import com.example.edujusticeai.ui.screens.SplashScreen
import com.example.edujusticeai.ui.screens.OnboardingScreen
import com.example.edujusticeai.ui.screens.SOSScreen
import com.example.edujusticeai.ui.screens.CounsellorDashboardScreen
import com.example.edujusticeai.ui.screens.CounsellorSessionChatScreen
import com.example.edujusticeai.ui.screens.AdminLoginScreen
import com.example.edujusticeai.ui.screens.PrincipalInboxScreen
import com.example.edujusticeai.ui.screens.AssistantChatScreen
import com.example.edujusticeai.ui.screens.complaints.ComplaintFormScreen
import com.example.edujusticeai.ui.theme.EdujusticeTheme
import com.google.firebase.FirebaseApp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import com.example.edujusticeai.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EdujusticeTheme {
                val nav = rememberNavController()
                val scope = remember { CoroutineScope(Dispatchers.Main) }

                // Google Sign-In launcher (guard against missing/placeholder client ID)
                val webClientId = getString(R.string.default_web_client_id)
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).apply {
                    if (webClientId.isNotBlank() && !webClientId.startsWith("REPLACE")) {
                        requestIdToken(webClientId)
                    }
                    requestEmail()
                }.build()
                val gClient = GoogleSignIn.getClient(this@MainActivity, gso)

                val googleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
                    val task = GoogleSignIn.getSignedInAccountFromIntent(res.data)
                    val account = task.result
                    val token = account.idToken
                    if (token != null) {
                        scope.launch {
                            val r = FirebaseService.signInWithGoogle(token)
                            if (r.isSuccess) {
                                nav.navigate(Routes.Dashboard) { popUpTo(0) }
                            }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    FirebaseApp.initializeApp(this@MainActivity)
                }

                val startDestination = Routes.Splash

                NavHost(navController = nav, startDestination = startDestination) {
                    composable(Routes.Splash) {
                        SplashScreen(onFinished = { nav.navigate(Routes.Onboarding) { popUpTo(0) } })
                    }
                    composable(Routes.Onboarding) {
                        OnboardingScreen(onSkip = { nav.navigate(Routes.Login) { popUpTo(0) } }, onDone = { nav.navigate(Routes.Login) { popUpTo(0) } })
                    }
                    composable(Routes.Login) {
                        LoginScreen(
                            onLoginSuccess = { nav.navigate(Routes.Dashboard) { popUpTo(Routes.Login) { inclusive = true } } },
                            onGoRegister = { nav.navigate(Routes.Register) },
                            onGoogle = { googleLauncher.launch(gClient.signInIntent) }
                        )
                    }
                    composable(Routes.Register) {
                        RegisterScreen(onRegistered = { nav.popBackStack() }, onGoogle = { googleLauncher.launch(gClient.signInIntent) })
                    }
                    composable(Routes.Dashboard) {
                        com.example.edujustice.ui.screens.DashboardScreen(
                            onOpenEmotion = { nav.navigate(Routes.Emotion) },
                            onOpenVoice = { nav.navigate(Routes.Voice) },
                            onOpenImage = { nav.navigate(Routes.Image) },
                            onOpenMap = { nav.navigate(Routes.Geo) },
                            onOpenAssistant = { nav.navigate(Routes.Mentor) },
                            onOpenCommunity = { nav.navigate(Routes.Forum) },
                            onOpenProfile = { nav.navigate(Routes.Profile) },
                            onOpenComplaint = { nav.navigate(Routes.Form + "/general") },
                            onLogout = {
                                FirebaseService.signOut()
                                nav.navigate(Routes.Login) { popUpTo(0) }
                            }
                        )
                    }
                    composable(Routes.CategoryPicker) {
                        com.example.edujusticeai.ui.screens.complaints.CategoryPickerScreen(onBack = { nav.popBackStack() }) { cat ->
                            if (cat == "fees_issue") {
                                nav.navigate(Routes.Aid)
                            } else {
                                nav.navigate(Routes.Form + "/" + cat)
                            }
                        }
                    }
                    composable(
                        route = Routes.Form + "/{category}",
                        arguments = listOf(navArgument("category") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val cat = backStackEntry.arguments?.getString("category") ?: "harassment"
                        ComplaintFormScreen(category = cat) { nav.popBackStack() }
                    }
                    composable(Routes.Emotion) { EmotionScannerScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Voice) { com.example.edujustice.ui.screens.VoiceComplaintScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Image) { com.example.edujusticeai.ui.screens.ImageScannerScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Mentor) { AssistantChatScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Aid) { com.example.edujusticeai.ui.screens.AidListScreen(onBack = { nav.popBackStack() }, onProceedFees = { nav.navigate(Routes.Form + "/fees_issue") }) }
                    composable(Routes.MyComplaints) { MyComplaintsScreen(onBack = { nav.popBackStack() }, onOpenDetails = { id -> nav.navigate(Routes.ComplaintDetails + "/" + id) }) }
                    composable(Routes.Settings) {
                        SettingsScreen(
                            onLogout = {
                                FirebaseService.signOut()
                                nav.navigate(Routes.Login) { popUpTo(0) }
                            },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable(Routes.Legal) { LegalAssistantScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Counsellor) { CounsellorScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.CounsellorDash) { CounsellorDashboardScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Forum) { ForumScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Geo) { GeoRiskScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Admin) { AdminTimelineScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.AdminDash) { AdminDashboardScreen(onBack = { nav.popBackStack() }, onOpenManage = { id -> nav.navigate(Routes.AdminManage + "/" + id) }) }
                    composable(Routes.Profile) { ProfileScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.NGO) { NgoDirectoryScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Info) { InfoScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.PrincipalInbox) { PrincipalInboxScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.AdminLogin) { AdminLoginScreen(onBack = { nav.popBackStack() }, onLogin = { nav.navigate(Routes.AdminDash) }) }
                    composable(
                        route = Routes.AdminManage + "/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val id = backStackEntry.arguments?.getString("id") ?: ""
                        AdminComplaintManagementScreen(complaintId = id, onBack = { nav.popBackStack() })
                    }
                    composable(
                        route = Routes.CounsellorSession + "/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val id = backStackEntry.arguments?.getString("id") ?: ""
                        CounsellorSessionChatScreen(sessionId = id, onBack = { nav.popBackStack() })
                    }
                    composable(
                        route = Routes.ComplaintDetails + "/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val id = backStackEntry.arguments?.getString("id") ?: ""
                        com.example.edujusticeai.ui.screens.ComplaintDetailsScreen(id = id, onBack = { nav.popBackStack() })
                    }
                    composable(Routes.SOS) { SOSScreen(onBack = { nav.popBackStack() }) }
                }
            }
        }
    }
}

object Routes {
    const val Login = "login"
    const val Register = "register"
    const val Dashboard = "dashboard"
    const val Splash = "splash"
    const val Onboarding = "onboarding"
    const val Form = "form"
    const val Emotion = "emotion"
    const val Voice = "voice"
    const val Image = "image"
    const val CategoryPicker = "categoryPicker"
    const val Mentor = "mentor"
    const val Aid = "aid"
    const val MyComplaints = "mycomplaints"
    const val Settings = "settings"
    const val Legal = "legal"
    const val Counsellor = "counsellor"
    const val Forum = "forum"
    const val Geo = "geo"
    const val Admin = "admin"
    const val AdminDash = "adminDash"
    const val AdminManage = "adminManage"
    const val Profile = "profile"
    const val NGO = "ngo"
    const val Info = "info"
    const val SOS = "sos"
    const val ComplaintDetails = "complaintDetails"
    const val CounsellorDash = "counsellorDash"
    const val CounsellorSession = "counsellorSession"
    const val AdminLogin = "adminLogin"
    const val PrincipalInbox = "principalInbox"
}