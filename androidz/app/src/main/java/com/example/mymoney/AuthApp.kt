package com.example.mymoney

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.example.mymoney.data.repository.TransactionRepository
import com.example.mymoney.notification.ReminderScheduler
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.navigation.AppTab
import com.example.mymoney.ui.screens.ForgotPasswordScreen
import com.example.mymoney.ui.screens.LoginScreen
import com.example.mymoney.ui.screens.OnboardingScreen
import com.example.mymoney.ui.screens.RegisterScreen
import com.example.mymoney.ui.screens.VcnSplashScreen
import com.example.mymoney.ui.screens.dialogs.AddTransactionSheet
import com.example.mymoney.ui.screens.dialogs.LogoutConfirmDialog
import com.example.mymoney.ui.screens.dialogs.ReportDetailDialog
import com.example.mymoney.ui.screens.tabs.BudgetScreen
import com.example.mymoney.ui.screens.tabs.NextMonthPlanScreen
import com.example.mymoney.ui.screens.tabs.OverviewScreen
import com.example.mymoney.ui.screens.tabs.ReportsScreen
import com.example.mymoney.ui.screens.tabs.SettingsScreen
import com.example.mymoney.ui.screens.tabs.TransactionsScreen
import com.example.mymoney.ui.theme.VcnCardSurface
import com.example.mymoney.ui.theme.VcnDarkSlate
import com.example.mymoney.ui.theme.VcnDividerGray
import com.example.mymoney.ui.theme.VcnOrange
import com.example.mymoney.ui.theme.VcnSoftGray
import com.example.mymoney.ui.theme.VcnTextSecondary
import com.example.mymoney.ui.theme.VcnThemeState
import com.example.mymoney.ui.viewmodel.AuthMode
import com.example.mymoney.ui.viewmodel.AuthViewModel
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import com.example.mymoney.util.GoogleAuthHelper
import com.example.mymoney.util.GoogleSignInResult
import com.example.mymoney.util.VcnFeedbackManager
import kotlinx.coroutines.launch

private const val UI_PREFS_NAME = "vcn_ui_prefs"
private const val KEY_ONBOARDING_DONE = "onboarding_done"
private const val KEY_DARK_MODE_CACHE = "dark_mode_cache"

private enum class AppRoute {
    SPLASH,
    ONBOARDING,
    AUTH_LOGIN,
    AUTH_REGISTER,
    AUTH_FORGOT,
    ADD_TRANSACTION,
    PRINT_PREVIEW,
    LOGOUT_CONFIRM,
    NEXT_MONTH_PLAN,
    REPORTS,
    MAIN_TABS
}

private fun AppTab.orderIndex(): Int = when (this) {
    AppTab.Overview -> 0
    AppTab.Transactions -> 1
    AppTab.Budget -> 2
    AppTab.Profile -> 3
    else -> 0
}

private fun AppRoute.isDrillInOverlay(): Boolean =
    this == AppRoute.REPORTS || this == AppRoute.NEXT_MONTH_PLAN || this == AppRoute.PRINT_PREVIEW

