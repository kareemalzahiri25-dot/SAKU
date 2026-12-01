package com.saku.app.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppLanguage
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.preference.ThemeMode
import com.saku.app.security.BiometricAvailability
import com.saku.app.security.BiometricHelper
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.ui.theme.SakuMintLight
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToPockets: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToGeminiApi: () -> Unit = {},
    onNavigateToBalanceSources: () -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    onLogout: () -> Unit = {},
    dataRepository: DataRepository? = null,
    showProfileUpdatedNotice: Boolean = false,
    onProfileUpdatedNoticeShown: () -> Unit = {},
    showBalanceSourcesUpdatedNotice: Boolean = false,
    onBalanceSourcesUpdatedNoticeShown: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val appPreferences = remember { AppPreferences.getInstance(context) }

    val themeMode by appPreferences.themeMode.collectAsState()
    val appLanguage by appPreferences.appLanguage.collectAsState()
    val biometricEnabled by appPreferences.isBiometricEnabled.collectAsState()
    val notificationEnabled by appPreferences.isNotificationEnabled.collectAsState()
    val userName by appPreferences.userName.collectAsState(initial = "")
    val userEmail by appPreferences.userEmail.collectAsState(initial = "")
    val profileImagePath by appPreferences.profileImagePath.collectAsState(initial = null)
    val avatarBitmap = ImageUtils.rememberProfileBitmap(profileImagePath)

    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val dashboardData by resolvedRepository.dashboardData.collectAsState()

    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(showProfileUpdatedNotice) {
        if (showProfileUpdatedNotice) {
            onProfileUpdatedNoticeShown()
            snackbarHostState.showSnackbar(strings.profileUpdatedSuccess)
        }
    }

    LaunchedEffect(showBalanceSourcesUpdatedNotice) {
        if (showBalanceSourcesUpdatedNotice) {
            onBalanceSourcesUpdatedNoticeShown()
            snackbarHostState.showSnackbar(strings.balanceSourcesUpdatedSuccess)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        appPreferences.setNotificationEnabled(granted)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) {
                    if (isEn) "Budget notifications enabled" else "Notifikasi anggaran diaktifkan"
                } else {
                    if (isEn) "Notification permission denied" else "Izin notifikasi ditolak"
                }
            )
        }
    }

    val userInitials = remember(userName) {
        userName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
    }

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var showLoadDummyDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }

    val handleBiometricToggle: (Boolean) -> Unit = { targetState ->
        if (targetState) {
            if (activity != null) {
                when (BiometricHelper.checkAvailability(context)) {
                    BiometricAvailability.AVAILABLE -> {
                        BiometricHelper.showBiometricPrompt(
                            activity = activity,
                            title = strings.biometricPromptTitle,
                            subtitle = strings.biometricPromptSubtitle,
                            negativeButtonText = strings.biometricPromptNegative,
                            onSuccess = {
                                appPreferences.setBiometricSessionUnlocked(true)
                                appPreferences.setBiometricEnabled(true)
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.biometricEnabledSuccess)
                                }
                            },
                            onCancel = {},
                            onError = {
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.biometricAuthFailed)
                                }
                            }
                        )
                    }
                    BiometricAvailability.NOT_ENROLLED -> {
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.biometricNotEnrolled)
                        }
                    }
                    else -> {
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.biometricNotAvailable)
                        }
                    }
                }
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.biometricNotAvailable)
                }
            }
        } else {
            appPreferences.setBiometricEnabled(false)
            scope.launch {
                snackbarHostState.showSnackbar(strings.biometricDisabledSuccess)
            }
        }
    }

    val handleNotificationToggle: (Boolean) -> Unit = { enabled ->
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                appPreferences.setNotificationEnabled(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            appPreferences.setNotificationEnabled(enabled)
        }
    }

    SakuAdaptiveMainScaffold(
        selectedTab = 3,
        onTabSelected = { tab ->
            when (tab) {
                0 -> onNavigateToHome()
                1 -> onNavigateToPockets()
                2 -> onNavigateToReports()
                3 -> { /* already here */ }
            }
        },
        onFabClick = onNavigateToAdd,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Screen Header
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = strings.title,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.profileSubtitle,
                            fontSize = 13.sp,
                            color = sakuColors.textSecondary
                        )
                    }
                }
            }

            // 2. Clean User Identity Card (Full card clickable to Edit Profile, no "Ubah" pill)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .clip(RoundedCornerShape(20.dp))
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .clickable(role = Role.Button, onClick = onNavigateToEditProfile)
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Box(modifier = Modifier.size(56.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(if (sakuColors.isDark) SakuEmerald else SakuDarkGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap,
                                        contentDescription = userName.ifBlank { strings.editProfileTitle },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (userInitials.isNotEmpty()) {
                                    Text(
                                        text = userInitials,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Profile),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                                    .background(sakuColors.surface, CircleShape)
                                    .border(1.dp, sakuColors.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Camera),
                                    contentDescription = null,
                                    tint = sakuColors.title,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        val displayName = userName.ifBlank {
                            if (isEn) "SAKU User" else "Pengguna SAKU"
                        }
                        val displayEmail = userEmail.ifBlank {
                            if (isEn) "Tap to set up profile" else "Ketuk untuk atur profil"
                        }

                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = displayName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.textDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = displayEmail,
                                fontSize = 13.sp,
                                color = sakuColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Icon(
                            painter = painterResource(id = SakuIcons.ChevronRight),
                            contentDescription = strings.editProfileTitle,
                            tint = sakuColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 2b. Opsi 1: Dual Bento Cashflow Cards (Income & Expense)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    val incomeAmount = abs(dashboardData.totalIncome)
                    val expenseAmount = abs(dashboardData.totalExpense)
                    val totalCashflow = incomeAmount + expenseAmount
                    val incomeShare = if (totalCashflow > 0L) {
                        (incomeAmount.toFloat() / totalCashflow.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val expenseVsIncomeRatio = if (incomeAmount > 0L) {
                        (expenseAmount.toFloat() / incomeAmount.toFloat()).coerceIn(0f, 1f)
                    } else if (expenseAmount > 0L) {
                        1f
                    } else {
                        0f
                    }
                    val incomePercent = (incomeShare * 100f).roundToInt()
                    val expensePercent = if (incomeAmount > 0L) {
                        ((expenseAmount.toFloat() / incomeAmount.toFloat()) * 100f).roundToInt()
                    } else {
                        0
                    }

                    val incomeColor = if (sakuColors.isDark) SakuEmeraldLight else SakuIncomeGreen
                    val incomeBadgeBg = if (sakuColors.isDark) SakuEmerald.copy(alpha = 0.18f) else SakuMintLight
                    val expenseColor = if (sakuColors.isDark) sakuColors.logoutText else SakuExpenseRed
                    val expenseBadgeBg = if (sakuColors.isDark) sakuColors.logoutBg else Color(0xFFFEE2E2)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CashflowProfileBentoCard(
                            label = strings.income,
                            amountText = "+${formatRupiah(incomeAmount)}",
                            captionText = if (isEn) "$incomePercent% of cashflow" else "$incomePercent% arus kas",
                            progress = incomeShare,
                            iconRes = SakuIcons.ArrowInflow,
                            accentColor = incomeColor,
                            badgeBg = incomeBadgeBg,
                            modifier = Modifier.weight(1f)
                        )

                        CashflowProfileBentoCard(
                            label = strings.expense,
                            amountText = "-${formatRupiah(expenseAmount)}",
                            captionText = if (isEn) "$expensePercent% of income" else "$expensePercent% dari masuk",
                            progress = expenseVsIncomeRatio,
                            iconRes = SakuIcons.ArrowOutflow,
                            accentColor = expenseColor,
                            badgeBg = expenseBadgeBg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Group 1: Account & Financial
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSectionLabel(strings.sectionAccountSettings)
                }
            }

            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSettingsCard {
                        ProfileNavigationRow(
                            iconRes = SakuIcons.Key,
                            title = strings.apiSettingsTitle,
                            onClick = onNavigateToGeminiApi
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.AssetBank,
                            title = strings.balanceSourceTitle,
                            onClick = onNavigateToBalanceSources
                        )
                    }
                }
            }

            // 4. Group 2: Security & Preferences
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSectionLabel(strings.sectionSecurityPreferences)
                }
            }

            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSettingsCard {
                        ProfileSwitchRow(
                            iconRes = SakuIcons.Fingerprint,
                            title = strings.biometricTitle,
                            checked = biometricEnabled,
                            onCheckedChange = handleBiometricToggle
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.Theme,
                            title = strings.themeTitle,
                            onClick = { showThemeSheet = true }
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.Language,
                            title = strings.languageTitle,
                            onClick = { showLanguageSheet = true }
                        )

                        SettingDivider()

                        ProfileSwitchRow(
                            iconRes = SakuIcons.Notification,
                            title = strings.notificationTitle,
                            checked = notificationEnabled,
                            onCheckedChange = handleNotificationToggle
                        )
                    }
                }
            }

            // 4b. Group 3: Demo Data Controls
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSectionLabel(strings.sectionDemoData)
                }
            }

            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSettingsCard {
                        ProfileNavigationRow(
                            iconRes = SakuIcons.Pockets,
                            title = strings.loadDummyDataTitle,
                            onClick = { showLoadDummyDialog = true }
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.Delete,
                            title = strings.clearAllDataTitle,
                            onClick = { showClearDataDialog = true }
                        )
                    }
                }
            }

            // 5. Logout Button + App Version Footer
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(sakuColors.logoutBg)
                                .border(1.dp, sakuColors.logoutBorder, RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button) { showLogoutConfirmDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(sakuColors.logoutIconBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Logout),
                                        contentDescription = null,
                                        tint = sakuColors.logoutText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.logoutButton,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.logoutText
                                )
                            }
                        }

                        Text(
                            text = "SAKU • v1.0",
                            fontSize = 11.sp,
                            color = sakuColors.textMuted
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showThemeSheet) {
        ProfileOptionSelectorBottomSheet(
            title = strings.themeTitle,
            subtitle = strings.themeSubtitle,
            options = ThemeMode.entries,
            selectedOption = themeMode,
            labelProvider = { it.getDisplayName(appLanguage) },
            onSelect = { mode ->
                appPreferences.setThemeMode(mode)
                showThemeSheet = false
            },
            onDismiss = { showThemeSheet = false }
        )
    }

    if (showLanguageSheet) {
        ProfileOptionSelectorBottomSheet(
            title = strings.languageTitle,
            subtitle = strings.languageSubtitle,
            options = AppLanguage.entries,
            selectedOption = appLanguage,
            labelProvider = { it.displayName },
            onSelect = { lang ->
                appPreferences.setAppLanguage(lang)
                showLanguageSheet = false
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showLogoutConfirmDialog) {
        ProfileConfirmDialog(
            title = strings.logoutConfirmTitle,
            message = strings.logoutConfirmMessage,
            confirmText = strings.logoutConfirmBtn,
            cancelText = strings.cancel,
            confirmColor = sakuColors.logoutText,
            onConfirm = {
                showLogoutConfirmDialog = false
                scope.launch {
                    appPreferences.setLoggedIn(false)
                    onLogout()
                }
            },
            onDismiss = { showLogoutConfirmDialog = false }
        )
    }

    if (showLoadDummyDialog) {
        ProfileConfirmDialog(
            title = strings.loadDummyConfirmTitle,
            message = strings.loadDummyConfirmMessage,
            confirmText = strings.loadDummyConfirmBtn,
            cancelText = strings.cancel,
            confirmColor = sakuColors.primary,
            onConfirm = {
                showLoadDummyDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        resolvedRepository.seedDummyData(replaceExisting = true)
                    }
                    snackbarHostState.showSnackbar(strings.dummyDataLoadedSuccess)
                }
            },
            onDismiss = { showLoadDummyDialog = false }
        )
    }

    if (showClearDataDialog) {
        ProfileConfirmDialog(
            title = strings.clearDataConfirmTitle,
            message = strings.clearDataConfirmMessage,
            confirmText = strings.clearDataConfirmBtn,
            cancelText = strings.cancel,
            confirmColor = sakuColors.logoutText,
            onConfirm = {
                showClearDataDialog = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        resolvedRepository.clearAllData()
                    }
                    snackbarHostState.showSnackbar(strings.allDataClearedSuccess)
                }
            },
            onDismiss = { showClearDataDialog = false }
        )
    }
}

