package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.AppProject
import com.example.model.CanvasElement
import com.example.runtime.MiniAppEngine
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ProBgObsidian
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceCard
import com.example.ui.theme.ProTextSecondary
import kotlin.math.roundToInt

@Composable
fun CanvasStage2D(
    project: AppProject,
    selectedElementId: String?,
    showMobileInspectAction: Boolean,
    onSelectElement: (String?) -> Unit,
    onMoveElement: (String, Float, Float) -> Unit,
    onDragEndSave: () -> Unit,
    onOpenInspector: () -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val initialState = MiniAppEngine.initialSnapshot(project).state
    val selectedElement = project.elements.firstOrNull { it.id == selectedElementId }

    val dotColor = ProBorderHairline.copy(alpha = 0.55f)
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ProBgObsidian)
            .drawBehind {
                val spacingPx = 20.dp.toPx()
                var x = spacingPx / 2f
                while (x < size.width) {
                    var y = spacingPx / 2f
                    while (y < size.height) {
                        drawCircle(color = dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        y += spacingPx
                    }
                    x += spacingPx
                }
            }
            .testTag("canvas_stage_2d")
    ) {
        // Stage status / selection action bar (no duplicate controls on desktop)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ProSurfaceCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, ProBorderHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (selectedElement != null) {
                            "${selectedElement.name}  •  X:${selectedElement.xDp.roundToInt()} Y:${selectedElement.yDp.roundToInt()}"
                        } else {
                            "لوحة التصميم 2D (${project.elements.size} عناصر)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (selectedElement != null) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily
                    )
                }
            }

            if (selectedElement != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showMobileInspectAction) {
                        Surface(
                            onClick = onOpenInspector,
                            shape = RoundedCornerShape(10.dp),
                            color = CyanPrimary,
                            contentColor = ProBgObsidian,
                            modifier = Modifier.testTag("open_inspector_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "تعديل الخصائص", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("خصائص", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Surface(
                        onClick = onDeleteSelected,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("delete_element_pill")
                    ) {
                        Box(
                            modifier = Modifier.padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف العنصر", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Scrollable centered 2D Artboard
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(verticalScroll)
                .horizontalScroll(horizontalScroll)
                .pointerInput(Unit) {
                    detectTapGestures { onSelectElement(null) }
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    modifier = Modifier
                        .width(340.dp)
                        .height(460.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(project.canvasBgHex),
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.5.dp, ProBorderHairline)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (project.elements.isEmpty()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = CyanPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "مساحة عمل فارغة",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "أضف عناصر 2D من المكتبة أو افتح المحادثة الذكية بالأسفل لوصف تطبيقك وبنائه من الصفر.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ProTextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        project.elements.forEach { element ->
                            val isSelected = element.id == selectedElementId
                            DraggableCanvasElement(
                                element = element,
                                isSelected = isSelected,
                                runtimeState = initialState,
                                onSelect = { onSelectElement(element.id) },
                                onDrag = { dxPx, dyPx ->
                                    val dxDp = with(density) { dxPx.toDp().value }
                                    val dyDp = with(density) { dyPx.toDp().value }
                                    onMoveElement(element.id, dxDp, dyDp)
                                },
                                onDragEnd = onDragEndSave
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableCanvasElement(
    element: CanvasElement,
    isSelected: Boolean,
    runtimeState: Map<String, String>,
    onSelect: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val density = LocalDensity.current
    val xPx = with(density) { element.xDp.dp.toPx() }.roundToInt()
    val yPx = with(density) { element.yDp.dp.toPx() }.roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(element.widthDp.dp)
            .height(element.heightDp.dp)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 2.5.dp,
                        color = CyanPrimary,
                        shape = RoundedCornerShape(element.cornerRadiusDp.dp + 2.dp)
                    )
                } else Modifier
            )
            .pointerInput(element.id) {
                detectTapGestures(
                    onTap = { onSelect() }
                )
            }
            .pointerInput(element.id) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                )
            }
            .testTag("canvas_element_${element.name}")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            CanvasElementView(
                element = element,
                runtimeState = runtimeState,
                isPreviewMode = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(2.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(CyanPrimary)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}
