package com.saku.app.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.remote.GeminiReceiptService
import com.saku.app.data.remote.GeminiResult
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuIcons
import kotlinx.coroutines.launch

private const val GOOGLE_AI_STUDIO_API_KEY_URL = "https://aistudio.google.com/app/apikey"

private sealed interface GeminiConnectionResult {
    data class NotConnected(val hasSavedKey: Boolean) : GeminiConnectionResult
    data class Success(val maskedKey: String) : GeminiConnectionResult
    data class Failure(val message: String, val canRetry: Boolean) : GeminiConnectionResult
}

private enum class ApiBadgeStatus {
    NONE,
    CONNECTED,
    DISCONNECTED
}

@Suppress("DEPRECATION")
@Composable
fun GeminiApiScreen(
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val appPreferences = remember(context) { AppPreferences.getInstance(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val savedApiKey by appPreferences.geminiApiKey.collectAsState()
    val isApiVerified by appPreferences.isGeminiApiVerified.collectAsState()

    var draftKey by remember(savedApiKey) { mutableStateOf(savedApiKey) }
    var isKeyVisible by remember { mutableStateOf(false) }
    var emptyFieldError by remember { mutableStateOf(false) }
    var isTestingApi by remember { mutableStateOf(false) }
    var revealTestButtonWhenConnected by remember { mutableStateOf(false) }
    var connectionBadgeStatus by remember {
        mutableStateOf(
            if (isApiVerified && savedApiKey.isNotBlank()) ApiBadgeStatus.CONNECTED else ApiBadgeStatus.NONE
        )
    }
    var connectionPopupResult by remember { mutableStateOf<GeminiConnectionResult?>(null) }

    LaunchedEffect(Unit) {
        if (!isApiVerified) {
            connectionPopupResult = GeminiConnectionResult.NotConnected(
                hasSavedKey = savedApiKey.isNotBlank()
            )
        }
    }

    fun syncBadgeOnDraftEdit(nextValue: String) {
        val trimmed = nextValue.trim()
        connectionBadgeStatus = if (trimmed.isNotBlank() && isApiVerified && trimmed == savedApiKey.trim()) {
            ApiBadgeStatus.CONNECTED
        } else {
            ApiBadgeStatus.NONE
        }
    }

    fun testConnection() {
        if (isTestingApi) return
        focusManager.clearFocus()

        val trimmed = draftKey.trim()
        if (trimmed.isBlank()) {
            emptyFieldError = true
            connectionBadgeStatus = ApiBadgeStatus.DISCONNECTED
            appPreferences.setGeminiApiKey("", isVerified = false)
            connectionPopupResult = GeminiConnectionResult.Failure(
                message = if (isEn) {
                    "Please enter your Gemini API Key first before testing the connection."
                } else {
                    "Masukkan API Key Gemini terlebih dahulu sebelum melakukan tes koneksi."
                },
                canRetry = false
            )
            return
        }

        emptyFieldError = false
        isTestingApi = true
        appPreferences.setGeminiApiKey(trimmed, isVerified = false)

        scope.launch {
            when (val res = GeminiReceiptService.verifyApiKey(trimmed, isEn)) {
                is GeminiResult.Success -> {
                    appPreferences.setGeminiApiVerified(true)
                    connectionBadgeStatus = ApiBadgeStatus.CONNECTED
                    revealTestButtonWhenConnected = false
                    connectionPopupResult = GeminiConnectionResult.Success(
                        maskedKey = maskApiKey(trimmed) ?: "••••"
                    )
                }

                is GeminiResult.Error -> {
                    appPreferences.setGeminiApiVerified(false)
                    connectionBadgeStatus = ApiBadgeStatus.DISCONNECTED
                    revealTestButtonWhenConnected = false
                    connectionPopupResult = GeminiConnectionResult.Failure(
                        message = res.message,
                        canRetry = true
                    )
                }
            }
            isTestingApi = false
        }
    }

    val hasInputKey = draftKey.trim().isNotBlank()
    val isCurrentKeyConnected = connectionBadgeStatus == ApiBadgeStatus.CONNECTED &&
        hasInputKey &&
        draftKey.trim() == savedApiKey.trim()
    val showTestButton = hasInputKey && (!isCurrentKeyConnected || revealTestButtonWhenConnected || isTestingApi)

    SakuAdaptiveFormScaffold(
        includeImePadding = true,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Header
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSubPageHeader(
                        title = strings.geminiApiTitle,
                        backDescription = strings.back,
                        onBackClick = onNavigateBack
                    )
                }
            }

            // 2. Clean Direct API Key Form & Conditional Test Connection Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            // Title + Connection Status Badge (Check / Cross)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.enterApiKeyBtn,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.textDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                AnimatedVisibility(
                                    visible = connectionBadgeStatus != ApiBadgeStatus.NONE,
                                    enter = fadeIn(tween(180)),
                                    exit = fadeOut(tween(150))
                                ) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ApiConnectionStatusBadge(
                                        status = connectionBadgeStatus,
                                        isEn = isEn
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.size(14.dp))

                            // Direct Form Input (without redundant "Gemini API Key" label)
                            SakuProfileTextField(
                                label = null,
                                value = draftKey,
                                onValueChange = {
                                    draftKey = it
                                    if (emptyFieldError && it.isNotBlank()) emptyFieldError = false
                                    syncBadgeOnDraftEdit(it)
                                },
                                placeholder = strings.geminiApiKeyPlaceholder,
                                leadingIconRes = SakuIcons.Key,
                                isError = emptyFieldError,
                                errorMessage = if (emptyFieldError) {
                                    if (isEn) "API Key cannot be empty" else "API Key tidak boleh kosong"
                                } else null,
                                visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (draftKey.trim().isNotBlank()) {
                                            testConnection()
                                        } else {
                                            focusManager.clearFocus()
                                        }
                                    }
                                ),
                                onFocusChange = { focused ->
                                    if (focused && connectionBadgeStatus == ApiBadgeStatus.CONNECTED) {
                                        revealTestButtonWhenConnected = true
                                    }
                                },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (draftKey.isEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                                                    if (clipText.isNotBlank()) {
                                                        draftKey = clipText
                                                        emptyFieldError = false
                                                        syncBadgeOnDraftEdit(clipText)
                                                    }
                                                },
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = SakuIcons.Paste),
                                                    contentDescription = if (isEn) "Paste API Key" else "Tempel API Key",
                                                    tint = sakuColors.textSecondary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    val hadSavedKey = savedApiKey.isNotBlank()
                                                    draftKey = ""
                                                    emptyFieldError = false
                                                    connectionBadgeStatus = ApiBadgeStatus.NONE
                                                    revealTestButtonWhenConnected = false
                                                    if (hadSavedKey) {
                                                        appPreferences.setGeminiApiKey("", isVerified = false)
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar(
                                                                if (isEn) "API Key removed." else "API Key dihapus."
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = SakuIcons.Delete),
                                                    contentDescription = if (isEn) "Clear API Key" else "Kosongkan API Key",
                                                    tint = sakuColors.logoutText,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { isKeyVisible = !isKeyVisible },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(id = if (isKeyVisible) SakuIcons.EyeOff else SakuIcons.Eye),
                                                contentDescription = if (isKeyVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                                                tint = sakuColors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            )

                            // Conditional Primary Button: Tes Koneksi
                            // Hidden when the current key is already verified unless the user taps/focuses the form.
                            AnimatedVisibility(
                                visible = showTestButton,
                                enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                                exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                            ) {
                                Box(modifier = Modifier.padding(top = 16.dp)) {
                                    Button(
                                        onClick = { testConnection() },
                                        enabled = !isTestingApi,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = sakuColors.chipActiveBg,
                                            contentColor = sakuColors.chipActiveText,
                                            disabledContainerColor = sakuColors.chipActiveBg.copy(alpha = 0.7f),
                                            disabledContentColor = sakuColors.chipActiveText
                                        )
                                    ) {
                                        if (isTestingApi) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = sakuColors.chipActiveText
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isEn) "Testing connection..." else "Menguji koneksi...",
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Text(
                                                text = strings.testConnectionBtn,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Reconstructed Google AI Studio Action Card & Concise Setup Steps
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = sakuColors.surfaceVariant,
                                border = BorderStroke(1.dp, sakuColors.border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(sakuColors.iconBoxBg)
                                                .border(1.dp, sakuColors.border, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = SakuIcons.Key),
                                                contentDescription = null,
                                                tint = sakuColors.iconBoxTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = if (isEn) "Get Key in Google AI Studio" else "Ambil Key di Google AI Studio",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.textDark
                                            )
                                            Text(
                                                text = if (isEn) {
                                                    "Create a free Gemini API Key from your Google account, then paste it above."
                                                } else {
                                                    "Buat API Key gratis dari akun Google Anda, lalu salin ke kolom di atas."
                                                },
                                                fontSize = 12.sp,
                                                color = sakuColors.textSecondary,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(sakuColors.cardBg)
                                            .border(1.dp, sakuColors.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) {
                                                try {
                                                    uriHandler.openUri(GOOGLE_AI_STUDIO_API_KEY_URL)
                                                } catch (_: Exception) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            if (isEn) "Could not open browser" else "Tidak dapat membuka browser"
                                                        )
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (isEn) "Open Google AI Studio" else "Buka Google AI Studio",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sakuColors.primary
                                            )
                                            Icon(
                                                painter = painterResource(id = SakuIcons.LinkExt),
                                                contentDescription = null,
                                                tint = sakuColors.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GuideStepItem(
                                    number = "1",
                                    text = if (isEn) "Select \"Create API key\" in Google AI Studio and copy the key."
                                    else "Pilih \"Create API key\" di AI Studio lalu salin kuncinya."
                                )
                                GuideStepItem(
                                    number = "2",
                                    text = if (isEn) "Paste the key above and tap \"Test Connection\"."
                                    else "Tempel key di atas lalu ketuk tombol \"Tes Koneksi\"."
                                )
                                GuideStepItem(
                                    number = "3",
                                    text = if (isEn) "A green check badge confirms AI receipt scanning is ready."
                                    else "Badge centang menandakan fitur scan struk AI siap dipakai."
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    connectionPopupResult?.let { result ->
        GeminiConnectionResultDialog(
            result = result,
            isEn = isEn,
            onDismiss = { connectionPopupResult = null },
            onRetry = {
                connectionPopupResult = null
                testConnection()
            }
        )
    }
}

@Composable
private fun GeminiConnectionResultDialog(
    result: GeminiConnectionResult,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GeminiConnectionResultCard(
            result = result,
            isEn = isEn,
            onDismiss = onDismiss,
            onRetry = onRetry
        )
    }
}

@Composable
private fun GeminiConnectionResultCard(
    result: GeminiConnectionResult,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val isSuccess = result is GeminiConnectionResult.Success
    val isNotConnected = result is GeminiConnectionResult.NotConnected

    val iconBg = when {
        isSuccess && sakuColors.isDark -> SakuEmerald.copy(alpha = 0.18f)
        isSuccess -> Color(0xFFECFDF5)
        isNotConnected && sakuColors.isDark -> SakuAmber.copy(alpha = 0.16f)
        isNotConnected -> SakuAmberBg
        else -> sakuColors.logoutBg
    }
    val iconBorder = when {
        isSuccess -> SakuEmerald.copy(alpha = 0.4f)
        isNotConnected -> SakuAmber.copy(alpha = 0.45f)
        else -> sakuColors.logoutBorder
    }
    val successTint = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
    val notConnectedTint = if (sakuColors.isDark) Color(0xFFFBBF24) else SakuAmber

    Surface(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = sakuColors.surface,
        border = BorderStroke(1.dp, sakuColors.border),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(iconBg)
                    .border(1.dp, iconBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isSuccess -> Icon(
                        painter = painterResource(id = SakuIcons.Check),
                        contentDescription = null,
                        tint = successTint,
                        modifier = Modifier.size(26.dp)
                    )

                    isNotConnected -> Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = notConnectedTint,
                        modifier = Modifier.size(28.dp)
                    )

                    else -> Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = sakuColors.logoutText,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when (result) {
                        is GeminiConnectionResult.Success -> {
                            if (isEn) "Connection Successful" else "Koneksi Berhasil"
                        }

                        is GeminiConnectionResult.NotConnected -> {
                            if (isEn) "API Not Connected" else "API Belum Terhubung"
                        }

                        is GeminiConnectionResult.Failure -> {
                            if (isEn) "Connection Failed" else "Koneksi Gagal"
                        }
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when (result) {
                        is GeminiConnectionResult.Success -> {
                            if (isEn) {
                                "Your Gemini API Key is active and verified. AI receipt scanning is ready to use."
                            } else {
                                "Gemini API Key aktif dan terverifikasi. Fitur Scan Struk AI siap digunakan."
                            }
                        }

                        is GeminiConnectionResult.NotConnected -> {
                            if (result.hasSavedKey) {
                                if (isEn) {
                                    "Your API Key is saved, but not verified yet. Tap \"Test Connection\" to activate AI scanning."
                                } else {
                                    "API Key Anda sudah tersimpan, tetapi belum terverifikasi. Ketuk \"Tes Koneksi\" untuk mengaktifkan fitur scan AI."
                                }
                            } else {
                                if (isEn) {
                                    "Enter your Gemini API Key first to access the AI receipt scanning feature."
                                } else {
                                    "Masukkan API Key Gemini Anda terlebih dahulu untuk mengakses fitur scan dengan AI."
                                }
                            }
                        }

                        is GeminiConnectionResult.Failure -> result.message
                    },
                    fontSize = 13.sp,
                    color = sakuColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
            }

            val (primaryLabel, primaryAction, secondaryAction) = when (result) {
                is GeminiConnectionResult.Success -> Triple(
                    if (isEn) "Done" else "Selesai",
                    onDismiss,
                    null
                )

                is GeminiConnectionResult.NotConnected -> {
                    if (result.hasSavedKey) {
                        Triple(
                            if (isEn) "Test Connection" else "Tes Koneksi",
                            onRetry,
                            (if (isEn) "Close" else "Tutup") to onDismiss
                        )
                    } else {
                        Triple(
                            if (isEn) "Enter API Key" else "Isi API Key",
                            onDismiss,
                            null
                        )
                    }
                }

                is GeminiConnectionResult.Failure -> {
                    if (result.canRetry) {
                        Triple(
                            if (isEn) "Try Again" else "Coba Lagi",
                            onRetry,
                            (if (isEn) "Edit Key" else "Perbaiki Key") to onDismiss
                        )
                    } else {
                        Triple(
                            if (isEn) "Enter API Key" else "Isi API Key",
                            onDismiss,
                            null
                        )
                    }
                }
            }

            if (result is GeminiConnectionResult.Success) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.trackBg)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.Key),
                        contentDescription = null,
                        tint = sakuColors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "API Key: ${result.maskedKey}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (secondaryAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = secondaryAction.second,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, sakuColors.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = sakuColors.surface,
                            contentColor = sakuColors.textDark
                        )
                    ) {
                        Text(
                            text = secondaryAction.first,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = primaryAction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sakuColors.chipActiveBg,
                            contentColor = sakuColors.chipActiveText
                        )
                    ) {
                        Text(
                            text = primaryLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Button(
                    onClick = primaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sakuColors.chipActiveBg,
                        contentColor = sakuColors.chipActiveText
                    )
                ) {
                    Text(
                        text = primaryLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ApiConnectionStatusBadge(
    status: ApiBadgeStatus,
    isEn: Boolean
) {
    val sakuColors = LocalSakuColors.current
    val isConnected = status == ApiBadgeStatus.CONNECTED
    val bgColor = when {
        isConnected && sakuColors.isDark -> SakuEmerald.copy(alpha = 0.18f)
        isConnected -> Color(0xFFECFDF5)
        else -> sakuColors.logoutBg
    }
    val borderColor = if (isConnected) SakuEmerald.copy(alpha = 0.45f) else sakuColors.logoutBorder
    val contentTint = when {
        isConnected && sakuColors.isDark -> SakuEmeraldLight
        isConnected -> SakuDarkGreen
        else -> sakuColors.logoutText
    }
    val label = when {
        isConnected && isEn -> "Connected"
        isConnected -> "Terhubung"
        isEn -> "Not Connected"
        else -> "Tidak Terhubung"
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(id = if (isConnected) SakuIcons.Check else SakuIcons.Close),
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(if (isConnected) 13.dp else 12.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GuideStepItem(number: String, text: String) {
    val sakuColors = LocalSakuColors.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(sakuColors.pillBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.pillText
            )
        }
        Text(
            text = text,
            fontSize = 12.5.sp,
            color = sakuColors.textSecondary,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun maskApiKey(key: String): String? {
    val trimmed = key.trim()
    if (trimmed.isBlank()) return null
    return if (trimmed.length <= 10) {
        "••••••••"
    } else {
        "${trimmed.take(6)}••••••••${trimmed.takeLast(4)}"
    }
}

@Preview(name = "Gemini API - Light Mode", device = Devices.PIXEL_7)
@Composable
private fun GeminiApiScreenPreview() {
    SAKUTheme(darkTheme = false) {
        GeminiApiScreen()
    }
}

@Preview(name = "Gemini API - Dark Mode", device = Devices.PIXEL_7)
@Composable
private fun GeminiApiScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        GeminiApiScreen()
    }
}

@Preview(name = "Gemini Popup - Not Connected", showBackground = true, backgroundColor = 0xFF1F2937)
@Composable
private fun GeminiNotConnectedPopupPreview() {
    SAKUTheme(darkTheme = false) {
        Box(
            modifier = Modifier.padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            GeminiConnectionResultCard(
                result = GeminiConnectionResult.NotConnected(hasSavedKey = false),
                isEn = false,
                onDismiss = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "Gemini Result Popup - Success", showBackground = true, backgroundColor = 0xFF1F2937)
@Composable
private fun GeminiConnectionSuccessPopupPreview() {
    SAKUTheme(darkTheme = false) {
        Box(
            modifier = Modifier.padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            GeminiConnectionResultCard(
                result = GeminiConnectionResult.Success(maskedKey = "••••••"),
                isEn = false,
                onDismiss = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "Gemini Result Popup - Failure", showBackground = true, backgroundColor = 0xFF1F2937)
@Composable
private fun GeminiConnectionFailurePopupPreview() {
    SAKUTheme(darkTheme = false) {
        Box(
            modifier = Modifier.padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            GeminiConnectionResultCard(
                result = GeminiConnectionResult.Failure(
                    message = "API Key tidak valid atau belum memiliki akses Gemini API.",
                    canRetry = true
                ),
                isEn = false,
                onDismiss = {},
                onRetry = {}
            )
        }
    }
}