@Composable
private fun ProfileConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    confirmColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = sakuColors.surface,
        titleContentColor = sakuColors.textDark,
        textContentColor = sakuColors.textSecondary,
        title = {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmText,
                    fontWeight = FontWeight.Bold,
                    color = confirmColor
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelText,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
            }
        }
    )
}

@Composable
private fun CashflowProfileBentoCard(
    label: String,
    amountText: String,
    captionText: String,
    progress: Float,
    @DrawableRes iconRes: Int,
    accentColor: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(18.dp))
            .background(sakuColors.surface, RoundedCornerShape(18.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
            .semantics(mergeDescendants = true) {}
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AutoFitSingleLineText(
            text = amountText,
            color = accentColor,
            maxFontSize = 17.sp,
            minFontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(sakuColors.trackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor)
                )
            }
            Text(
                text = captionText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = sakuColors.textSecondary,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun ProfileSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(vertical = 4.dp)
    ) {
        Column(content = content)
    }
}

@Composable
private fun ProfileSettingRowLayout(
    @DrawableRes iconRes: Int,
    title: String,
    role: Role,
    enabled: Boolean = true,
    onClick: () -> Unit,
    trailingContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(enabled = enabled, role = role, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SettingIconBox(iconRes = iconRes)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp)
            )
        }
        trailingContent()
    }
}