@Composable
fun AuthApp(
    authViewModel: AuthViewModel,
    financeViewModel: FinanceViewModel
) {
    var currentTab by remember { mutableStateOf<AppTab>(AppTab.Overview) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var showLaunchSplash by remember { mutableStateOf(true) }
    val uiPrefs = remember(context) { context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE) }

    val currentUid = authViewModel.userProfile?.uid
    var initialSessionChecked by remember { mutableStateOf(false) }
    var showInitialOnboarding by remember { mutableStateOf(false) }
    var showReplayOnboarding by remember { mutableStateOf(false) }

    LaunchedEffect(initialSessionChecked, currentUid, authViewModel.isAuthOpen) {
        if (initialSessionChecked && !authViewModel.isAuthOpen) {
            val onboardingUid = currentUid ?: TransactionRepository.LOCAL_OFFLINE_GUEST_UID
            val doneKey = "${KEY_ONBOARDING_DONE}_$onboardingUid"
            if (!uiPrefs.getBoolean(doneKey, false)) {
                showInitialOnboarding = true
            }
        }
    }

    // Khởi tạo bộ âm thanh chạm & rung phản hồi + áp dụng nhanh chế độ Sáng/Tối đã lưu cục bộ
    LaunchedEffect(Unit) {
        VcnFeedbackManager.init(context)
        VcnThemeState.isDark = uiPrefs.getBoolean(KEY_DARK_MODE_CACHE, false)
    }

    // Đảm bảo phiên Firebase (tài khoản thật hoặc Khách ẩn danh) và nạp dữ liệu SQLite + Firestore
    LaunchedEffect(Unit) {
        authViewModel.ensureSessionUid { uid ->
            initialSessionChecked = true
            financeViewModel.loadForUser(uid, migrateOfflineGuest = true)
        }
    }

    fun recoverOfflineSessionAndSync(showFeedback: Boolean) {
        if (authViewModel.userProfile == null && !authViewModel.isAuthOpen) {
            authViewModel.ensureSessionUid { uid ->
                if (!uid.isNullOrBlank()) {
                    if (uiPrefs.getBoolean("${KEY_ONBOARDING_DONE}_${TransactionRepository.LOCAL_OFFLINE_GUEST_UID}", false)) {
                        uiPrefs.edit { putBoolean("${KEY_ONBOARDING_DONE}_$uid", true) }
                    }
                    financeViewModel.loadForUser(uid, forceReload = true, migrateOfflineGuest = true)
                    if (showFeedback) {
                        financeViewModel.showFeedback("Đã kết nối và đồng bộ dữ liệu ngoại tuyến lên Firebase")
                    }
                } else if (showFeedback) {
                    financeViewModel.showFeedback("Chưa có kết nối mạng, dữ liệu vẫn an toàn trên máy")
                }
            }
        } else {
            financeViewModel.syncPendingToCloud(showFeedbackOnResult = showFeedback)
        }
    }

    // Tự động đồng bộ thay đổi ngoại tuyến (SQLite/SharedPreferences) lên Firebase ngay khi có mạng trở lại
    DisposableEffect(context) {
        val mainHandler = Handler(Looper.getMainLooper())
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post {
                    recoverOfflineSessionAndSync(showFeedback = false)
                }
            }
        }
        val registered = if (cm != null) {
            runCatching {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, callback)
                true
            }.getOrDefault(false)
        } else {
            false
        }
        onDispose {
            if (registered && cm != null) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    // Đồng bộ lịch nhắc nhở AlarmManager cục bộ theo cấu hình đã lưu & quyền thông báo của thiết bị này
    LaunchedEffect(
        financeViewModel.isLoading,
        financeViewModel.dailyReminderEnabled,
        financeViewModel.reminderHour,
        financeViewModel.reminderMinute
    ) {
        if (!financeViewModel.isLoading) {
            ReminderScheduler.syncFromSettings(
                context = context,
                enabled = financeViewModel.dailyReminderEnabled,
                hour = financeViewModel.reminderHour,
                minute = financeViewModel.reminderMinute
            )
        }
    }

    // Đồng bộ đơn vị tiền tệ hiển thị toàn ứng dụng (VND / USD)
    LaunchedEffect(financeViewModel.currencyCode) {
        CategoryUiHelper.activeCurrencyCode = financeViewModel.currencyCode
    }

    // Đồng bộ kho biểu tượng (icon) danh mục người dùng chọn trên toàn ứng dụng
    val categoryIconSignature = financeViewModel.categories.map { "${it.name}:${it.iconName}" }
    LaunchedEffect(categoryIconSignature) {
        CategoryUiHelper.syncCategoryIcons(financeViewModel.categories)
    }

    // Đồng bộ Chế độ Sáng/Tối từ Firestore & lưu cache cục bộ
    LaunchedEffect(financeViewModel.isLoading, financeViewModel.darkModeEnabled) {
        if (!financeViewModel.isLoading) {
            VcnThemeState.isDark = financeViewModel.darkModeEnabled
            uiPrefs.edit { putBoolean(KEY_DARK_MODE_CACHE, financeViewModel.darkModeEnabled) }
        }
    }

    // Xử lý nút Back hệ thống: đóng overlay đang mở thay vì thoát thẳng app
    val canHandleBack = !showLaunchSplash && (
        showReplayOnboarding ||
            authViewModel.isAuthOpen ||
            financeViewModel.showAddTransactionSheet ||
            financeViewModel.showPrintPreviewScreen ||
            financeViewModel.showLogoutScreen ||
            financeViewModel.showNextMonthPlanScreen ||
            financeViewModel.showReportsScreen ||
            currentTab != AppTab.Overview
        )

    BackHandler(enabled = canHandleBack) {
        when {
            showReplayOnboarding -> showReplayOnboarding = false
            authViewModel.isAuthOpen -> {
                if (authViewModel.isLoading || isGoogleSigningIn) {
                    // Không hủy ngang khi đang gửi yêu cầu Auth/Google
                } else if (authViewModel.authMode == AuthMode.REGISTER && authViewModel.pendingVerificationEmail != null) {
                    authViewModel.cancelPendingRegistration(goBackToLogin = false)
                } else if (authViewModel.authMode != AuthMode.LOGIN) {
                    authViewModel.switchAuthMode(AuthMode.LOGIN)
                } else {
                    authViewModel.closeAuth {
                        authViewModel.ensureSessionUid { uid ->
                            financeViewModel.loadForUser(uid)
                        }
                    }
                }
            }
            financeViewModel.showAddTransactionSheet -> financeViewModel.closeAddTransaction()
            financeViewModel.showPrintPreviewScreen -> financeViewModel.closePrintPreview()
            financeViewModel.showLogoutScreen -> financeViewModel.closeLogoutConfirm()
            financeViewModel.showNextMonthPlanScreen -> financeViewModel.closeNextMonthPlan()
            financeViewModel.showReportsScreen -> financeViewModel.closeReports()
            currentTab != AppTab.Overview -> currentTab = AppTab.Overview
        }
    }

    val feedback = financeViewModel.feedbackMessage
    LaunchedEffect(feedback) {
        if (!feedback.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedback)
            financeViewModel.consumeFeedback()
        }
    }

    val activeRoute = when {
        showLaunchSplash -> AppRoute.SPLASH
        showInitialOnboarding || showReplayOnboarding -> AppRoute.ONBOARDING
        authViewModel.isAuthOpen -> when (authViewModel.authMode) {
            AuthMode.LOGIN -> AppRoute.AUTH_LOGIN
            AuthMode.REGISTER -> AppRoute.AUTH_REGISTER
            AuthMode.FORGOT_PASSWORD -> AppRoute.AUTH_FORGOT
        }
        financeViewModel.showAddTransactionSheet -> AppRoute.ADD_TRANSACTION
        financeViewModel.showPrintPreviewScreen -> AppRoute.PRINT_PREVIEW
        financeViewModel.showLogoutScreen -> AppRoute.LOGOUT_CONFIRM
        financeViewModel.showNextMonthPlanScreen -> AppRoute.NEXT_MONTH_PLAN
        financeViewModel.showReportsScreen -> AppRoute.REPORTS
        else -> AppRoute.MAIN_TABS
    }

    val isFullScreenOverlay = activeRoute != AppRoute.MAIN_TABS
    val isAuthHeroVisible = activeRoute == AppRoute.AUTH_LOGIN ||
        activeRoute == AppRoute.AUTH_REGISTER ||
        activeRoute == AppRoute.AUTH_FORGOT
    val isEdgeToEdgeHero = activeRoute == AppRoute.SPLASH || isAuthHeroVisible

    fun selectMainTab(tab: AppTab) {
        financeViewModel.closeAllOverlays()
        currentTab = tab
    }

    SideEffect {
        VcnThemeState.isStatusBarOnBrandOrange = isAuthHeroVisible
    }

    Scaffold(
        containerColor = VcnSoftGray,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = VcnDarkSlate,
                    contentColor = Color.White,
                    actionColor = VcnOrange,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !isFullScreenOverlay,
                enter = slideInVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    initialOffsetY = { it }
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffsetY = { it }
                ) + fadeOut(tween(180))
            ) {
                VcnBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        if (tab != currentTab) {
                            VcnFeedbackManager.playTap(rootView)
                        }
                        selectMainTab(tab)
                    },
                    onCenterClick = {
                        VcnFeedbackManager.playToggle(rootView)
                        financeViewModel.openAddTransaction()
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (!isEdgeToEdgeHero) Modifier.statusBarsPadding() else Modifier)
                .then(if (isFullScreenOverlay && activeRoute != AppRoute.SPLASH) Modifier.navigationBarsPadding() else Modifier)
        ) {
            AnimatedContent(
                targetState = activeRoute,
                label = "vcn_root_transition",
                transitionSpec = {
                    val ease = FastOutSlowInEasing
                    when {
                        // Splash thoát mượt nhẹ nhàng sang màn tiếp theo
                        initialState == AppRoute.SPLASH -> {
                            (fadeIn(tween(360, easing = ease)) + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(360, easing = ease)
                            )) togetherWith (fadeOut(tween(260, easing = ease)) + scaleOut(
                                targetScale = 1.04f,
                                animationSpec = tween(260, easing = ease)
                            ))
                        }

                        // Mở / đóng màn hình Nhập chi tiêu nhanh: trượt dọc từ dưới lên
                        targetState == AppRoute.ADD_TRANSACTION -> {
                            (slideInVertically(tween(300, easing = ease)) { it / 3 } + fadeIn(tween(240))) togetherWith
                                fadeOut(tween(180))
                        }
                        initialState == AppRoute.ADD_TRANSACTION -> {
                            fadeIn(tween(240)) togetherWith
                                (slideOutVertically(tween(260, easing = ease)) { it / 3 } + fadeOut(tween(200)))
                        }

                        // Chuyển đổi giữa Đăng nhập -> Đăng ký / Quên mật khẩu (tiến)
                        initialState == AppRoute.AUTH_LOGIN &&
                            (targetState == AppRoute.AUTH_REGISTER || targetState == AppRoute.AUTH_FORGOT) -> {
                            (slideInHorizontally(tween(300, easing = ease)) { it / 4 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260, easing = ease)) { -it / 5 } + fadeOut(tween(200)))
                        }

                        // Quay lại Đăng nhập từ Đăng ký / Quên mật khẩu (lùi)
                        (initialState == AppRoute.AUTH_REGISTER || initialState == AppRoute.AUTH_FORGOT) &&
                            targetState == AppRoute.AUTH_LOGIN -> {
                            (slideInHorizontally(tween(300, easing = ease)) { -it / 4 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260, easing = ease)) { it / 5 } + fadeOut(tween(200)))
                        }

                        // Mở các màn hình chi tiết (Báo cáo, Kế hoạch tháng sau, Bản in A4): đẩy từ phải sang
                        targetState.isDrillInOverlay() && !initialState.isDrillInOverlay() -> {
                            (slideInHorizontally(tween(300, easing = ease)) { it / 3 } + fadeIn(tween(250))) togetherWith
                                (slideOutHorizontally(tween(260, easing = ease)) { -it / 6 } + fadeOut(tween(180)))
                        }

                        // Đóng màn hình chi tiết quay về tab chính: trượt ngược lại sang phải
                        initialState.isDrillInOverlay() && !targetState.isDrillInOverlay() -> {
                            (slideInHorizontally(tween(280, easing = ease)) { -it / 6 } + fadeIn(tween(240))) togetherWith
                                (slideOutHorizontally(tween(280, easing = ease)) { it / 3 } + fadeOut(tween(200)))
                        }

                        // Chuyển tiếp qua lại giữa các màn con (Báo cáo <-> Bản in A4 / Kế hoạch)
                        initialState.isDrillInOverlay() && targetState.isDrillInOverlay() -> {
                            val forward = targetState == AppRoute.PRINT_PREVIEW || targetState == AppRoute.NEXT_MONTH_PLAN
                            val dir = if (forward) 1 else -1
                            (slideInHorizontally(tween(280, easing = ease)) { dir * it / 4 } + fadeIn(tween(240))) togetherWith
                                (slideOutHorizontally(tween(260, easing = ease)) { -dir * it / 5 } + fadeOut(tween(180)))
                        }

                        // Các chuyển cảnh còn lại (Onboarding, Đăng xuất, Auth <-> Main): scale + fade êm mắt
                        else -> {
                            (fadeIn(tween(280, easing = ease)) + scaleIn(
                                initialScale = 0.97f,
                                animationSpec = tween(280, easing = ease)
                            )) togetherWith fadeOut(tween(200, easing = ease))
                        }
                    }
                }
            ) { route ->
                when (route) {
                    AppRoute.SPLASH -> {
                        VcnSplashScreen(
                            onFinished = { showLaunchSplash = false }
                        )
                    }

                    // Màn hình giới thiệu lần đầu cho mỗi tài khoản / Khách hoặc xem lại hướng dẫn
                    AppRoute.ONBOARDING -> {
                        val replay = showReplayOnboarding && !showInitialOnboarding
                        OnboardingScreen(
                            isReplay = replay,
                            onStartClean = {
                                if (showInitialOnboarding) {
                                    val onboardingUid = currentUid ?: TransactionRepository.LOCAL_OFFLINE_GUEST_UID
                                    uiPrefs.edit { putBoolean("${KEY_ONBOARDING_DONE}_$onboardingUid", true) }
                                    showInitialOnboarding = false
                                }
                                showReplayOnboarding = false
                            }
                        )
                    }

                    // Màn hình 1A: Đăng nhập
                    AppRoute.AUTH_LOGIN -> LoginScreen(
                        message = authViewModel.notice,
                        isLoading = authViewModel.isLoading,
                        isGoogleLoading = isGoogleSigningIn,
                        onLogin = { email, password ->
                            authViewModel.login(email, password) {
                                financeViewModel.loadForUser(authViewModel.userProfile?.uid, forceReload = true)
                                currentTab = AppTab.Overview
                            }
                        },
                        onGoogleSignIn = {
                            if (!isGoogleSigningIn && !authViewModel.isLoading) {
                                isGoogleSigningIn = true
                                scope.launch {
                                    val res = GoogleAuthHelper.requestGoogleIdToken(context)
                                    isGoogleSigningIn = false
                                    when (res) {
                                        is GoogleSignInResult.Success -> {
                                            authViewModel.signInWithGoogleIdToken(res.idToken) { upgradedMsg ->
                                                financeViewModel.loadForUser(
                                                    authViewModel.userProfile?.uid,
                                                    forceReload = true
                                                )
                                                currentTab = AppTab.Overview
                                                financeViewModel.showFeedback(
                                                    upgradedMsg ?: "Đăng nhập Google thành công!"
                                                )
                                            }
                                        }
                                        GoogleSignInResult.Cancelled -> Unit
                                        is GoogleSignInResult.Error -> {
                                            authViewModel.reportAuthError(res.message)
                                        }
                                    }
                                }
                            }
                        },
                        onRegister = { authViewModel.switchAuthMode(AuthMode.REGISTER) },
                        onForgotPassword = { authViewModel.switchAuthMode(AuthMode.FORGOT_PASSWORD) },
                        onResendVerification = { email, password ->
                            authViewModel.resendVerification(email, password)
                        },
                        onContinueAsGuest = {
                            authViewModel.closeAuth {
                                authViewModel.ensureSessionUid { uid ->
                                    financeViewModel.loadForUser(uid, migrateOfflineGuest = true)
                                }
                            }
                        }
                    )

                    // Màn hình 1B: Đăng ký (chờ xác minh email xong mới chuyển về Đăng nhập + báo thành công)
                    AppRoute.AUTH_REGISTER -> RegisterScreen(
                        message = authViewModel.notice,
                        isLoading = authViewModel.isLoading,
                        pendingVerificationEmail = authViewModel.pendingVerificationEmail,
                        onRegister = { email, password ->
                            authViewModel.register(email, password)
                        },
                        onCheckVerified = { silent ->
                            authViewModel.checkPendingEmailVerified(
                                silentIfUnverified = silent,
                                onVerified = { successMsg ->
                                    VcnFeedbackManager.playSuccess(rootView)
                                    financeViewModel.showFeedback(successMsg)
                                }
                            )
                        },
                        onResendVerification = {
                            authViewModel.resendPendingVerification()
                        },
                        onCancelVerification = {
                            authViewModel.cancelPendingRegistration(goBackToLogin = false)
                        },
                        onBack = { authViewModel.switchAuthMode(AuthMode.LOGIN) }
                    )

                    // Màn hình 1C: Quên mật khẩu
                    AppRoute.AUTH_FORGOT -> ForgotPasswordScreen(
                        message = authViewModel.notice,
                        isLoading = authViewModel.isLoading,
                        onReset = { email ->
                            authViewModel.resetPassword(email)
                        },
                        onBack = { authViewModel.switchAuthMode(AuthMode.LOGIN) }
                    )

                    // Màn hình 4: Nhập / Sửa chi tiêu nhanh (Full screen)
                    AppRoute.ADD_TRANSACTION -> {
                        AddTransactionSheet(
                            financeViewModel = financeViewModel,
                            editingTransaction = financeViewModel.editingTransaction,
                            onDismiss = { financeViewModel.closeAddTransaction() },
                            onSave = { title, amount, isExpense, category, walletName, note, timestampMillis ->
                                val prevNotifId = financeViewModel.notifications.firstOrNull()?.id
                                financeViewModel.saveTransaction(
                                    title = title,
                                    amount = amount,
                                    isExpense = isExpense,
                                    category = category,
                                    walletName = walletName,
                                    note = note,
                                    timestampMillis = timestampMillis
                                )
                                VcnFeedbackManager.playSuccess(rootView)
                                // Nếu giao dịch vừa chạm ngưỡng 80% / vượt 100% ngân sách và máy đã cấp quyền thông báo -> gửi thông báo hệ thống
                                val newestNotif = financeViewModel.notifications.firstOrNull()
                                if (newestNotif != null && newestNotif.id != prevNotifId) {
                                    ReminderScheduler.sendBudgetAlertNotification(
                                        context = context,
                                        title = newestNotif.title ?: "Cảnh báo ngân sách VCN",
                                        body = newestNotif.message ?: "Một danh mục chi tiêu vừa chạm ngưỡng ngân sách."
                                    )
                                }
                            }
                        )
                    }

                    // Màn hình 7: Xem trước bản in A4 (Full screen)
                    AppRoute.PRINT_PREVIEW -> {
                        ReportDetailDialog(
                            userEmail = authViewModel.userProfile?.email,
                            financeViewModel = financeViewModel,
                            onDismiss = { financeViewModel.closePrintPreview() }
                        )
                    }

                    // Màn hình 10: Đăng xuất (Full screen)
                    AppRoute.LOGOUT_CONFIRM -> {
                        LogoutConfirmDialog(
                            userDisplayName = authViewModel.userProfile?.displayName,
                            userEmail = authViewModel.userProfile?.email,
                            avatarData = financeViewModel.userAvatarData,
                            onConfirmLogout = {
                                financeViewModel.closeLogoutConfirm()
                                ReminderScheduler.cancelReminder(context)
                                authViewModel.logout {
                                    financeViewModel.detachForSignOut()
                                    financeViewModel.showFeedback("Đã đăng xuất khỏi tài khoản VCN")
                                    authViewModel.openAuth(AuthMode.LOGIN)
                                }
                            },
                            onDismiss = { financeViewModel.closeLogoutConfirm() }
                        )
                    }

                    // Màn hình 9: Kế hoạch tháng sau
                    AppRoute.NEXT_MONTH_PLAN -> {
                        NextMonthPlanScreen(
                            financeViewModel = financeViewModel,
                            onBack = { financeViewModel.closeNextMonthPlan() }
                        )
                    }

                    // Màn hình 8: Báo cáo chi tiêu
                    AppRoute.REPORTS -> {
                        ReportsScreen(
                            financeViewModel = financeViewModel,
                            onBack = { financeViewModel.closeReports() },
                            onOpenPrintPreview = { financeViewModel.openPrintPreview() },
                            onOpenNextMonthPlan = { financeViewModel.openNextMonthPlan() }
                        )
                    }

                    // 4 Tab chính (Màn 2, 3, 5, 6) với hiệu ứng lướt ngang theo chiều tab
                    AppRoute.MAIN_TABS -> {
                        AnimatedContent(
                            targetState = currentTab,
                            label = "vcn_tab_transition",
                            transitionSpec = {
                                val direction = if (targetState.orderIndex() >= initialState.orderIndex()) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth -> direction * (fullWidth / 10) }
                                ) + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                                        targetOffsetX = { fullWidth -> -direction * (fullWidth / 12) }
                                    ) + fadeOut(tween(160)))
                            }
                        ) { tab ->
                            when (tab) {
                                AppTab.Overview -> OverviewScreen(
                                    userDisplayName = authViewModel.userProfile?.displayName,
                                    userEmail = authViewModel.userProfile?.email,
                                    financeViewModel = financeViewModel,
                                    onNavigateToTransactions = { currentTab = AppTab.Transactions },
                                    onNavigateToReports = { financeViewModel.openReports() }
                                )

                                AppTab.Transactions -> TransactionsScreen(
                                    financeViewModel = financeViewModel
                                )

                                AppTab.Budget -> BudgetScreen(
                                    financeViewModel = financeViewModel,
                                    onOpenNextMonthPlan = { financeViewModel.openNextMonthPlan() },
                                    onOpenReports = { financeViewModel.openReports() }
                                )

                                AppTab.Profile -> SettingsScreen(
                                    userProfile = authViewModel.userProfile,
                                    financeViewModel = financeViewModel,
                                    onOpenAuth = { authViewModel.openAuth(AuthMode.LOGIN) },
                                    onOpenReports = { financeViewModel.openReports() },
                                    onOpenPrintPreview = { financeViewModel.openPrintPreview() },
                                    onOpenNextMonthPlan = { financeViewModel.openNextMonthPlan() },
                                    onOpenLogout = { financeViewModel.openLogoutConfirm() },
                                    onReplayOnboarding = { showReplayOnboarding = true },
                                    isRealLoggedIn = authViewModel.isRealLoggedIn,
                                    onUpdateDisplayName = { newName, onDone ->
                                        authViewModel.updateDisplayName(newName) { ok, msg ->
                                            financeViewModel.showFeedback(msg)
                                            onDone(ok)
                                        }
                                    },
                                    onSendPasswordReset = { onDone ->
                                        authViewModel.sendPasswordResetForCurrentUser { ok, msg ->
                                            financeViewModel.showFeedback(msg)
                                            onDone(ok)
                                        }
                                    },
                                    onSyncNow = { recoverOfflineSessionAndSync(showFeedback = true) }
                                )

                                else -> OverviewScreen(
                                    userDisplayName = authViewModel.userProfile?.displayName,
                                    userEmail = authViewModel.userProfile?.email,
                                    financeViewModel = financeViewModel,
                                    onNavigateToTransactions = { currentTab = AppTab.Transactions },
                                    onNavigateToReports = { financeViewModel.openReports() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VcnBottomBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onCenterClick: () -> Unit
) {
    Surface(
        color = VcnCardSurface,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTabItem(
                    tab = AppTab.Overview,
                    selected = currentTab == AppTab.Overview,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.Overview) }
                )
                BottomTabItem(
                    tab = AppTab.Transactions,
                    selected = currentTab == AppTab.Transactions,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.Transactions) }
                )
                // Nút + đặt gọn chính giữa thanh điều hướng để không che nội dung màn hình chính
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = onCenterClick,
                        shape = CircleShape,
                        color = VcnOrange,
                        contentColor = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppTab.AddTransaction.icon,
                                contentDescription = "Thêm giao dịch",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                BottomTabItem(
                    tab = AppTab.Budget,
                    selected = currentTab == AppTab.Budget,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.Budget) }
                )
                BottomTabItem(
                    tab = AppTab.Profile,
                    selected = currentTab == AppTab.Profile,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.Profile) }
                )
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: AppTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) VcnOrange else VcnTextSecondary,
        animationSpec = tween(durationMillis = 200),
        label = "bottom_tab_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bottom_tab_scale"
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.title,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .scale(iconScale)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.title,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
