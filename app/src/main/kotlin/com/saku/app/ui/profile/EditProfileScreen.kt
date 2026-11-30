package com.saku.app.ui.profile

import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun EditProfileScreen(
    onNavigateBack: () -> Unit = {},
    dataRepository: DataRepository? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val savedName by appPreferences.userName.collectAsState(initial = "Damar Pratama")
    val savedEmail by appPreferences.userEmail.collectAsState(initial = "damar.pratama@email.com")
    val savedPhotoPath by appPreferences.profileImagePath.collectAsState(initial = null)

    var fullName by remember(savedName) { mutableStateOf(savedName) }
    var email by remember(savedEmail) { mutableStateOf(savedEmail) }
    var currentPhotoPath by remember(savedPhotoPath) { mutableStateOf(savedPhotoPath) }
    var showValidationErrors by remember { mutableStateOf(false) }
    val avatarBitmap = ImageUtils.rememberProfileBitmap(currentPhotoPath)

    val isNameValid = fullName.trim().isNotEmpty()
    val isEmailValid = remember(email) {
        val trimmed = email.trim()
        trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val newPath = ImageUtils.saveProfileAvatarFromUri(context, uri)
            if (newPath != null) {
                currentPhotoPath = newPath
                appPreferences.setProfileImagePath(newPath)
                scope.launch {
                    snackbarHostState.showSnackbar(strings.photoUpdatedSuccess)
                }
            }
        }
    }

    val initials = remember(fullName) {
        fullName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
            .ifEmpty { "DP" }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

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
            // 1. Header with Back Button & Title
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSubPageHeader(
                        title = strings.editProfileTitle,
                        backDescription = strings.back,
                        onBackClick = onNavigateBack
                    )
                }
            }

            // 2. Avatar with Camera Badge & Photo Actions
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clickable(onClick = launchPhotoPicker),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .shadow(4.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                    .clip(CircleShape)
                                    .background(if (sakuColors.isDark) SakuEmerald else SakuDarkGreen)
                                    .border(2.dp, sakuColors.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap,
                                        contentDescription = strings.changeProfilePhoto,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = initials,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.BottomEnd)
                                    .shadow(2.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                    .clip(CircleShape)
                                    .background(sakuColors.surface)
                                    .border(1.dp, sakuColors.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Camera),
                                    contentDescription = strings.changeProfilePhoto,
                                    tint = sakuColors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = launchPhotoPicker)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.changeProfilePhoto,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.primary
                                )
                            }

                            if (currentPhotoPath != null) {
                                Text(
                                    text = "•",
                                    fontSize = 13.sp,
                                    color = sakuColors.textSecondary
                                )

                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            ImageUtils.deleteProfileAvatar(currentPhotoPath)
                                            currentPhotoPath = null
                                            appPreferences.setProfileImagePath(null)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(strings.photoRemovedSuccess)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.removeProfilePhoto,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = sakuColors.logoutText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Personal Data Section
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isEn) "PERSONAL DATA" else "DATA PRIBADI",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.textSecondary,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = sakuColors.cardBg,
                            border = BorderStroke(1.dp, sakuColors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                SakuProfileTextField(
                                    label = strings.fullNameLabel,
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    placeholder = strings.fullNamePlaceholder,
                                    isError = showValidationErrors && !isNameValid,
                                    errorMessage = if (showValidationErrors && !isNameValid) strings.fullNameRequiredError else null,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    trailingContent = {
                                        Icon(
                                            painter = painterResource(id = SakuIcons.Edit),
                                            contentDescription = null,
                                            tint = sakuColors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(sakuColors.divider)
                                )

                                SakuProfileTextField(
                                    label = strings.emailLabel,
                                    value = email,
                                    onValueChange = { email = it },
                                    placeholder = strings.emailPlaceholder,
                                    isError = showValidationErrors && !isEmailValid,
                                    errorMessage = if (showValidationErrors && !isEmailValid) strings.emailInvalidError else null,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    trailingContent = {
                                        if (isEmailValid) {
                                            Icon(
                                                painter = painterResource(id = SakuIcons.ShieldCheck),
                                                contentDescription = if (isEn) "Valid Email" else "Email Valid",
                                                tint = SakuEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Action Buttons (Save & Cancel)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!isNameValid || !isEmailValid) {
                                    showValidationErrors = true
                                    return@Button
                                }
                                scope.launch {
                                    appPreferences.setUserIdentity(fullName.trim(), email.trim())
                                    resolvedRepository.updateUserName(fullName.trim())
                                    snackbarHostState.showSnackbar(strings.profileUpdatedSuccess)
                                    kotlinx.coroutines.delay(300)
                                    onNavigateBack()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.chipActiveBg,
                                contentColor = sakuColors.chipActiveText
                            )
                        ) {
                            Text(
                                text = strings.saveProfileBtn,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = sakuColors.surface,
                                contentColor = sakuColors.textSecondary
                            ),
                            border = BorderStroke(1.dp, sakuColors.border)
                        ) {
                            Text(
                                text = strings.cancel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProfileSubPageHeader(
    title: String,
    backDescription: String,
    onBackClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(sakuColors.surface)
                .border(1.dp, sakuColors.border, CircleShape)
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.Back),
                contentDescription = backDescription,
                tint = sakuColors.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = sakuColors.textDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun SakuProfileTextField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    @DrawableRes leadingIconRes: Int? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingContent: @Composable () -> Unit = {}
) {
    val sakuColors = LocalSakuColors.current
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> sakuColors.expenseRed
        isFocused -> sakuColors.primary
        else -> sakuColors.inputBorder
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(sakuColors.inputBg)
                .border(if (isFocused || isError) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIconRes != null) {
                Icon(
                    painter = painterResource(id = leadingIconRes),
                    contentDescription = null,
                    tint = sakuColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.sp,
                        color = sakuColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textDark
                    ),
                    cursorBrush = SolidColor(sakuColors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.logoutText
            )
        }
    }
}

@Preview(name = "Edit Profile - Light Mode", device = Devices.PIXEL_7)
@Composable
private fun EditProfileScreenPreview() {
    SAKUTheme(darkTheme = false) {
        EditProfileScreen()
    }
}

@Preview(name = "Edit Profile - Dark Mode", device = Devices.PIXEL_7)
@Composable
private fun EditProfileScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        EditProfileScreen()
    }
}
