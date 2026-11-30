package com.saku.app.ui.profile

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuIcons
import kotlinx.coroutines.launch

@Composable
fun GeminiApiScreen(
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val savedApiKey by appPreferences.geminiApiKey.collectAsState()
    val isApiVerified by appPreferences.isGeminiApiVerified.collectAsState()

    var showApiKeyPopup by remember { mutableStateOf(false) }
    var isTestingApi by remember { mutableStateOf(false) }
    var lastCheckMessage by remember(savedApiKey, isApiVerified, isEn) {
        mutableStateOf(
            when {
                savedApiKey.isBlank() -> if (isEn) "Not Connected" else "Belum Terhubung"
                isApiVerified -> if (isEn) "Connected & Verified" else "Terhubung & Terverifikasi"
                else -> if (isEn) "Saved (Tap Check Connection to verify)" else "Tersimpan (Ketuk Cek Koneksi untuk verifikasi)"
            }
        )
    }
    var lastCheckError by remember { mutableStateOf<String?>(null) }

    val maskedKey = remember(savedApiKey) { maskApiKey(savedApiKey) }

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

            // 2. Main API Status & Action Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Title & Icon
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(sakuColors.iconBoxBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.AiGemini),
                                        contentDescription = null,
                                        tint = sakuColors.iconBoxTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.geminiApiKeyLabel,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.textDark
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.geminiApiKeyHelper,
                                        fontSize = 12.sp,
                                        color = sakuColors.textSecondary,
                                        lineHeight = 17.sp
                                    )
                                }
                            }

                            // Masked Saved Key Summary
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(sakuColors.trackBg)
                                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Key),
                                    contentDescription = null,
                                    tint = sakuColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEn) "Saved Key" else "API Key Tersimpan",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = sakuColors.textSecondary
                                    )
                                    Text(
                                        text = maskedKey ?: if (isEn) "No API key added yet" else "Belum ada API Key",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (maskedKey != null) sakuColors.textDark else sakuColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Status Banner
                            val isStatusPositive = savedApiKey.isNotBlank() && isApiVerified && lastCheckError == null
                            val isStatusError = lastCheckError != null
                            val statusBg = when {
                                isStatusPositive -> if (sakuColors.isDark) SakuEmerald.copy(alpha = 0.16f) else Color(0xFFECFDF5)
                                isStatusError -> sakuColors.logoutBg
                                else -> if (sakuColors.isDark) SakuAmber.copy(alpha = 0.14f) else Color(0xFFFFF7ED)
                            }
                            val statusBorder = when {
                                isStatusPositive -> SakuEmerald.copy(alpha = 0.45f)
                                isStatusError -> sakuColors.logoutBorder
                                else -> SakuAmber.copy(alpha = 0.45f)
                            }
                            val statusDot = when {
                                isStatusPositive -> SakuEmerald
                                isStatusError -> sakuColors.logoutText
                                else -> SakuAmber
                            }
                            val statusTextColor = when {
                                isStatusPositive -> if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
                                isStatusError -> sakuColors.logoutText
                                else -> if (sakuColors.isDark) Color(0xFFFBBF24) else Color(0xFF9A3412)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(statusBg)
                                    .border(1.dp, statusBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusDot)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Status: ${lastCheckError ?: lastCheckMessage}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusTextColor,
                                    lineHeight = 17.sp
                                )
                            }

                            // Primary Button: Opens API Key Input Popup
                            Button(
                                onClick = { showApiKeyPopup = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sakuColors.chipActiveBg,
                                    contentColor = sakuColors.chipActiveText
                                )
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Key),
                                    contentDescription = null,
                                    tint = sakuColors.chipActiveText,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (savedApiKey.isBlank()) strings.enterApiKeyBtn else strings.updateApiKeyBtn,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Check Button right below: Tests if the saved API Key actually works
                            val canCheck = savedApiKey.isNotBlank() && !isTestingApi
                            OutlinedButton(
                                onClick = {
                                    isTestingApi = true
                                    lastCheckError = null
                                    scope.launch {
                                        when (val res = GeminiReceiptService.verifyApiKey(savedApiKey, isEn)) {
                                            is GeminiResult.Success -> {
                                                appPreferences.setGeminiApiVerified(true)
                                                lastCheckError = null
                                                lastCheckMessage = if (isEn) "Connected & Verified" else "Terhubung & Terverifikasi"
                                                snackbarHostState.showSnackbar(
                                                    if (isEn) "Gemini API key works properly!"
                                                    else "API Key Gemini aktif dan berfungsi dengan baik!"
                                                )
                                            }
                                            is GeminiResult.Error -> {
                                                appPreferences.setGeminiApiVerified(false)
                                                lastCheckError = res.message
                                                snackbarHostState.showSnackbar(res.message)
                                            }
                                        }
                                        isTestingApi = false
                                    }
                                },
                                enabled = canCheck,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .alpha(if (canCheck || isTestingApi) 1f else 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (canCheck || isTestingApi) sakuColors.secondary else sakuColors.border
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = sakuColors.trackBg,
                                    contentColor = sakuColors.textDark,
                                    disabledContainerColor = sakuColors.trackBg,
                                    disabledContentColor = sakuColors.textSecondary
                                )
                            ) {
                                if (isTestingApi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = sakuColors.secondary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Checking connection..." else "Memeriksa koneksi...",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Flash),
                                        contentDescription = null,
                                        tint = if (canCheck) sakuColors.secondary else sakuColors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.testConnectionBtn,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (savedApiKey.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(sakuColors.logoutBg)
                                        .border(1.dp, sakuColors.logoutBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            appPreferences.setGeminiApiKey("", isVerified = false)
                                            lastCheckError = null
                                            lastCheckMessage = if (isEn) "Not Connected" else "Belum Terhubung"
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (isEn) "API Key removed" else "API Key dihapus"
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = SakuIcons.Delete),
                                            contentDescription = null,
                                            tint = sakuColors.logoutText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = strings.clearApiKeyBtn,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sakuColors.logoutText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Concise Usage Guide Card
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isEn) "HOW TO SETUP" else "CARA PENGATURAN",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.textSecondary,
                                letterSpacing = 0.8.sp
                            )
                            GuideStepItem(
                                number = "1",
                                text = if (isEn) "Tap \"Enter API Key\" and paste your Gemini key from Google AI Studio."
                                else "Ketuk \"Masukkan API Key\" lalu tempel API Key dari Google AI Studio."
                            )
                            GuideStepItem(
                                number = "2",
                                text = if (isEn) "Save the key, then tap \"Check API Connection\" below to verify it works."
                                else "Simpan key, lalu tekan tombol \"Cek Koneksi API\" di bawahnya untuk memastikan key berfungsi."
                            )
                            GuideStepItem(
                                number = "3",
                                text = if (isEn) "Once verified, switch to the Gemini engine in Scan Receipt for AI extraction."
                                else "Setelah terverifikasi, pilih mode Gemini di halaman Scan Struk untuk ekstraksi otomatis."
                            )
                        }
                    }
                }
            }
        }
    }

    if (showApiKeyPopup) {
        GeminiApiKeyPopupDialog(
            initialKey = savedApiKey,
            onDismiss = { showApiKeyPopup = false },
            onSave = { enteredKey ->
                val trimmed = enteredKey.trim()
                appPreferences.setGeminiApiKey(trimmed, isVerified = false)
                lastCheckError = null
                lastCheckMessage = if (trimmed.isBlank()) {
                    if (isEn) "Not Connected" else "Belum Terhubung"
                } else {
                    if (isEn) "Saved (Tap Check Connection to verify)" else "Tersimpan (Ketuk Cek Koneksi untuk verifikasi)"
                }
                showApiKeyPopup = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (trimmed.isBlank()) {
                            if (isEn) "API Key removed" else "API Key dihapus"
                        } else {
                            strings.apiKeySavedSuccess
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun GeminiApiKeyPopupDialog(
    initialKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val clipboardManager = LocalClipboardManager.current

    var draftKey by remember(initialKey) { mutableStateOf(initialKey) }
    var isVisible by remember { mutableStateOf(false) }
    var emptyError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = sakuColors.surface,
            border = BorderStroke(1.dp, sakuColors.border),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.apiKeyPopupTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title
                    )
                    Text(
                        text = strings.apiKeyPopupSubtitle,
                        fontSize = 12.5.sp,
                        color = sakuColors.textSecondary,
                        lineHeight = 18.sp
                    )
                }

                SakuProfileTextField(
                    label = strings.geminiApiKeyLabel,
                    value = draftKey,
                    onValueChange = {
                        draftKey = it
                        if (emptyError && it.isNotBlank()) emptyError = false
                    },
                    placeholder = strings.geminiApiKeyPlaceholder,
                    leadingIconRes = SakuIcons.Key,
                    isError = emptyError,
                    errorMessage = if (emptyError) {
                        if (isEn) "Please enter a Gemini API Key" else "Masukkan Gemini API Key terlebih dahulu"
                    } else null,
                    visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    trailingContent = {
                        IconButton(
                            onClick = { isVisible = !isVisible },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = if (isVisible) SakuIcons.EyeOff else SakuIcons.Eye),
                                contentDescription = if (isVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                                tint = sakuColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )

                // Quick Clipboard Paste & Clear Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                                if (clipText.isNotBlank()) {
                                    draftKey = clipText
                                    emptyError = false
                                }
                            },
                        color = sakuColors.trackBg,
                        border = BorderStroke(1.dp, sakuColors.border),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Paste),
                                contentDescription = null,
                                tint = sakuColors.textDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEn) "Paste" else "Tempel",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark
                            )
                        }
                    }

                    if (draftKey.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { draftKey = "" },
                            color = sakuColors.logoutBg,
                            border = BorderStroke(1.dp, sakuColors.logoutBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Delete),
                                    contentDescription = null,
                                    tint = sakuColors.logoutText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isEn) "Clear" else "Kosongkan",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.logoutText
                                )
                            }
                        }
                    }
                }

                // Dialog Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, sakuColors.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = sakuColors.surface,
                            contentColor = sakuColors.textSecondary
                        )
                    ) {
                        Text(
                            text = strings.cancel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (draftKey.trim().isEmpty()) {
                                emptyError = true
                            } else {
                                onSave(draftKey)
                            }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sakuColors.chipActiveBg,
                            contentColor = sakuColors.chipActiveText
                        )
                    ) {
                        Text(
                            text = strings.saveApiKeyBtn,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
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
