package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.MainUiState
import com.example.ui.MainViewModel

private data class NavTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val NAV_TABS = listOf(
    NavTabItem("داشبورد", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavTabItem("برنامه", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant, "nav_meals"),
    NavTabItem("دکتر", Icons.Rounded.MedicalServices, Icons.Outlined.MedicalServices, "nav_doctor"),
    NavTabItem("آمار", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    NavTabItem("پروفایل", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun MainScaffold(
    state: MainUiState,
    viewModel: MainViewModel,
    userEmail: String,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var doctorSubTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                NAV_TABS.forEachIndexed { index, item ->
                    val selected = selectedTab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag(item.tag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
                when (selectedTab) {
                    0 -> DashboardScreen(
                        state = state,
                        onToggleTheme = viewModel::toggleDarkTheme,
                        onAddWater = { viewModel.adjustWater(state.todayDate, 1) },
                        onRemoveWater = { viewModel.adjustWater(state.todayDate, -1) },
                        onResetWater = viewModel::resetTodayWater,
                        onNavigateToMeals = { selectedTab = 1 },
                        onNavigateToDoctor = {
                            doctorSubTab = 0
                            selectedTab = 2
                        },
                        onNavigateToSwap = {
                            doctorSubTab = 1
                            selectedTab = 2
                        }
                    )
                    1 -> MealPlanScreen(
                        state = state,
                        onToggleMeal = viewModel::toggleMeal,
                        onToggleGrocery = viewModel::toggleGroceryItem,
                        getFeedback = viewModel::feedbackSentiment,
                        onToggleFeedback = viewModel::toggleFeedback
                    )
                    2 -> DoctorSwapScreen(
                        state = state,
                        initialSubTab = doctorSubTab,
                        onSendDoctorMessage = viewModel::sendDoctorMessage,
                        onRunOfflineFallback = viewModel::runOfflineDoctorFallback,
                        onDismissAiError = viewModel::dismissAiError,
                        onLearnCustomSwap = viewModel::learnCustomSwap,
                        getFeedback = viewModel::feedbackSentiment,
                        onToggleFeedback = viewModel::toggleFeedback
                    )
                    3 -> HistoryStatsScreen(
                        state = state,
                        onToggleMeal = viewModel::toggleMeal,
                        onAdjustWater = viewModel::adjustWater,
                        onLogWeight = viewModel::logWeight,
                        onRunCalibration = viewModel::runWeeklyCalibration,
                        onApplyCalibration = viewModel::applyWeeklyCalibration,
                        onDismissCalibration = viewModel::dismissCalibration,
                        onResetCalibration = viewModel::resetCalibrationOffsets
                    )
                    4 -> ProfileCoachScreen(
                        state = state,
                        userEmail = userEmail,
                        onToggleTheme = viewModel::toggleDarkTheme,
                        onEditProfile = viewModel::openOnboardingEditor,
                        onToggleCoachMode = viewModel::toggleCoachMode,
                        onLinkToCoach = viewModel::linkToCoach,
                        onSyncSelfCoach = viewModel::ensureSelfCoachLink,
                        onSendCoachMessage = viewModel::sendCoachMessage,
                        onSignOut = onSignOut,
                        onDeleteAccount = onDeleteAccount,
                        onShowMessage = viewModel::showSnackbar
                    )
                }
            }
        }
    }
}
