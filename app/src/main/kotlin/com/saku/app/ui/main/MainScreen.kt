package com.saku.app.ui.main

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.saku.app.R
import com.saku.app.data.CategoryType
import com.saku.app.data.DashboardSummary
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketItem
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.localization.localizeTransactionTitle
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.toDetail
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveInfo
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuDarkGreenBorder
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.ui.theme.SakuMint
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.ImageUtils

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = run {
        val context = LocalContext.current
        viewModel { MainScreenViewModel(DefaultDataRepository.getInstance(context)) }
    }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        MainScreenUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize().background(sakuColors.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = sakuColors.title)
            }
        }
        is MainScreenUiState.Success -> {
            DashboardContent(
                data = state.data,
                onItemClick = onItemClick,
                modifier = modifier
            )
        }
        is MainScreenUiState.Error -> {
            Box(
                modifier = modifier.fillMaxSize().background(sakuColors.background),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Gagal memuat data: ${state.throwable.message}",
                    color = SakuExpenseRed,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardContent(
    data: DashboardSummary,
    onItemClick: (NavKey) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isBalanceVisible by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(0) }
    var showBrandDialog by remember { mutableStateOf(false) }

    SakuAdaptiveMainScaffold(
        selectedTab = selectedTab,
        onTabSelected = { tab ->
            selectedTab = tab
            when (tab) {
                0 -> { /* home */ }
                1 -> onItemClick(com.saku.app.PocketsAndAssets(initialTab = 0))
                2 -> onItemClick(com.saku.app.Reports)
                3 -> onItemClick(com.saku.app.Profile)
            }
        },
        onFabClick = {
            onItemClick(com.saku.app.AddTransaction(initialTab = 0))
        },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Header & Greeting with SAKU App Branding
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    DashboardHeader(
                        userName = data.userName,
                        onAvatarClick = { showBrandDialog = true }
                    )
                }
            }

            if (adaptive.isExpanded) {
                // Expanded tablets/desktops pair balance + actions alongside recent transactions
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                HeroBalanceCard(
                                    totalBalance = data.totalBalance,
                                    totalIncome = data.totalIncome,
                                    totalExpense = data.totalExpense,
                                    isVisible = isBalanceVisible,
                                    onToggleVisibility = { isBalanceVisible = !isBalanceVisible }
                                )
                                QuickActionsRow(
                                    onScanClick = {
                                        onItemClick(com.saku.app.AddTransaction(initialTab = 0))
                                    },
                                    onAsetClick = {
                                        onItemClick(com.saku.app.PocketsAndAssets(initialTab = 1))
                                    },
                                    onKantongClick = {
                                        onItemClick(com.saku.app.CreatePocket)
                                    },
                                    onExcelClick = {
                                        onItemClick(com.saku.app.Reports)
                                    }
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                RecentTransactionsSection(
                                    transactions = data.recentTransactions,
                                    onViewAllClick = {
                                        onItemClick(com.saku.app.Reports)
                                    },
                                    onItemClick = { tx ->
                                        onItemClick(tx.toDetail())
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth) {
                        PocketsSection(
                            pockets = data.pockets,
                            onManageClick = {
                                onItemClick(com.saku.app.PocketsAndAssets(initialTab = 0))
                            },
                            onCreatePocketClick = {
                                onItemClick(com.saku.app.CreatePocket)
                            },
                            horizontalPadding = hPad,
                            adaptive = adaptive
                        )
                    }
                }
            } else {
                // 2. Hero Balance Card (Identik dengan Frame 133 FigCraft)
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        HeroBalanceCard(
                            totalBalance = data.totalBalance,
                            totalIncome = data.totalIncome,
                            totalExpense = data.totalExpense,
                            isVisible = isBalanceVisible,
                            onToggleVisibility = { isBalanceVisible = !isBalanceVisible }
                        )
                    }
                }

                // 3. Quick Actions Row (Scan Struk, Aset Saya, Buat Kantong, Rekap Excel)
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        QuickActionsRow(
                            onScanClick = {
                                onItemClick(com.saku.app.AddTransaction(initialTab = 0))
                            },
                            onAsetClick = {
                                onItemClick(com.saku.app.PocketsAndAssets(initialTab = 1))
                            },
                            onKantongClick = {
                                onItemClick(com.saku.app.CreatePocket)
                            },
                            onExcelClick = {
                                onItemClick(com.saku.app.Reports)
                            }
                        )
                    }
                }

                // 4. Section Kantong Saya (Horizontal Pocket Carousel)
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth) {
                        PocketsSection(
                            pockets = data.pockets,
                            onManageClick = {
                                onItemClick(com.saku.app.PocketsAndAssets(initialTab = 0))
                            },
                            onCreatePocketClick = {
                                onItemClick(com.saku.app.CreatePocket)
                            },
                            horizontalPadding = hPad,
                            adaptive = adaptive
                        )
                    }
                }

                // 5. Section Riwayat Transaksi
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        RecentTransactionsSection(
                            transactions = data.recentTransactions,
                            onViewAllClick = {
                                onItemClick(com.saku.app.Reports)
                            },
                            onItemClick = { tx ->
                                onItemClick(tx.toDetail())
                            }
                        )
                    }
                }
            }

            // Bottom spacer for ergonomics
            item {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    // Brand Identity & About Dialog (Menampilkan saku_app_icon resmi)
    if (showBrandDialog) {
        SakuBrandInfoDialog(onDismiss = { showBrandDialog = false })
    }
}