@Composable
private fun ProfileNavigationRow(
    @DrawableRes iconRes: Int,
    title: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    ProfileSettingRowLayout(
        iconRes = iconRes,
        title = title,
        role = Role.Button,
        enabled = enabled,
        onClick = onClick
    ) {
        Icon(
            painter = painterResource(id = SakuIcons.ChevronRight),
            contentDescription = null,
            tint = sakuColors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ProfileSwitchRow(
    @DrawableRes iconRes: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ProfileSettingRowLayout(
        iconRes = iconRes,
        title = title,
        role = Role.Switch,
        onClick = { onCheckedChange(!checked) }
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (sakuColors.isDark) SakuEmerald else SakuDarkGreen,
                uncheckedThumbColor = if (sakuColors.isDark) sakuColors.textSecondary else Color.White,
                uncheckedTrackColor = sakuColors.trackBg,
                uncheckedBorderColor = sakuColors.border
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ProfileOptionSelectorBottomSheet(
    title: String,
    subtitle: String,
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = sakuColors.isDark

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sakuColors.surface,
        contentColor = sakuColors.textDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = sakuColors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            options.forEach { option ->
                val isSelected = option == selectedOption
                val rowBg = if (isSelected) {
                    if (isDark) SakuEmerald.copy(alpha = 0.16f) else SakuMintLight
                } else {
                    sakuColors.background
                }
                val rowBorder = if (isSelected) SakuEmerald else sakuColors.border
                val labelColor = if (isSelected) {
                    if (isDark) SakuEmeraldLight else SakuDarkGreen
                } else {
                    sakuColors.textDark
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(rowBg, RoundedCornerShape(14.dp))
                        .border(1.dp, rowBorder, RoundedCornerShape(14.dp))
                        .clickable { onSelect(option) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labelProvider(option),
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(SakuEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Check),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingIconBox(@DrawableRes iconRes: Int) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(sakuColors.iconBoxBg, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = sakuColors.iconBoxTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun SettingDivider() {
    Row(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.width(66.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(sakuColors.divider)
        )
    }
}

@Composable
fun ProfileBottomBar(
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    SakuBottomNavigation(
        selectedTab = 3,
        onTabSelected = onTabSelected,
        onFabClick = onFabClick
    )
}

@Preview(name = "Profile Screen", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun ProfileScreenPreview() {
    SAKUTheme(darkTheme = false) {
        ProfileScreen()
    }
}

@Preview(name = "Profile Screen - Dark", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun ProfileScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        ProfileScreen()
    }
}
