package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiTaskState
import com.example.model.CanvasElement
import com.example.ui.theme.AiCoralDeep
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ProBgObsidian
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceCard
import com.example.ui.theme.ProSurfaceDark
import com.example.ui.theme.ProTextSecondary
import kotlin.math.roundToInt

private val paletteColors = listOf(
    0xFF0891B2L, // Cyan
    0xFFEA580CL, // Coral
    0xFF0F766EL, // Emerald Teal
    0xFF1E293BL, // Pro Slate
    0xFF4F46E5L, // Indigo
    0xFFBE123CL, // Rose
    0xFFD97706L, // Amber
    0xFF334155L, // Muted Slate
    0xFF070B14L, // Deep Obsidian
    0xFFF8FAFC  // Crisp Light
)

@Composable
fun RightInspectorDrawer(
    element: CanvasElement,
    aiLogicState: AiTaskState,
    onUpdateElement: ((CanvasElement) -> CanvasElement) -> Unit,
    onPickCustomImage: (android.net.Uri) -> Unit,
    onPickCustomAudio: (android.net.Uri) -> Unit,
    onTestAudio: () -> Unit,
    onGenerateLogic: () -> Unit,
    onDeleteElement: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomImage(uri)
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickCustomAudio(uri)
    }

    val hasCustomImage = !element.customImageUri.isNullOrBlank()
    val hasAudio = !element.audioUri.isNullOrBlank()

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .testTag("right_inspector_drawer"),
        color = ProSurfaceDark,
        tonalElevation = 4.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, ProBorderHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = element.kind.arabicTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = element.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDeleteElement,
                        modifier = Modifier.testTag("inspector_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف العنصر",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("inspector_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق"
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ProSurfaceCard
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("المظهر والصوت", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("inspector_tab_appearance")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("القواعد والمنطق ✨", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("inspector_tab_logic")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    // --- IMAGE & TEXT ---
                    Text(
                        text = "صورة العنصر المخصصة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasCustomImage) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, ProBorderHairline, RoundedCornerShape(10.dp))
                            ) {
                                ElementImageContent(element = element)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("inspector_upload_image_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasCustomImage) "تغيير الصورة" else "رفع صورة")
                        }

                        if (hasCustomImage) {
                            IconButton(
                                onClick = { onUpdateElement { it.copy(customImageUri = null) } },
                                modifier = Modifier.testTag("inspector_clear_image_button")
                            ) {
                                Icon(Icons.Rounded.HideImage, contentDescription = "إزالة الصورة")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = element.label,
                        onValueChange = { newText -> onUpdateElement { it.copy(label = newText) } },
                        label = { Text("النص الداخلي (يدعم {اسم_المتغير})") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inspector_label_input"),
                        maxLines = 3
                    )

                    if (!hasCustomImage) {
                        Text(
                            text = "لون الخلفية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        ColorSwatchGrid(
                            selectedHex = element.backgroundColorHex,
                            onSelectHex = { hex ->
                                val isLightBg = hex == 0xFFF8FAFC
                                onUpdateElement {
                                    it.copy(
                                        backgroundColorHex = hex,
                                        textColorHex = if (isLightBg) 0xFF0F172AL else 0xFFFFFFFFL
                                    )
                                }
                            }
                        )
                    }

                    HorizontalDivider(color = ProBorderHairline)

                    // --- AUDIO ON CLICK ---
                    Text(
                        text = "صوت عند النقر (MP3 / WAV / OGG)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ProSurfaceCard,
                        border = BorderStroke(1.dp, ProBorderHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("inspector_upload_audio_button")
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (hasAudio) (element.audioName ?: "ملف صوتي") else "رفع ملف صوت",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (hasAudio) {
                                    IconButton(
                                        onClick = onTestAudio,
                                        modifier = Modifier.testTag("inspector_test_audio_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "تجربة الصوت", tint = CyanPrimary)
                                    }
                                    IconButton(
                                        onClick = { onUpdateElement { it.copy(audioMuted = !it.audioMuted) } },
                                        modifier = Modifier.testTag("inspector_mute_audio_button")
                                    ) {
                                        Icon(
                                            imageVector = if (element.audioMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (element.audioMuted) "إلغاء الكتم" else "كتم الصوت",
                                            tint = if (element.audioMuted) MaterialTheme.colorScheme.error else EmeraldOk
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onUpdateElement {
                                                it.copy(audioUri = null, audioName = null, audioMuted = false)
                                            }
                                        },
                                        modifier = Modifier.testTag("inspector_clear_audio_button")
                                    ) {
                                        Icon(Icons.Rounded.MusicOff, contentDescription = "إزالة الصوت")
                                    }
                                }
                            }

                            if (hasAudio) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("مستوى الصوت", style = MaterialTheme.typography.bodySmall, color = ProTextSecondary)
                                    Text(
                                        text = "${(element.audioVolume * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = CyanPrimary
                                    )
                                }
                                Slider(
                                    value = element.audioVolume,
                                    onValueChange = { vol -> onUpdateElement { it.copy(audioVolume = vol) } },
                                    valueRange = 0f..1f
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = ProBorderHairline)

                    // --- DIMENSIONS, POSITION & BORDER ---
                    DimensionSliderRow(
                        label = "العرض (Width)",
                        value = element.widthDp,
                        range = 72f..320f,
                        onValueChange = { w -> onUpdateElement { it.copy(widthDp = w) } }
                    )
                    DimensionSliderRow(
                        label = "الارتفاع (Height)",
                        value = element.heightDp,
                        range = 44f..220f,
                        onValueChange = { h -> onUpdateElement { it.copy(heightDp = h) } }
                    )
                    DimensionSliderRow(
                        label = "الموضع الأفقي (X)",
                        value = element.xDp,
                        range = 4f..260f,
                        onValueChange = { x -> onUpdateElement { it.copy(xDp = x) } }
                    )
                    DimensionSliderRow(
                        label = "الموضع العمودي (Y)",
                        value = element.yDp,
                        range = 4f..410f,
                        onValueChange = { y -> onUpdateElement { it.copy(yDp = y) } }
                    )
                    DimensionSliderRow(
                        label = "استدارة الحواف",
                        value = element.cornerRadiusDp,
                        range = 0f..32f,
                        onValueChange = { r -> onUpdateElement { it.copy(cornerRadiusDp = r) } }
                    )
                    DimensionSliderRow(
                        label = "سماكة الإطار",
                        value = element.borderWidthDp,
                        range = 0f..4f,
                        onValueChange = { b -> onUpdateElement { it.copy(borderWidthDp = b) } }
                    )
                } else {
                    // --- BEHAVIOR RULES & AI SMART LOGIC ---
                    Text(
                        text = "حدّد سلوك العنصر بلغة طبيعية ليولّد الذكاء الاصطناعي منطق التشغيل:",
                        style = MaterialTheme.typography.bodySmall,
                        color = ProTextSecondary
                    )

                    OutlinedTextField(
                        value = element.ruleSpec.purpose,
                        onValueChange = { v -> onUpdateElement { it.copy(ruleSpec = it.ruleSpec.copy(purpose = v)) } },
                        label = { Text("1. لماذا يوجد هذا العنصر؟") },
                        modifier = Modifier.fillMaxWidth().testTag("rule_purpose_input"),
                        minLines = 2
                    )

                    OutlinedTextField(
                        value = element.ruleSpec.actionTarget,
                        onValueChange = { v -> onUpdateElement { it.copy(ruleSpec = it.ruleSpec.copy(actionTarget = v)) } },
                        label = { Text("2. ماذا يفعل أو يفتح؟") },
                        modifier = Modifier.fillMaxWidth().testTag("rule_action_input"),
                        minLines = 2
                    )

                    OutlinedTextField(
                        value = element.ruleSpec.connectedIds,
                        onValueChange = { v -> onUpdateElement { it.copy(ruleSpec = it.ruleSpec.copy(connectedIds = v)) } },
                        label = { Text("3. العناصر والحالات المرتبطة به") },
                        modifier = Modifier.fillMaxWidth().testTag("rule_connected_input")
                    )

                    OutlinedTextField(
                        value = element.ruleSpec.mustDo,
                        onValueChange = { v -> onUpdateElement { it.copy(ruleSpec = it.ruleSpec.copy(mustDo = v)) } },
                        label = { Text("4. ما يجب أن يفعله دائماً (MUST)") },
                        modifier = Modifier.fillMaxWidth().testTag("rule_must_do_input"),
                        minLines = 2
                    )

                    OutlinedTextField(
                        value = element.ruleSpec.mustNotDo,
                        onValueChange = { v -> onUpdateElement { it.copy(ruleSpec = it.ruleSpec.copy(mustNotDo = v)) } },
                        label = { Text("5. ما يُمنع أن يفعله (MUST NOT)") },
                        modifier = Modifier.fillMaxWidth().testTag("rule_must_not_do_input"),
                        minLines = 2
                    )

                    val isGenerating = aiLogicState is AiTaskState.Loading
                    Button(
                        onClick = onGenerateLogic,
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AiCoralDeep,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_logic_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("جاري توليد المنطق...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("توليد المنطق بالذكاء الاصطناعي", fontWeight = FontWeight.Bold)
                        }
                    }

                    when (aiLogicState) {
                        is AiTaskState.Success -> {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldOk)
                                    Spacer(Modifier.width(8.dp))
                                    Text(aiLogicState.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        is AiTaskState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = aiLogicState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        else -> Unit
                    }

                    if (element.generatedLogicCode.isNotBlank() || element.generatedLogic.isNotEmpty()) {
                        Surface(
                            color = ProBgObsidian,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ProBorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "المنطق المولّد (${element.generatedLogic.size} خطوات):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = element.generatedLogicCode.ifBlank {
                                        element.generatedLogic.joinToString("\n") { "• ${it.humanSummary}" }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFamily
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
private fun ColorSwatchGrid(
    selectedHex: Long,
    onSelectHex: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            paletteColors.take(5).forEach { hex ->
                ColorSwatch(hex, selectedHex == hex) { onSelectHex(hex) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            paletteColors.drop(5).forEach { hex ->
                ColorSwatch(hex, selectedHex == hex) { onSelectHex(hex) }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    colorHex: Long,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(colorHex))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) CyanPrimary else ProBorderHairline,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun DimensionSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = "${value.roundToInt()} dp",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                color = CyanPrimary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
