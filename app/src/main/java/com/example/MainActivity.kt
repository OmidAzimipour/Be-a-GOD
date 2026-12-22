package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiDoctorService
import com.example.data.NutritionRepository
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.deleteCurrentUserAccount
import com.example.data.signOutUser
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainScaffold
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.SportsNutritionTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge display
        enableEdgeToEdge()

        // STEP 3: Render Compose UI
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var checkingAutoSignIn by remember { mutableStateOf(currentUser == null) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(context)
            currentUser = auth.currentUser
        }
        checkingAutoSignIn = false
    }

    val user = currentUser
    if (user == null) {
        SportsNutritionTheme(darkTheme = true) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (checkingAutoSignIn) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator()
                            Text("در حال بررسی حساب گوگل...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    AuthScreen(onSignedIn = { currentUser = auth.currentUser })
                }
            }
        }
    } else {
        key(user.uid) {
            val vm: MainViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        MainViewModel(
                            repository = NutritionRepository(context.applicationContext),
                            aiDoctorService = AiDoctorService(),
                            uid = user.uid,
                            displayNameFallback = user.displayName.orEmpty()
                        )
                    }
                }
            )
            val state by vm.uiState.collectAsStateWithLifecycle()

            SportsNutritionTheme(darkTheme = state.darkTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        state.fatalError != null -> {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("خطا در بارگذاری اطلاعات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(state.fatalError.orEmpty(), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(onClick = { scope.launch { signOutUser(context) } }) {
                                        Text("بازگشت به صفحه ورود")
                                    }
                                }
                            }
                        }
                        state.isLoading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircularProgressIndicator()
                                    Text("در حال دریافت برنامه از فضای ابری...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        !state.profile.onboardingCompleted || state.showOnboardingEditor -> {
                            OnboardingScreen(
                                initialProfile = state.profile,
                                isSaving = state.isSaving,
                                isEditingExisting = state.profile.onboardingCompleted && state.showOnboardingEditor,
                                customSports = state.customSports,
                                isLearningSport = state.isLearningSport,
                                onLearnCustomSport = vm::learnCustomSport,
                                onCancelEdit = { vm.closeOnboardingEditor() },
                                onComplete = vm::completeOnboarding
                            )
                        }
                        else -> {
                            MainScaffold(
                                state = state,
                                viewModel = vm,
                                userEmail = user.email.orEmpty(),
                                onSignOut = {
                                    scope.launch {
                                        signOutUser(context)
                                    }
                                },
                                onDeleteAccount = {
                                    vm.deleteAccountAndData {
                                        deleteCurrentUserAccount(context)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