// ==========================================
// 1. DASHBOARD HEADER
// ==========================================
@Composable
fun DashboardHeader(
    userName: String,
    onAvatarClick: () -> Unit
) {
    val context = LocalContext.current
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val profileImagePath by appPreferences.profileImagePath.collectAsState(initial = null)
    val avatarBitmap = ImageUtils.rememberProfileBitmap(profileImagePath)
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val trimmedName = userName.trim()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = strings.greetingPrefix,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = sakuColors.textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (trimmedName.isNotEmpty()) {
                    "$trimmedName! 👋"
                } else {
                    if (isEn) "SAKU User!" else "Sahabat SAKU!"
                },
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = strings.greetingSubtitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = sakuColors.textSecondary
            )
        }

        // Profile Avatar with Official SAKU Emblem
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(elevation = 3.dp, shape = CircleShape, spotColor = Color(0x20114232))
                .clip(CircleShape)
                .background(SakuDarkGreen)
                .border(1.5.dp, Color(0xFF226B54), CircleShape)
                .clickable(onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = "Foto Profil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (trimmedName.isNotEmpty()) {
                Text(
                    text = trimmedName.take(1).uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            } else {
                Icon(
                    painter = painterResource(id = SakuIcons.Profile),
                    contentDescription = if (isEn) "Profile" else "Profil",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// ==========================================
// 2. HERO BALANCE CARD & FLOW ARROW
// ==========================================
@Composable
fun FlowArrowIcon(
    isIncome: Boolean,
    modifier: Modifier = Modifier.size(13.dp)
) {
    val arrowColor = if (isIncome) Color(0xFF34D399) else Color(0xFFFCA5A5)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.8.dp.toPx()

        if (isIncome) {
            // Inflow: ↙ from top-right to bottom-left
            val start = Offset(w * 0.82f, h * 0.18f)
            val end = Offset(w * 0.18f, h * 0.82f)
            drawLine(
                color = arrowColor,
                start = start,
                end = end,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            val fin = w * 0.46f
            drawLine(
                color = arrowColor,
                start = end,
                end = Offset(end.x + fin, end.y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = arrowColor,
                start = end,
                end = Offset(end.x, end.y - fin),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        } else {
            // Outflow: ↗ from bottom-left to top-right
            val start = Offset(w * 0.18f, h * 0.82f)
            val end = Offset(w * 0.82f, h * 0.18f)
            drawLine(
                color = arrowColor,
                start = start,
                end = end,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            val fin = w * 0.46f
            drawLine(
                color = arrowColor,
                start = end,
                end = Offset(end.x - fin, end.y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = arrowColor,
                start = end,
                end = Offset(end.x, end.y + fin),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun HeroBalanceCard(
    totalBalance: Long,
    totalIncome: Long,
    totalExpense: Long,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(24.dp),
                spotColor = Color(0x33114232)
            )
            .background(SakuDarkGreen, RoundedCornerShape(24.dp))
            .border(1.dp, SakuDarkGreenBorder, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Label Row (end padding reserves space for top-right visibility button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 36.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(SakuEmerald, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.totalBalance,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFEAF3EF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main Balance Number (auto-fits on narrow screens or large balances)
            AutoFitSingleLineText(
                text = if (isVisible) formatRupiah(totalBalance) else "••••••••••••",
                color = Color.White,
                maxFontSize = 30.sp,
                minFontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Flow Stat Tiles (Option 1: Compact inline header + full-width tabular amount)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CashflowStatTile(
                    label = strings.monthlyIncome,
                    amountText = if (isVisible) "+${formatRupiah(Math.abs(totalIncome))}" else "••••••",
                    isIncome = true,
                    badgeBg = Color(0xFF226B54),
                    labelColor = Color(0xFFD1FAE5),
                    amountColor = Color(0xFF34D399),
                    modifier = Modifier.weight(1f)
                )

                CashflowStatTile(
                    label = strings.monthlyExpense,
                    amountText = if (isVisible) "-${formatRupiah(Math.abs(totalExpense))}" else "••••••",
                    isIncome = false,
                    badgeBg = Color(0xFF522932),
                    labelColor = Color(0xFFFFE4E6),
                    amountColor = Color(0xFFFCA5A5),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top-right visibility toggle keeps a 44dp touch target without inflating the label row height
        IconButton(
            onClick = onToggleVisibility,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 7.dp, end = 8.dp)
                .size(44.dp)
        ) {
            Icon(
                painter = painterResource(id = if (isVisible) SakuIcons.Eye else SakuIcons.EyeOff),
                contentDescription = "Toggle saldo visibility",
                tint = Color(0xFFEAF3EF),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CashflowStatTile(
    label: String,
    amountText: String,
    isIncome: Boolean,
    badgeBg: Color,
    labelColor: Color,
    amountColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF185642), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF287259), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(badgeBg, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                FlowArrowIcon(
                    isIncome = isIncome,
                    modifier = Modifier.size(11.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        AutoFitSingleLineText(
            text = amountText,
            color = amountColor,
            maxFontSize = 14.sp,
            minFontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun AutoFitSingleLineText(
    text: String,
    color: Color,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    fontWeight: FontWeight,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        val density = LocalDensity.current
        val fittedFontSize = remember(
            text,
            maxWidthPx,
            maxFontSize,
            minFontSize,
            fontWeight,
            letterSpacing,
            density.density,
            density.fontScale
        ) {
            if (maxWidthPx == Constraints.Infinity || maxWidthPx <= 0) {
                maxFontSize
            } else {
                var sizeSp = maxFontSize.value
                val minSp = minFontSize.value
                while (sizeSp > minSp) {
                    val measured = textMeasurer.measure(
                        text = text,
                        style = TextStyle(
                            fontSize = sizeSp.sp,
                            fontWeight = fontWeight,
                            letterSpacing = letterSpacing,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        constraints = Constraints(maxWidth = maxWidthPx)
                    )
                    if (!measured.didOverflowWidth) break
                    sizeSp = (sizeSp - 0.5f).coerceAtLeast(minSp)
                }
                sizeSp.sp
            }
        }

        Text(
            text = text,
            fontSize = fittedFontSize,
            fontWeight = fontWeight,
            color = color,
            letterSpacing = letterSpacing,
            textAlign = textAlign,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = if (textAlign != TextAlign.Start) Modifier.fillMaxWidth() else Modifier
        )
    }
}

// ==========================================
// 3. QUICK ACTIONS ROW
// ==========================================
@Composable
fun QuickActionsRow(
    onScanClick: () -> Unit,
    onAsetClick: () -> Unit,
    onKantongClick: () -> Unit,
    onExcelClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        QuickActionButton(
            label = strings.actionScanReceipt,
            iconRes = SakuIcons.ScanOcr,
            tint = sakuColors.iconBoxTint,
            onClick = onScanClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = strings.actionMyAssets,
            iconRes = SakuIcons.AssetBank,
            tint = sakuColors.iconBoxTint,
            onClick = onAsetClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = strings.actionCreatePocket,
            iconRes = SakuIcons.Pockets,
            tint = sakuColors.iconBoxTint,
            onClick = onKantongClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = strings.actionExcelRecap,
            iconRes = SakuIcons.Excel,
            tint = sakuColors.iconBoxTint,
            onClick = onExcelClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun QuickActionButton(
    label: String,
    @DrawableRes iconRes: Int,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                .background(sakuColors.surface, RoundedCornerShape(20.dp))
                .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = sakuColors.textDark,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ==========================================
// 4. POCKETS SECTION (Horizontal Carousel)
// ==========================================
@Composable
fun PocketsSection(
    pockets: List<PocketItem>,
    onManageClick: () -> Unit,
    onCreatePocketClick: () -> Unit = onManageClick,
    horizontalPadding: Dp = 20.dp,
    adaptive: SakuAdaptiveInfo? = null
) {
    val strings = LocalAppStrings.current
    val cardWidth = when {
        adaptive == null -> 176.dp
        adaptive.isNarrowPhone -> 156.dp
        adaptive.isMediumOrWider -> 196.dp
        else -> 176.dp
    }
    val createCardWidth = (cardWidth * 0.82f).coerceIn(132.dp, 168.dp)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = strings.myPocketsSection,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Badge Count
                Box(
                    modifier = Modifier
                        .background(sakuColors.pillBg, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${pockets.size} ${strings.pocketCountSuffix}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.pillText,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onManageClick),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(sakuColors.surface, RoundedCornerShape(14.dp))
                        .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = strings.manage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(id = SakuIcons.LinkExt),
                        contentDescription = null,
                        tint = sakuColors.textPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // Edge-to-Edge Horizontal Pocket Cards Carousel
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(pockets, key = { it.id }) { pocket ->
                PocketCard(
                    pocket = pocket,
                    onClick = onManageClick,
                    cardWidth = cardWidth
                )
            }

            item(key = "create_pocket_card") {
                CreatePocketCarouselCard(
                    onClick = onCreatePocketClick,
                    cardWidth = createCardWidth
                )
            }
        }
    }
}

@Composable
fun PocketCard(
    pocket: PocketItem,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    cardWidth: Dp = 176.dp
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val isDark = sakuColors.isDark

    val ratio = if (pocket.limit > 0L) pocket.spent.toFloat() / pocket.limit.toFloat() else 0f
    val percentUsed = (ratio * 100f).toInt().coerceAtLeast(0)
    val isOverbudget = pocket.limit > 0L && (pocket.spent > pocket.limit || ratio >= 1.0f)
    val isWarning = !isOverbudget && ratio >= 0.8f

    val iconTint = adaptivePocketAccent(pocket.accentColor, isDark)
    val iconBg = if (isDark) pocket.accentColor.copy(alpha = 0.18f) else pocket.bgColor
    val iconRes = pocket.iconRes ?: SakuIcons.forCategoryType(pocket.categoryType)

    val progressColor = when {
        isOverbudget -> if (isDark) Color(0xFFF87171) else SakuExpenseRed
        isWarning -> if (isDark) Color(0xFFFBBF24) else SakuAmber
        else -> iconTint
    }
    val badgeBg = when {
        isOverbudget -> if (isDark) SakuExpenseRed.copy(alpha = 0.22f) else Color(0xFFFFE4E6)
        isWarning -> if (isDark) SakuAmber.copy(alpha = 0.22f) else SakuAmberBg
        else -> sakuColors.pillBg
    }
    val badgeTextColor = when {
        isOverbudget -> if (isDark) Color(0xFFFCA5A5) else SakuExpenseRed
        isWarning -> if (isDark) Color(0xFFFBBF24) else SakuAmber
        else -> sakuColors.pillText
    }
    val cardBorderColor = if (isOverbudget) {
        progressColor.copy(alpha = 0.4f)
    } else {
        sakuColors.border
    }

    Box(
        modifier = modifier
            .width(cardWidth)
            .heightIn(min = 164.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surface)
            .border(1.dp, cardBorderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Category Icon + Usage Percentage Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(iconBg, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = pocket.name,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .background(badgeBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$percentUsed%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeTextColor,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Middle: Pocket Name + Remaining Balance Hero + Limit Caption
            Column {
                Text(
                    text = strings.localizePocketName(pocket.name),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                AutoFitSingleLineText(
                    text = formatRupiah(pocket.remaining),
                    color = if (isOverbudget) progressColor else sakuColors.textDark,
                    maxFontSize = 16.sp,
                    minFontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                val captionText = if (isOverbudget) {
                    "${strings.overBudgetShort} (${formatCompactRupiah(pocket.limit, isEn)})"
                } else {
                    "${strings.remainingOfPrefix} ${formatCompactRupiah(pocket.limit, isEn)}"
                }
                Text(
                    text = captionText,
                    fontSize = 11.sp,
                    fontWeight = if (isOverbudget) FontWeight.Medium else FontWeight.Normal,
                    color = if (isOverbudget) progressColor else sakuColors.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom: Smooth Quota Progress Bar
            LinearProgressIndicator(
                progress = { pocket.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = progressColor,
                trackColor = sakuColors.trackBg,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
private fun CreatePocketCarouselCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 144.dp
) {
    val strings = LocalAppStrings.current
    val borderColor = if (sakuColors.isDark) Color(0xFF2B624E) else Color(0xFFC9C4B4)

    Box(
        modifier = modifier
            .width(cardWidth)
            .heightIn(min = 164.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surfaceVariant.copy(alpha = 0.75f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 1.25.dp.toPx()
            val inset = strokeWidth / 2f
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )
        }

        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(sakuColors.pillBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Add),
                    contentDescription = strings.actionCreatePocket,
                    tint = sakuColors.pillText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.actionCreatePocket,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.title,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.createPocketCardHint,
                fontSize = 11.sp,
                color = sakuColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun adaptivePocketAccent(color: Color, isDark: Boolean): Color {
    if (!isDark) return color
    return when (color) {
        SakuEmerald, Color(0xFF059669) -> SakuEmeraldLight
        SakuAmber, Color(0xFFD97706) -> Color(0xFFFBBF24)
        SakuBlue, Color(0xFF2563EB) -> Color(0xFF60A5FA)
        SakuPurple, Color(0xFF7C3AED) -> Color(0xFFA78BFA)
        SakuExpenseRed, Color(0xFFDC2626), Color(0xFFEF4444) -> Color(0xFFF87171)
        SakuDarkGreen -> SakuEmeraldLight
        Color(0xFF4B5563) -> Color(0xFF9CA3AF)
        Color(0xFFDB2777) -> Color(0xFFF472B6)
        else -> color
    }
}

internal fun formatCompactRupiah(amount: Long, isEn: Boolean): String {
    val absAmount = Math.abs(amount)
    val prefix = if (amount < 0) "-Rp " else "Rp "
    return when {
        absAmount >= 1_000_000L -> {
            val whole = absAmount / 1_000_000L
            val remainderTenths = (absAmount % 1_000_000L) / 100_000L
            val suffix = if (isEn) "M" else " Jt"
            if (remainderTenths > 0L) {
                val sep = if (isEn) "." else ","
                "$prefix$whole$sep$remainderTenths$suffix"
            } else {
                "$prefix$whole$suffix"
            }
        }
        absAmount >= 1_000L -> {
            val suffix = if (isEn) "k" else "rb"
            "$prefix${absAmount / 1_000L}$suffix"
        }
        else -> "$prefix$absAmount"
    }
}

// ==========================================
// 5. RECENT TRANSACTIONS SECTION
// ==========================================
@Composable
fun RecentTransactionsSection(
    transactions: List<TransactionItem>,
    onViewAllClick: () -> Unit,
    onItemClick: (TransactionItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(sakuColors.iconBoxBg, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = sakuColors.iconBoxTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.recentTransactionsSection,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.surface)
                    .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onViewAllClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = strings.viewAll,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textSecondary
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    painter = painterResource(id = SakuIcons.LinkExt),
                    contentDescription = null,
                    tint = sakuColors.textSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        // Consolidated Transactions Card Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                .background(sakuColors.surface, RoundedCornerShape(20.dp))
                .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                .padding(vertical = 4.dp, horizontal = 16.dp)
        ) {
            Column {
                if (transactions.isEmpty()) {
                    Text(
                        text = strings.emptyTransactions,
                        fontSize = 13.sp,
                        color = sakuColors.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    transactions.forEachIndexed { index, tx ->
                        TransactionRowItem(item = tx, onClick = { onItemClick(tx) })
                        if (index < transactions.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(sakuColors.divider)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    item: TransactionItem,
    onClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // Category Icon Container
            val (bgColor, iconColor) = when (item.categoryType) {
                CategoryType.FOOD -> Pair(SakuAmberBg, SakuAmber)
                CategoryType.TRANSPORT -> Pair(SakuBlueBg, SakuBlue)
                CategoryType.INCOME -> Pair(if (sakuColors.isDark) Color(0xFF163E2F) else SakuMint, SakuEmerald)
                else -> Pair(sakuColors.surfaceVariant, sakuColors.title)
            }
            val iconRes = SakuIcons.forCategoryType(item.categoryType)

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(bgColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = item.title,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = strings.localizeTransactionTitle(item.title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val localizedSubtitle = if (strings == EnglishStrings) {
                    item.subtitle.replace("Makan & Minum", "Food & Beverage")
                        .replace("Transportasi", "Transportation")
                        .replace("Hiburan", "Entertainment")
                        .replace("Pemasukan", "Income")
                        .replace("Umum", "General")
                } else {
                    item.subtitle
                }
                Text(
                    text = localizedSubtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (item.isExpense) sakuColors.textSecondary else SakuEmerald
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Amount with sign and color coding
        Text(
            text = if (item.isExpense) "-${formatRupiah(Math.abs(item.amount))}" else "+${formatRupiah(item.amount)}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (item.isExpense) SakuExpenseRed else SakuIncomeGreen,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

// ==========================================
// 6. BOTTOM NAVIGATION BAR & ELEVATED FAB
// ==========================================
@Composable
fun SakuBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Bottom Bar Background Surface extends cleanly behind the system navigation bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .align(Alignment.BottomCenter),
            color = sakuColors.bottomNavBg,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top border hairline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(sakuColors.bottomNavBorder)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .height(68.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Item 0: Beranda
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navHome,
                        iconRes = SakuIcons.Home,
                        isSelected = selectedTab == 0,
                        onClick = { onTabSelected(0) }
                    )

                    // Item 1: Kantong
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navPocket,
                        iconRes = SakuIcons.Pockets,
                        isSelected = selectedTab == 1,
                        onClick = { onTabSelected(1) }
                    )

                    // Slot 2: Center Slot for FAB + "Tambah" Label (Exact same weight & vertical alignment)
                    val isAddSelected = selectedTab == 4
                    val addActiveColor = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onFabClick)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Spacer(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.navAdd,
                            fontSize = 11.sp,
                            fontWeight = if (isAddSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = addActiveColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Item 2: Laporan
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navReport,
                        iconRes = SakuIcons.Reports,
                        isSelected = selectedTab == 2,
                        onClick = { onTabSelected(2) }
                    )

                    // Item 3: Profil
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navProfile,
                        iconRes = SakuIcons.Profile,
                        isSelected = selectedTab == 3,
                        onClick = { onTabSelected(3) }
                    )
                }

                // Reserve bottom safe area inside the navbar Surface so buttons never sit behind the phone's navigation bar
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsBottomHeight(WindowInsets.navigationBars)
                )
            }
        }

        // Floating Action Button Center directly above the "Tambah" label
        val isAddActive = selectedTab == 4
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .size(48.dp)
                .shadow(elevation = if (isAddActive) 8.dp else 6.dp, shape = CircleShape, spotColor = Color(0x35114232))
                .background(
                    when {
                        isAddActive && !sakuColors.isDark -> SakuEmerald
                        sakuColors.isDark -> SakuEmerald
                        else -> SakuDarkGreen
                    },
                    CircleShape
                )
                .border(
                    width = 3.5.dp,
                    color = if (isAddActive && sakuColors.isDark) SakuEmeraldLight else sakuColors.fabBorder,
                    shape = CircleShape
                )
                .clip(CircleShape)
                .clickable(onClick = onFabClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.Add),
                contentDescription = strings.navAdd,
                tint = if (sakuColors.isDark) Color(0xFF0F241C) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun BottomNavItem(
    label: String,
    @DrawableRes iconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
    val inactiveColor = sakuColors.textMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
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
            color = if (isSelected) activeColor else inactiveColor
        )
    }
}

// ==========================================
// 7. SAKU BRAND & ABOUT DIALOG
// ==========================================
@Composable
fun SakuBrandInfoDialog(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = sakuColors.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Official saku_app_icon loaded from res/drawable/saku_app_icon.png
                Image(
                    painter = painterResource(id = R.drawable.saku_app_icon),
                    contentDescription = "SAKU App Icon",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "SAKU",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = strings.brandDialogSubtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SakuEmerald,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.brandDialogDesc,
                    fontSize = 13.sp,
                    color = sakuColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sakuColors.pillBg, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = strings.brandDialogVersion,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.pillText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = strings.close,
                    color = sakuColors.title,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// ==========================================
// UTILITY / FORMATTERS
// ==========================================
fun formatRupiah(amount: Long): String {
    val isNegative = amount < 0
    val absAmount = Math.abs(amount)
    val formatted = String.format("%,d", absAmount).replace(',', '.')
    return if (isNegative) "-Rp $formatted" else "Rp $formatted"
}

// ==========================================
// PREVIEWS FOR ANDROID STUDIO
// ==========================================
@Preview(
    name = "SAKU Dashboard - Phone Light",
    showBackground = true,
    device = Devices.PIXEL_7,
    showSystemUi = true
)
@Composable
fun SakuDashboardPreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Dashboard - Dark Mode",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun SakuDashboardDarkPreview() {
    SAKUTheme(darkTheme = true) {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Dashboard - Small Phone & Large Font",
    showBackground = true,
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.4f
)
@Composable
fun SakuDashboardSmallFontPreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Dashboard - Landscape",
    showBackground = true,
    widthDp = 800,
    heightDp = 412
)
@Composable
fun SakuDashboardLandscapePreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Dashboard - Tablet Expanded",
    showBackground = true,
    device = Devices.PIXEL_TABLET
)
@Composable
fun SakuDashboardTabletPreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "Hero Balance Card - Component",
    showBackground = true,
    backgroundColor = 0xFFF7F5EE
)
@Composable
fun HeroBalanceCardPreview() {
    SAKUTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HeroBalanceCard(
                totalBalance = 0L,
                totalIncome = 0L,
                totalExpense = 0L,
                isVisible = true,
                onToggleVisibility = {}
            )
        }
    }
}
