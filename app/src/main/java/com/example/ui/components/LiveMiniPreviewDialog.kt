package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppProject
import com.example.model.CanvasElement
import com.example.model.ElementKind
import com.example.runtime.RuntimeSnapshot
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ProBgObsidian
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceCard
import com.example.ui.theme.ProSurfaceDark
import com.example.ui.theme.ProTextPrimary
import com.example.ui.theme.ProTextSecondary
import kotlin.math.roundToInt

@Composable
fun LiveMiniPreviewDialog(
    project: AppProject,
    snapshot: RuntimeSnapshot,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onTapElement: (CanvasElement) -> Unit,
    onInputChanged: (CanvasElement, String) -> Unit,
    onResetRuntime: () -> Unit,
    onDismissAlert: () -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 440.dp)
                .padding(vertical = 16.dp)
                .testTag("live_preview_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = ProSurfaceDark,
            border = BorderStroke(1.dp, ProBorderHairline),
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(
                    color = ProSurfaceCard,
                    border = BorderStroke(1.dp, ProBorderHairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = CyanPrimary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "معاينة حية: ${project.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ProTextPrimary
                                )
                                Text(
                                    text = "تفاعل مع الأزرار واختبر الصوت والمنطق",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ProTextSecondary
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("preview_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                                    tint = if (isMuted) MaterialTheme.colorScheme.error else CyanPrimary
                                )
                            }
                            IconButton(
                                onClick = onResetRuntime,
                                modifier = Modifier.testTag("preview_reset_button")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "إعادة ضبط التشغيل", tint = CyanPrimary)
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("preview_close_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق المعاينة", tint = ProTextPrimary)
                            }
                        }
                    }
                }

                // Guard / Alert Banner
                if (!snapshot.alertMessage.isNullOrBlank()) {
                    Surface(
                        color = AmberContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = AmberWarn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = snapshot.alertMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFEF3C7),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(onClick = onDismissAlert) {
                                Text("حسناً", color = AmberWarn)
                            }
                        }
                    }
                }

                // Interactive 2D Mini Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(430.dp)
                        .background(ProBgObsidian)
                        .verticalScroll(vScroll)
                        .horizontalScroll(hScroll)
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            modifier = Modifier
                                .width(340.dp)
                                .height(460.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = Color(project.canvasBgHex),
                            border = BorderStroke(1.5.dp, ProBorderHairline)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                project.elements.forEach { element ->
                                    val xPx = with(density) { element.xDp.dp.toPx() }.roundToInt()
                                    val yPx = with(density) { element.yDp.dp.toPx() }.roundToInt()
                                    val isInteractive = element.kind != ElementKind.STATUS_CARD &&
                                        element.kind != ElementKind.TEXT_LABEL &&
                                        element.kind != ElementKind.INPUT_BOX

                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(xPx, yPx) }
                                            .width(element.widthDp.dp)
                                            .height(element.heightDp.dp)
                                            .clip(RoundedCornerShape(element.cornerRadiusDp.dp))
                                            .then(
                                                if (isInteractive) {
                                                    Modifier.clickable { onTapElement(element) }
                                                } else Modifier
                                            )
                                            .testTag("preview_element_${element.name}")
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            CanvasElementView(
                                                element = element,
                                                runtimeState = snapshot.state,
                                                isPreviewMode = true,
                                                onInputChanged = { txt -> onInputChanged(element, txt) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live State Chips + Action Log
                Surface(
                    color = ProSurfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (snapshot.state.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                snapshot.state.entries.forEach { (k, v) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ProBgObsidian,
                                        border = BorderStroke(1.dp, ProBorderHairline)
                                    ) {
                                        Text(
                                            text = "$k = $v",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = CyanPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            text = snapshot.logs.firstOrNull().orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ProTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
