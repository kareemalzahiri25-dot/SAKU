package com.saku.app.ui.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.scanner.ScannerMode
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SakuIcons

@Composable
fun ReceiptProcessingScreen(
    isEn: Boolean,
    mode: ScannerMode,
    steps: List<String>,
    activeStepIndex: Int,
    capturedBitmap: ImageBitmap?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current

    BackHandler(onBack = onCancel)

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 560.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) "Processing Receipt" else "Memproses Struk",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(sakuColors.pillBg)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (mode == ScannerMode.GEMINI_AI) SakuIcons.AiGemini else SakuIcons.Flash
                            ),
                            contentDescription = null,
                            tint = sakuColors.pillText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (mode == ScannerMode.GEMINI_AI) "Gemini" else (if (isEn) "Local" else "Lokal"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.pillText
                        )
                    }
                }
            }

            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (capturedBitmap != null) {
                        Image(
                            bitmap = capturedBitmap,
                            contentDescription = if (isEn) "Captured receipt" else "Foto struk",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 104.dp, height = 132.dp)
                                .shadow(4.dp, RoundedCornerShape(18.dp), spotColor = sakuColors.cardShadow)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .shadow(3.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                .clip(CircleShape)
                                .background(sakuColors.pillBg)
                                .border(1.dp, sakuColors.border, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (mode == ScannerMode.GEMINI_AI) SakuIcons.AiGemini else SakuIcons.ScanOcr
                                ),
                                contentDescription = null,
                                tint = sakuColors.pillText,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.cardBg, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.cardBorder, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = when (mode) {
                                    ScannerMode.LOCAL_OCR -> if (isEn) "Reading on Device" else "Membaca di Perangkat"
                                    ScannerMode.GEMINI_AI -> if (isEn) "Smart Scan Analysis" else "Analisis Smart Scan"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.title,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            steps.forEachIndexed { index, stepLabel ->
                                val isCompleted = index < activeStepIndex
                                val isCurrent = index == activeStepIndex
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isCompleted -> sakuColors.chipActiveBg
                                                    isCurrent -> sakuColors.pillBg
                                                    else -> sakuColors.trackBg
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isCompleted -> Icon(
                                                painter = painterResource(id = SakuIcons.Check),
                                                contentDescription = null,
                                                tint = sakuColors.chipActiveText,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            isCurrent -> CircularProgressIndicator(
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 2.dp,
                                                color = sakuColors.title
                                            )
                                            else -> Text(
                                                text = "${index + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.textMuted
                                            )
                                        }
                                    }

                                    Text(
                                        text = stepLabel,
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent || isCompleted) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isCurrent || isCompleted) sakuColors.textDark else sakuColors.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(sakuColors.trackBg)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(16.dp))
                        .clickable(onClick = onCancel)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEn) "Cancel" else "Batalkan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.textDark
                    )
                }
            }
        }
    }
}
