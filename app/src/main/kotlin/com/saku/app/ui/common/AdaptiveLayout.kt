package com.saku.app.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.navCharts
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import kotlin.math.floor

/**
 * Width breakpoints matching Material 3 adaptive size classes.
 */
enum class SakuWindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Snapshot of current viewport metrics passed down to adaptive screens.
 */
@Immutable
data class SakuAdaptiveInfo(
    val widthClass: SakuWindowWidthClass,
    val maxWidth: Dp,
    val maxHeight: Dp,
    val useNavigationRail: Boolean,
    val isNarrowPhone: Boolean,
    val isShortHeight: Boolean
) {
    val isExpanded: Boolean get() = widthClass == SakuWindowWidthClass.EXPANDED
    val isMediumOrWider: Boolean get() = widthClass != SakuWindowWidthClass.COMPACT
}

/**
 * Classifies container width into [SakuWindowWidthClass].
 */
fun classifyWindowWidth(maxWidth: Dp): SakuWindowWidthClass = when {
    maxWidth >= 840.dp -> SakuWindowWidthClass.EXPANDED
    maxWidth >= 600.dp -> SakuWindowWidthClass.MEDIUM
    else -> SakuWindowWidthClass.COMPACT
}

/**
 * Computes responsive grid column count from available width, item min width, and font scale.
 */
fun adaptiveGridColumns(
    availableWidth: Dp,
    minItemWidth: Dp,
    spacing: Dp = 12.dp,
    maxColumns: Int = 4,
    fontScale: Float = 1f
): Int {
    if (availableWidth <= 0.dp || minItemWidth <= 0.dp) return 1
    // Scale minimum card width gently with accessibility font size to avoid cramped columns.
    val effectiveMinWidth = minItemWidth * fontScale.coerceIn(1f, 1.35f)
    val raw = floor((availableWidth.value + spacing.value) / (effectiveMinWidth.value + spacing.value)).toInt()
    return raw.coerceIn(1, maxColumns.coerceAtLeast(1))
}

/**
 * Computes responsive horizontal page padding for narrow phones vs standard/wide layouts.
 */
fun adaptiveHorizontalPadding(info: SakuAdaptiveInfo): Dp = when {
    info.isNarrowPhone -> 16.dp
    info.widthClass == SakuWindowWidthClass.COMPACT -> 20.dp
    else -> 24.dp
}

/**
 * Adaptive root scaffold for top-level destinations: renders [SakuBottomNavigation] on compact
 * phones and switches to [SakuNavigationRail] on medium/expanded screens (landscape, foldables, tablets).
 */
@Composable
fun SakuAdaptiveMainScaffold(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
    includeImePadding: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues, SakuAdaptiveInfo) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(sakuColors.background)
    ) {
        val widthClass = classifyWindowWidth(maxWidth)
        val useRail = widthClass != SakuWindowWidthClass.COMPACT
        val info = SakuAdaptiveInfo(
            widthClass = widthClass,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            useNavigationRail = useRail,
            isNarrowPhone = maxWidth < 360.dp,
            isShortHeight = maxHeight < 480.dp
        )
        val imeMod = if (includeImePadding) Modifier.imePadding() else Modifier

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(sakuColors.background)
            ) {
                SakuNavigationRail(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    onFabClick = onFabClick
                )

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(imeMod),
                    containerColor = sakuColors.background,
                    contentWindowInsets = WindowInsets.systemBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
                    snackbarHost = snackbarHost
                ) { innerPadding ->
                    content(innerPadding, info)
                }
            }
        } else {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .then(imeMod),
                containerColor = sakuColors.background,
                contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout),
                snackbarHost = snackbarHost,
                bottomBar = {
                    SakuBottomNavigation(
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        onFabClick = onFabClick
                    )
                }
            ) { innerPadding ->
                content(innerPadding, info)
            }
        }
    }
}

/**
 * Adaptive scaffold for secondary form and detail screens without a bottom navigation bar.
 * Respects system bars, display cutouts, and optional IME keyboard insets.
 */
@Composable
fun SakuAdaptiveFormScaffold(
    modifier: Modifier = Modifier,
    includeImePadding: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues, SakuAdaptiveInfo) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(sakuColors.background)
    ) {
        val widthClass = classifyWindowWidth(maxWidth)
        val info = SakuAdaptiveInfo(
            widthClass = widthClass,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            useNavigationRail = false,
            isNarrowPhone = maxWidth < 360.dp,
            isShortHeight = maxHeight < 480.dp
        )
        val imeMod = if (includeImePadding) Modifier.imePadding() else Modifier

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(imeMod),
            containerColor = sakuColors.background,
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
            snackbarHost = snackbarHost
        ) { innerPadding ->
            content(innerPadding, info)
        }
    }
}

/**
 * Centers a block inside a full-width list/column and constrains its width on large screens.
 */
@Composable
fun AdaptiveCenteredItem(
    maxWidth: Dp,
    horizontalPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
            content()
        }
    }
}

/**
 * Side navigation rail matching SAKU's bottom bar iconography and colors for medium/expanded screens.
 */
@Composable
fun SakuNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isAddActive = selectedTab == 4

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = sakuColors.bottomNavBg,
        shadowElevation = 6.dp
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .width(88.dp)
                    .fillMaxHeight()
                    .windowInsetsPadding(
                        WindowInsets.systemBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary Quick-Add Action at top of the rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onFabClick)
                        .padding(vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(
                                elevation = if (isAddActive) 8.dp else 5.dp,
                                shape = CircleShape,
                                spotColor = Color(0x35114232)
                            )
                            .background(
                                when {
                                    isAddActive && !sakuColors.isDark -> SakuEmerald
                                    sakuColors.isDark -> SakuEmerald
                                    else -> SakuDarkGreen
                                },
                                CircleShape
                            )
                            .border(
                                width = 2.dp,
                                color = if (isAddActive && sakuColors.isDark) SakuEmeraldLight else sakuColors.fabBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Add),
                            contentDescription = strings.navAdd,
                            tint = if (sakuColors.isDark) Color(0xFF0F241C) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.navAdd,
                        fontSize = 11.sp,
                        fontWeight = if (isAddActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(1.dp)
                        .background(sakuColors.divider)
                )

                RailNavItem(
                    label = strings.navHome,
                    iconRes = SakuIcons.History,
                    isSelected = selectedTab == 0,
                    onClick = { onTabSelected(0) }
                )
                RailNavItem(
                    label = strings.navCharts,
                    iconRes = SakuIcons.Charts,
                    isSelected = selectedTab == 1,
                    onClick = { onTabSelected(1) }
                )
                RailNavItem(
                    label = strings.navReport,
                    iconRes = SakuIcons.Reports,
                    isSelected = selectedTab == 2,
                    onClick = { onTabSelected(2) }
                )
                RailNavItem(
                    label = strings.navProfile,
                    iconRes = SakuIcons.Profile,
                    isSelected = selectedTab == 3,
                    onClick = { onTabSelected(3) }
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(sakuColors.bottomNavBorder)
            )
        }
    }
}

@Composable
private fun RailNavItem(
    label: String,
    @DrawableRes iconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
    val inactiveColor = sakuColors.textMuted
    val bgColor = if (isSelected) sakuColors.pillBg else Color.Transparent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            tint = if (isSelected) activeColor else inactiveColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
