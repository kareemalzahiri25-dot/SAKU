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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetItem
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizeAssetClass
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
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.ui.theme.SakuMintLight
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.SakuPurpleBg
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToPockets: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToGeminiApi: () -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    onLogout: () -> Unit = {},
    dataRepository: DataRepository? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val appPreferences = remember { AppPreferences.getInstance(context) }

    val themeMode by appPreferences.themeMode.collectAsState()
    val appLanguage by appPreferences.appLanguage.collectAsState()
    val biometricEnabled by appPreferences.isBiometricEnabled.collectAsState()
    val notificationEnabled by appPreferences.isNotificationEnabled.collectAsState()
    val userName by appPreferences.userName.collectAsState(initial = "Damar Pratama")
    val userEmail by appPreferences.userEmail.collectAsState(initial = "damar.pratama@email.com")
    val profileImagePath by appPreferences.profileImagePath.collectAsState(initial = null)
    val avatarBitmap = ImageUtils.rememberProfileBitmap(profileImagePath)

    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val dashboardData by resolvedRepository.dashboardData.collectAsState()
    val assetsData by resolvedRepository.assetsData.collectAsState()

    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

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
            .ifEmpty { "DP" }
    }

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showBalanceSourceSheet by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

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

            // 2. User Overview Card (Avatar, Identity, Edit CTA + Income & Expense Summary)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .clip(RoundedCornerShape(20.dp))
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                    ) {
                        Column {
                            // Top Identity Row (Full row clickable to Edit Profile)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onNavigateToEditProfile)
                                    .padding(horizontal = 20.dp, vertical = 18.dp)
                            ) {
                                // Avatar with camera badge
                                Box(modifier = Modifier.size(58.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(if (sakuColors.isDark) SakuEmerald else SakuDarkGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap,
                                                contentDescription = userName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = userInitials,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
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

                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = userName,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.textDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = userEmail,
                                        fontSize = 13.sp,
                                        color = sakuColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Clear Edit Action Pill
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(sakuColors.pillBg)
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Edit),
                                        contentDescription = strings.editProfileAction,
                                        tint = sakuColors.pillText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = strings.editProfileAction,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.pillText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(1.dp)
                                    .background(sakuColors.divider)
                            )

                            // 2-Column Financial Cashflow Summary (Income & Expense ONLY)
                            val incomeDisplayColor = if (sakuColors.isDark) SakuEmeraldLight else SakuIncomeGreen
                            val expenseDisplayColor = if (sakuColors.isDark) sakuColors.logoutText else SakuExpenseRed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = SakuIcons.ArrowInflow),
                                            contentDescription = null,
                                            tint = incomeDisplayColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.income,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = sakuColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    AutoFitSingleLineText(
                                        text = formatRupiah(dashboardData.totalIncome),
                                        color = incomeDisplayColor,
                                        maxFontSize = 16.sp,
                                        minFontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(34.dp)
                                        .background(sakuColors.divider)
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(expenseDisplayColor)
                                        )
                                        Text(
                                            text = strings.expense,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = sakuColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    AutoFitSingleLineText(
                                        text = formatRupiah(dashboardData.totalExpense),
                                        color = expenseDisplayColor,
                                        maxFontSize = 16.sp,
                                        minFontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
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
                    val totalAssetCount = assetsData.assets.size

                    ProfileSettingsCard {
                        ProfileNavigationRow(
                            iconRes = SakuIcons.AiGemini,
                            title = strings.geminiApiTitle,
                            subtitle = strings.geminiApiSubtitle,
                            onClick = onNavigateToGeminiApi
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.AssetBank,
                            title = if (isEn) "Home Balance Sources" else "Sumber Total Saldo",
                            subtitle = if (isEn) "Choose assets counted in Total Balance" else "Pilih aset yang dihitung di Saldo Beranda",
                            enabled = totalAssetCount > 0,
                            onClick = { showBalanceSourceSheet = true }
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
                            subtitle = strings.biometricSubtitle,
                            checked = biometricEnabled,
                            onCheckedChange = handleBiometricToggle
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.Theme,
                            title = strings.themeTitle,
                            subtitle = strings.themeSubtitle,
                            onClick = { showThemeSheet = true }
                        )

                        SettingDivider()

                        ProfileNavigationRow(
                            iconRes = SakuIcons.Language,
                            title = strings.languageTitle,
                            subtitle = strings.languageSubtitle,
                            onClick = { showLanguageSheet = true }
                        )

                        SettingDivider()

                        ProfileSwitchRow(
                            iconRes = SakuIcons.Notification,
                            title = strings.notificationTitle,
                            subtitle = strings.notificationSubtitle,
                            checked = notificationEnabled,
                            onCheckedChange = handleNotificationToggle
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

    if (showBalanceSourceSheet && assetsData.assets.isNotEmpty()) {
        BalanceSourceSelectorBottomSheet(
            assets = assetsData.assets,
            onDismiss = { showBalanceSourceSheet = false },
            onApply = { selectedIds ->
                resolvedRepository.setAssetsIncludedInBalance(selectedIds)
                showBalanceSourceSheet = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isEn) {
                            "Home balance updated (${selectedIds.size} assets selected)"
                        } else {
                            "Sumber Total Saldo diperbarui (${selectedIds.size} aset dipilih)"
                        }
                    )
                }
            }
        )
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            containerColor = sakuColors.surface,
            titleContentColor = sakuColors.textDark,
            textContentColor = sakuColors.textSecondary,
            title = {
                Text(
                    text = strings.logoutConfirmTitle,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.logoutConfirmMessage,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirmDialog = false
                        scope.launch {
                            appPreferences.setLoggedIn(false)
                            onLogout()
                        }
                    }
                ) {
                    Text(
                        text = strings.logoutConfirmBtn,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.logoutText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text(
                        text = strings.cancel,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textSecondary
                    )
                }
            }
        )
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
private fun ProfileNavigationRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SettingIconBox(iconRes = iconRes)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.padding(end = 10.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = sakuColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SettingIconBox(iconRes = iconRes)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.padding(end = 12.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = sakuColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
                val strings = LocalAppStrings.current
                val isEn = strings == EnglishStrings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(sakuColors.pillBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isEn) {
                                "Active: ${labelProvider(selectedOption)}"
                            } else {
                                "Aktif: ${labelProvider(selectedOption)}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.pillText
                        )
                    }
                }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BalanceSourceSelectorBottomSheet(
    assets: List<AssetItem>,
    onDismiss: () -> Unit,
    onApply: (Set<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val isDark = sakuColors.isDark
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedIds by remember(assets) {
        mutableStateOf(assets.filter { it.includeInBalance }.map { it.id }.toSet())
    }
    val previewTotal = remember(assets, selectedIds) {
        assets.filter { it.id in selectedIds }.sumOf { it.amount }
    }
    val cashLiquidIds = remember(assets) {
        assets.filter {
            it.assetClass == AssetClass.CASH || it.assetClass == AssetClass.CASH_RESERVE
        }.map { it.id }.toSet()
    }
    val allAssetIds = remember(assets) {
        assets.map { it.id }.toSet()
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isEn) "Select Balance Sources" else "Pilih Sumber Total Saldo",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = if (isEn) {
                        "Choose which assets count toward your Home Total Balance. Full net worth stays tracked in Assets."
                    } else {
                        "Tentukan aset mana yang dijumlahkan ke Saldo Beranda. Total seluruh aset tetap tercatat di menu Aset."
                    },
                    fontSize = 12.sp,
                    color = sakuColors.textSecondary,
                    lineHeight = 17.sp
                )
            }

            // Quick Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isCashPresetActive = cashLiquidIds.isNotEmpty() && selectedIds == cashLiquidIds
                val isAllPresetActive = allAssetIds.isNotEmpty() && selectedIds == allAssetIds

                BalancePresetPill(
                    label = if (isEn) "Cash & Reserve" else "Hanya Kas & Tunai",
                    isSelected = isCashPresetActive,
                    isDark = isDark,
                    onClick = { selectedIds = cashLiquidIds }
                )
                BalancePresetPill(
                    label = if (isEn) "All Assets" else "Semua Aset",
                    isSelected = isAllPresetActive,
                    isDark = isDark,
                    onClick = { selectedIds = allAssetIds }
                )
            }

            // Asset Checklist
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(assets, key = { it.id }) { asset ->
                    val isSelected = asset.id in selectedIds
                    val (rawTint, rawBg) = when (asset.assetClass) {
                        AssetClass.CASH -> Pair(SakuBlue, SakuBlueBg)
                        AssetClass.EMERGENCY -> Pair(SakuIncomeGreen, SakuEmeraldLight)
                        AssetClass.INVESTMENT -> Pair(SakuPurple, SakuPurpleBg)
                        AssetClass.CASH_RESERVE -> Pair(SakuAmber, SakuAmberBg)
                    }
                    val iconBg = if (isDark) rawTint.copy(alpha = 0.18f) else rawBg
                    val rowBg = if (isSelected) {
                        if (isDark) SakuEmerald.copy(alpha = 0.14f) else SakuMintLight
                    } else {
                        sakuColors.background
                    }
                    val rowBorder = if (isSelected) SakuEmerald else sakuColors.border

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(rowBg, RoundedCornerShape(16.dp))
                            .border(1.dp, rowBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                selectedIds = if (isSelected) {
                                    selectedIds - asset.id
                                } else {
                                    selectedIds + asset.id
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(iconBg, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.forAssetClass(asset.assetClass)),
                                contentDescription = asset.name,
                                tint = rawTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = asset.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${asset.institution} • ${strings.localizeAssetClass(asset.assetClass)}",
                                fontSize = 11.5.sp,
                                color = sakuColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = formatRupiah(asset.amount),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.textDark,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )

                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    color = if (isSelected) SakuEmerald else Color.Transparent,
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .border(
                                    width = if (isSelected) 0.dp else 1.5.dp,
                                    color = if (isSelected) SakuEmerald else sakuColors.border,
                                    shape = RoundedCornerShape(7.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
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

            // Live Total Preview Banner
            val summaryBg = if (isDark) SakuEmerald.copy(alpha = 0.16f) else SakuMintLight
            val summaryTextColor = if (isDark) SakuEmeraldLight else SakuDarkGreen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(summaryBg, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Selected balance total" else "Total Saldo Terpilih",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = sakuColors.textSecondary
                    )
                    Text(
                        text = if (isEn) {
                            "${selectedIds.size} of ${assets.size} assets selected"
                        } else {
                            "${selectedIds.size} dari ${assets.size} aset dipilih"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = summaryTextColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRupiah(previewTotal),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = summaryTextColor,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(sakuColors.background, RoundedCornerShape(14.dp))
                        .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEn) "Cancel" else "Batal",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(sakuColors.chipActiveBg, RoundedCornerShape(14.dp))
                        .clickable { onApply(selectedIds) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEn) "Apply" else "Terapkan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.chipActiveText
                    )
                }
            }
        }
    }
}

@Composable
private fun BalancePresetPill(
    label: String,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) {
        if (isDark) SakuEmerald.copy(alpha = 0.22f) else SakuMintLight
    } else {
        sakuColors.background
    }
    val borderColor = if (isSelected) SakuEmerald else sakuColors.border
    val textColor = if (isSelected) {
        if (isDark) SakuEmeraldLight else SakuDarkGreen
    } else {
        sakuColors.textSecondary
    }

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor, RoundedCornerShape(999.dp))
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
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
