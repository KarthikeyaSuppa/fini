package com.fini.presentation.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.presentation.analytics.AnalyticsScreen
import com.fini.presentation.budget.BudgetScreen
import com.fini.presentation.chatbot.ChatBotContent
import com.fini.presentation.chatbot.ChatBotViewModel
import com.fini.presentation.dashboard.DashboardScreen
import com.fini.presentation.history.HistoryScreen
import com.fini.presentation.settings.SettingsScreen
import kotlinx.coroutines.launch

enum class BottomTab { CategoriesAndAdd, Budget, Analytics, Settings }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val pagerState = rememberPagerState(initialPage = 1) { 3 }
    val haptic = LocalHapticFeedback.current
    var activeBottomTab by remember { mutableStateOf<BottomTab?>(null) }
    val scope = rememberCoroutineScope()
    val chatBotViewModel: ChatBotViewModel = hiltViewModel()

    LaunchedEffect(pagerState.currentPage) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // ── SMS auto-tracking setup: schedule the daily alarm + request permissions ──
    val context = LocalContext.current

    // Handle intent extras for navigation
    LaunchedEffect(Unit) {
        val activity = context as? androidx.activity.ComponentActivity
        val intent = activity?.intent
        if (intent?.getBooleanExtra("navigate_to_unverified", false) == true) {
            pagerState.animateScrollToPage(0)
        }
    }
    val mainViewModel: MainViewModel = hiltViewModel()
    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants[Manifest.permission.READ_SMS] == true) mainViewModel.runSmsScan(context)
    }
    LaunchedEffect(Unit) {
        mainViewModel.ensureSmsAlarmScheduled(context)
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED
            ) add(Manifest.permission.READ_SMS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) smsPermLauncher.launch(needed.toTypedArray())
        else mainViewModel.runSmsScan(context) // already granted → pull anything new
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            FloatingDockNavBar(
                onTabSelected = { tab -> activeBottomTab = tab }
            )
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            beyondViewportPageCount = 1,
        ) { page ->
            when (page) {
                0 -> HistoryScreen(
                    onNavigateToDashboard = { scope.launch { pagerState.animateScrollToPage(1) } },
                    onNavigateToChat = { txn ->
                        scope.launch {
                            chatBotViewModel.startFilling(txn)
                            pagerState.animateScrollToPage(2)
                        }
                    }
                )
                1 -> DashboardScreen()
                2 -> ChatBotContent(viewModel = chatBotViewModel)
            }
        }
    }

    if (activeBottomTab != null) {
        ModalBottomSheet(
            onDismissRequest = { activeBottomTab = null },
            modifier = Modifier.fillMaxHeight(1f),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            scrimColor = Color.Black.copy(alpha = 0.58f),
            dragHandle = null,
        ) {
            when (activeBottomTab) {
                BottomTab.Settings -> SettingsScreen(onDismiss = { activeBottomTab = null })
                BottomTab.CategoriesAndAdd -> CategoriesAndAddScreen(onDismiss = { activeBottomTab = null })
                BottomTab.Budget -> BudgetScreen(onDismiss = { activeBottomTab = null })
                BottomTab.Analytics -> AnalyticsScreen(onDismiss = { activeBottomTab = null })
                null -> {}
            }
        }
    }
}
