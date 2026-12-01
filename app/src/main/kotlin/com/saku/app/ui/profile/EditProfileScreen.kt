package com.saku.app.ui.profile

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.ImageUtils
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onNavigateBack: () -> Unit = {},
    onSaveSuccess: (() -> Unit)? = null,
    dataRepository: DataRepository? = null,
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val hapticFeedback = LocalHapticFeedback.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val resolvedPreferences = appPreferences ?: remember(context) {
        AppPreferences.getInstance(context)
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val savedName by resolvedPreferences.userName.collectAsState()
    val savedEmail by resolvedPreferences.userEmail.collectAsState()
    val savedBirthDate by resolvedPreferences.userBirthDate.collectAsState()
    val savedPhotoPath by resolvedPreferences.profileImagePath.collectAsState()

    var fullName by rememberSaveable(savedName) { mutableStateOf(savedName) }
    var email by rememberSaveable(savedEmail) { mutableStateOf(savedEmail) }
    var birthDate by rememberSaveable(savedBirthDate) { mutableStateOf(savedBirthDate) }
    var draftPhotoPath by rememberSaveable(savedPhotoPath) { mutableStateOf(savedPhotoPath) }
    var showValidationErrors by remember { mutableStateOf(false) }
    var showAvatarPreviewDialog by remember { mutableStateOf(false) }
    var showBirthDatePicker by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val avatarBitmap = ImageUtils.rememberProfileBitmap(draftPhotoPath)
    val previewBitmap = ImageUtils.rememberProfilePreviewBitmap(draftPhotoPath)

    val cancelChanges = {
        ImageUtils.discardDraftProfileAvatar(
            context = context,
            draftPath = draftPhotoPath,
            savedPath = savedPhotoPath
        )
        onNavigateBack()
    }
    BackHandler(onBack = cancelChanges)

    val normalizedName = fullName.trim()
    val normalizedEmail = email.trim()
    val normalizedBirthDate = birthDate.trim()
    val isNameValid = normalizedName.isNotEmpty()
    val isEmailValid = remember(normalizedEmail) {
        normalizedEmail.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()
    }
    val hasChanges = normalizedName != savedName.trim() ||
        normalizedEmail != savedEmail.trim() ||
        normalizedBirthDate != savedBirthDate.trim() ||
        draftPhotoPath != savedPhotoPath

    val initials = remember(fullName) {
        fullName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val newDraftPath = ImageUtils.saveDraftProfileAvatarFromUri(context, uri)
            if (newDraftPath != null) {
                draftPhotoPath = newDraftPath
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.photoLoadError)
                }
            }
        }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val submitChanges = {
        if (!isSaving) {
            focusManager.clearFocus()
            if (!isNameValid || !isEmailValid) {
                showValidationErrors = true
            } else {
                isSaving = true
                val finalPhotoPath = ImageUtils.commitProfileAvatar(
                    context = context,
                    draftPath = draftPhotoPath,
                    previousSavedPath = savedPhotoPath
                )
                resolvedPreferences.setProfileImagePath(finalPhotoPath)
                resolvedPreferences.setUserIdentity(
                    name = normalizedName,
                    email = normalizedEmail,
                    birthDate = normalizedBirthDate
                )
                resolvedRepository.updateUserName(normalizedName)
                (onSaveSuccess ?: onNavigateBack).invoke()
            }
        }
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
                        onBackClick = cancelChanges
                    )
                }
            }

            // 2. Minimalist Profile Photo Card (Avatar + Corner Delete Badge + Single Pill CTA)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(104.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val avatarPreviewLabel = if (avatarBitmap != null) {
                                    strings.profilePhotoPreviewTitle
                                } else {
                                    strings.initialsAvatarPreviewTitle
                                }

                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .shadow(4.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                        .clip(CircleShape)
                                        .background(if (sakuColors.isDark) SakuEmerald else SakuDarkGreen)
                                        .border(2.dp, sakuColors.border, CircleShape)
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = avatarPreviewLabel
                                        }
                                        .combinedClickable(
                                            onClick = launchPhotoPicker,
                                            onClickLabel = strings.changeProfilePhoto,
                                            onLongClick = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showAvatarPreviewDialog = true
                                            },
                                            onLongClickLabel = avatarPreviewLabel
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarBitmap != null) {
                                        Image(
                                            bitmap = avatarBitmap,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (initials.isNotEmpty()) {
                                        Text(
                                            text = initials,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            painter = painterResource(id = SakuIcons.Profile),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                // Minimalist top-right delete badge (44dp touch target, 32dp visible pill)
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = draftPhotoPath != null,
                                    enter = fadeIn(tween(180)) + scaleIn(tween(180)),
                                    exit = fadeOut(tween(150)) + scaleOut(tween(150)),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .semantics {
                                                contentDescription = strings.removeProfilePhoto
                                            }
                                            .clickable(
                                                role = Role.Button,
                                                onClickLabel = strings.removeProfilePhoto
                                            ) {
                                                draftPhotoPath = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .shadow(2.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                                .clip(CircleShape)
                                                .background(sakuColors.logoutBg)
                                                .border(1.5.dp, sakuColors.logoutBorder, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = SakuIcons.Delete),
                                                contentDescription = null,
                                                tint = sakuColors.logoutText,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(sakuColors.pillBg)
                                    .border(1.dp, sakuColors.border, RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button, onClick = launchPhotoPicker)
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Gallery),
                                        contentDescription = null,
                                        tint = sakuColors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.changeProfilePhoto,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = strings.photoLongPressHint,
                                fontSize = 12.sp,
                                color = sakuColors.textSecondary,
                                textAlign = TextAlign.Center
                            )

                            if (draftPhotoPath != savedPhotoPath) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = strings.unsavedPhotoChangesHint,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SakuEmerald,
                                    textAlign = TextAlign.Center
                                )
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
                                    label = strings.editProfileNameLabel,
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    placeholder = strings.editProfileNamePlaceholder,
                                    isError = showValidationErrors && !isNameValid,
                                    errorMessage = if (showValidationErrors && !isNameValid) strings.editProfileNameRequiredError else null,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    )
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(sakuColors.divider)
                                )

                                SakuProfileTextField(
                                    label = strings.editProfileEmailLabel,
                                    value = email,
                                    onValueChange = { email = it },
                                    placeholder = strings.emailPlaceholder,
                                    isError = showValidationErrors && !isEmailValid,
                                    errorMessage = when {
                                        showValidationErrors && normalizedEmail.isEmpty() -> strings.emailRequiredError
                                        showValidationErrors && !isEmailValid -> strings.emailInvalidError
                                        else -> null
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { focusManager.clearFocus() }
                                    ),
                                    trailingContent = {
                                        IconButton(
                                            onClick = { email = "" },
                                            enabled = email.isNotEmpty(),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(id = SakuIcons.Delete),
                                                contentDescription = strings.clearEmailDesc,
                                                tint = if (email.isNotEmpty()) {
                                                    sakuColors.logoutText
                                                } else {
                                                    sakuColors.textMuted.copy(alpha = 0.45f)
                                                },
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(sakuColors.divider)
                                )

                                SakuProfileDateField(
                                    label = strings.birthDateLabel,
                                    displayValue = SakuDateUtils.formatBirthDateForDisplay(birthDate, isEn),
                                    placeholder = strings.birthDatePlaceholder,
                                    onClick = {
                                        focusManager.clearFocus()
                                        showBirthDatePicker = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Conditional Save Button & Cancel Button
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 20.dp)
                    ) {
                        AnimatedVisibility(
                            visible = hasChanges,
                            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                        ) {
                            Button(
                                onClick = submitChanges,
                                enabled = !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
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
                        }

                        OutlinedButton(
                            onClick = cancelChanges,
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

    if (showAvatarPreviewDialog) {
        ProfileAvatarFullscreenDialog(
            bitmap = previewBitmap,
            initials = initials,
            displayName = normalizedName,
            hasPhoto = draftPhotoPath != null,
            onDismiss = { showAvatarPreviewDialog = false },
            onPickFromGallery = {
                showAvatarPreviewDialog = false
                launchPhotoPicker()
            },
            onRemovePhoto = {
                draftPhotoPath = null
                showAvatarPreviewDialog = false
            }
        )
    }

    if (showBirthDatePicker) {
        BirthDatePickerDialog(
            currentIsoDate = birthDate,
            confirmText = strings.confirmDateBtn,
            cancelText = strings.cancel,
            onDismiss = { showBirthDatePicker = false },
            onConfirm = { selectedIsoDate ->
                birthDate = selectedIsoDate
                showBirthDatePicker = false
            }
        )
    }
}

@Composable
private fun ProfileAvatarFullscreenDialog(
    bitmap: ImageBitmap?,
    initials: String,
    displayName: String,
    hasPhoto: Boolean,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sakuColors = LocalSakuColors.current
    var zoomScale by remember(bitmap) { mutableFloatStateOf(1f) }
    var panOffset by remember(bitmap) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: Title & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (bitmap != null) {
                                strings.profilePhotoPreviewTitle
                            } else {
                                strings.initialsAvatarPreviewTitle
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (displayName.isNotEmpty()) {
                            Text(
                                text = displayName,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Close),
                            contentDescription = strings.close,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Center Stage: Full Photo (Zoomable) or Large Initials Avatar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF121815))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (zoomScale > 1.05f) {
                                                zoomScale = 1f
                                                panOffset = Offset.Zero
                                            } else {
                                                zoomScale = 2.2f
                                            }
                                        }
                                    )
                                }
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (zoomScale * zoom).coerceIn(1f, 3.5f)
                                        zoomScale = nextScale
                                        panOffset = if (nextScale > 1.01f) {
                                            val maxX = size.width * (nextScale - 1f) / 2f
                                            val maxY = size.height * (nextScale - 1f) / 2f
                                            Offset(
                                                x = (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                                y = (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                                            )
                                        } else {
                                            Offset.Zero
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = strings.profilePhotoPreviewTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    }
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .shadow(12.dp, CircleShape)
                                .clip(CircleShape)
                                .background(if (sakuColors.isDark) SakuEmerald else SakuDarkGreen)
                                .border(3.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (initials.isNotEmpty()) {
                                Text(
                                    text = initials,
                                    fontSize = 72.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Profile),
                                    contentDescription = strings.initialsAvatarPreviewTitle,
                                    tint = Color.White,
                                    modifier = Modifier.size(84.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Quick Actions (Gallery & Optional Remove)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = onPickFromGallery)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Gallery),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.chooseFromGallery,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    if (hasPhoto) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SakuExpenseRed.copy(alpha = 0.88f))
                                .clickable(role = Role.Button, onClick = onRemovePhoto)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Delete),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.removeProfilePhoto,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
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
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onFocusChange: (Boolean) -> Unit = {},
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
                .padding(horizontal = 14.dp, vertical = 4.dp),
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
                    keyboardActions = keyboardActions,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textDark
                    ),
                    cursorBrush = SolidColor(sakuColors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged {
                            isFocused = it.isFocused
                            onFocusChange(it.isFocused)
                        }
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

@Composable
private fun SakuProfileDateField(
    label: String,
    displayValue: String,
    placeholder: String,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = sakuColors.textSecondary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(sakuColors.inputBg)
                .border(1.dp, sakuColors.inputBorder, RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayValue.ifEmpty { placeholder },
                fontSize = 14.sp,
                fontWeight = if (displayValue.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                color = if (displayValue.isNotEmpty()) sakuColors.textDark else sakuColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = sakuColors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDatePickerDialog(
    currentIsoDate: String,
    confirmText: String,
    cancelText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val todayLocal = remember { Calendar.getInstance() }
    val currentYear = todayLocal.get(Calendar.YEAR)
    val todayUtcEndMillis = remember(todayLocal) {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                todayLocal.get(Calendar.YEAR),
                todayLocal.get(Calendar.MONTH),
                todayLocal.get(Calendar.DAY_OF_MONTH),
                23,
                59,
                59
            )
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
    val initialUtcMillis = remember(currentIsoDate) {
        SakuDateUtils.parseBirthDateIsoToUtcMillis(currentIsoDate)
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        yearRange = 1900..currentYear,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis <= todayUtcEndMillis
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year in 1900..currentYear
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = sakuColors.cardBg),
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = datePickerState.selectedDateMillis ?: return@TextButton
                    onConfirm(SakuDateUtils.utcMillisToBirthDateIso(selected))
                },
                enabled = datePickerState.selectedDateMillis != null
            ) {
                Text(
                    text = confirmText,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelText,
                    color = sakuColors.textSecondary
                )
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(containerColor = sakuColors.cardBg)
        )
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
