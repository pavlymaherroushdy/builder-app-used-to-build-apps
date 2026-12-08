package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ToggleOff
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CanvasElement
import com.example.model.ElementKind
import com.example.runtime.MiniAppEngine
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceElevated
import java.io.File

@Composable
fun CanvasElementView(
    element: CanvasElement,
    runtimeState: Map<String, String>,
    isPreviewMode: Boolean,
    onInputChanged: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val resolvedLabel = MiniAppEngine.resolveLabel(element.label, runtimeState)
    val bgColor = Color(element.backgroundColorHex)
    val textColor = Color(element.textColorHex)
    val borderColor = Color(element.borderColorHex)
    val shape = RoundedCornerShape(element.cornerRadiusDp.dp)
    val hasCustomImage = !element.customImageUri.isNullOrBlank()
    val hasSound = !element.audioUri.isNullOrBlank() && !element.audioMuted

    Surface(
        modifier = modifier,
        shape = shape,
        color = bgColor,
        tonalElevation = if (element.kind == ElementKind.STATUS_CARD) 4.dp else 2.dp,
        shadowElevation = if (element.kind == ElementKind.TEXT_LABEL) 0.dp else 4.dp,
        border = if (element.borderWidthDp > 0f) {
            BorderStroke(element.borderWidthDp.dp, borderColor)
        } else null
    ) {
        when (element.kind) {
            ElementKind.IMAGE_BUTTON -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ElementImageContent(element = element)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = resolvedLabel,
                        color = textColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            ElementKind.TOGGLE_SWITCH -> {
                val isOn = runtimeState.values.any { it == "نعم" || it == "true" } &&
                    resolvedLabel.contains("نعم")
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = resolvedLabel,
                        color = textColor,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isOn) Icons.Rounded.ToggleOn else Icons.Rounded.ToggleOff,
                        contentDescription = "مفتاح تبديل",
                        tint = if (isOn) CyanPrimary else textColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            ElementKind.STATUS_CARD -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CyanPrimary)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = resolvedLabel,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 20.sp
                    )
                }
            }

            ElementKind.COUNTER_BADGE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = resolvedLabel,
                        color = textColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            ElementKind.INPUT_BOX -> {
                if (isPreviewMode && onInputChanged != null) {
                    val key = element.generatedLogic.firstOrNull()?.targetKey
                        ?: element.name.removePrefix("input_").ifBlank { "input_text" }
                    val value = runtimeState[key].orEmpty()
                    OutlinedTextField(
                        value = value,
                        onValueChange = onInputChanged,
                        placeholder = { Text(element.label, style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "حقل إدخال",
                            tint = textColor.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = resolvedLabel,
                            color = textColor.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            ElementKind.BUTTON, ElementKind.TEXT_LABEL -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCustomImage) {
                        ElementImageContent(
                            element = element,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.34f))
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = resolvedLabel,
                            color = if (hasCustomImage) Color.White else textColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!isPreviewMode) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Top
            ) {
                if (hasSound) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "يحتوي على صوت نقر",
                        tint = CyanPrimary,
                        modifier = Modifier
                            .size(15.dp)
                            .background(Color(0xCC0F172A), CircleShape)
                            .padding(2.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                }
                if (element.logicVerified) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "منطق جاهز",
                        tint = EmeraldOk,
                        modifier = Modifier
                            .size(15.dp)
                            .background(Color(0xCC0F172A), CircleShape)
                            .border(0.5.dp, ProBorderHairline, CircleShape)
                    )
                } else if (element.kind != ElementKind.STATUS_CARD && element.kind != ElementKind.TEXT_LABEL) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "بحاجة لتوليد المنطق",
                        tint = Color(0xFFFB923C),
                        modifier = Modifier
                            .size(15.dp)
                            .background(Color(0xCC0F172A), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun ElementImageContent(
    element: CanvasElement,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    if (!element.customImageUri.isNullOrBlank()) {
        AsyncImage(
            model = File(element.customImageUri),
            contentDescription = element.label,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(ProSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = "بدون صورة",
                tint = Color(0xFF64748B),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
