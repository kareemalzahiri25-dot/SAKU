package com.saku.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.first
import com.saku.app.data.localization.AppStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.getStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.preference.ThemeMode
import com.saku.app.security.BiometricAvailability
import com.saku.app.security.BiometricHelper
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.LocalThemeMode
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuIcons

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val appPreferences = AppPreferences.getInstance(this)

    enableEdgeToEdge()
    setContent {
      val themeMode by appPreferences.themeMode.collectAsState()
      val appLanguage by appPreferences.appLanguage.collectAsState()
      val isBiometricEnabled by appPreferences.isBiometricEnabled.collectAsState()
      val isLoggedIn by appPreferences.isLoggedIn.collectAsState()
      val strings = getStrings(appLanguage)
      val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }

      val lifecycleOwner = LocalLifecycleOwner.current
      val windowInfo = LocalWindowInfo.current
      var biometricAvailable by remember {
        mutableStateOf(
          BiometricHelper.checkAvailability(this@MainActivity) == BiometricAvailability.AVAILABLE
        )
      }
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            biometricAvailable =
              BiometricHelper.checkAvailability(this@MainActivity) == BiometricAvailability.AVAILABLE
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
          lifecycleOwner.lifecycle.removeObserver(observer)
        }
      }

      val isBiometricSessionUnlocked by appPreferences.isBiometricSessionUnlocked.collectAsState()
      var biometricError by remember { mutableStateOf<String?>(null) }
      var isPromptActive by remember { mutableStateOf(false) }
      var hasAutoPromptedThisLock by remember { mutableStateOf(false) }
      val initialRoute = remember { if (appPreferences.isLoggedIn.value) Main else Login }

      val shouldRequireBiometric =
        isLoggedIn && isBiometricEnabled && biometricAvailable && !isBiometricSessionUnlocked

      fun triggerBiometricUnlock() {
        if (isPromptActive) return
        biometricError = null
        isPromptActive = true
        BiometricHelper.showBiometricPrompt(
          activity = this@MainActivity,
          title = strings.biometricPromptTitle,
          subtitle = strings.biometricPromptSubtitle,
          negativeButtonText = strings.biometricPromptNegative,
          onSuccess = {
            isPromptActive = false
            biometricError = null
            appPreferences.setBiometricSessionUnlocked(true)
          },
          onCancel = {
            isPromptActive = false
          },
          onError = { err ->
            isPromptActive = false
            biometricError = err
          }
        )
      }

      LaunchedEffect(shouldRequireBiometric, lifecycleOwner) {
        if (!shouldRequireBiometric) {
          hasAutoPromptedThisLock = false
          return@LaunchedEffect
        }
        if (hasAutoPromptedThisLock) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
          if (shouldRequireBiometric && !hasAutoPromptedThisLock) {
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
            if (shouldRequireBiometric && !hasAutoPromptedThisLock) {
              hasAutoPromptedThisLock = true
              triggerBiometricUnlock()
            }
          }
        }
      }

      LaunchedEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          }
        )
      }

      CompositionLocalProvider(
        LocalThemeMode provides themeMode,
        LocalAppStrings provides strings
      ) {
        SAKUTheme(themeMode = themeMode, darkTheme = darkTheme) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
          ) {
            if (shouldRequireBiometric) {
              BiometricLockScreen(
                strings = strings,
                errorMessage = biometricError,
                onUnlockClick = { triggerBiometricUnlock() }
              )
            } else {
              MainNavigation(initialRoute = initialRoute)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BiometricLockScreen(
  strings: AppStrings,
  errorMessage: String?,
  onUnlockClick: () -> Unit
) {
  val sakuColors = LocalSakuColors.current

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(sakuColors.background)
      .systemBarsPadding(),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 480.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 28.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
    Box(
      modifier = Modifier
        .size(84.dp)
        .clip(CircleShape)
        .background(sakuColors.pillBg),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        painter = painterResource(id = SakuIcons.Fingerprint),
        contentDescription = strings.biometricTitle,
        tint = sakuColors.pillText,
        modifier = Modifier.size(42.dp)
      )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = "SAKU",
      fontSize = 24.sp,
      fontWeight = FontWeight.Bold,
      color = sakuColors.textDark
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = strings.biometricPromptSubtitle,
      fontSize = 14.sp,
      color = sakuColors.textSecondary,
      textAlign = TextAlign.Center
    )

    if (!errorMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = errorMessage,
        fontSize = 12.sp,
        color = sakuColors.expenseRed,
        textAlign = TextAlign.Center
      )
    }

    Spacer(modifier = Modifier.height(28.dp))

    Button(
      onClick = onUnlockClick,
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
        painter = painterResource(id = SakuIcons.Fingerprint),
        contentDescription = null,
        tint = sakuColors.chipActiveText,
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = strings.signInWithFingerprintBtn,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
      )
    }
  }
  }
}
