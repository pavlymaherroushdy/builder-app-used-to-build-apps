package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ElementKind
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceCard
import com.example.ui.theme.ProSurfaceDark
import com.example.ui.theme.ProTextSecondary

private data class LibraryItemSpec(
    val kind: ElementKind,
    val icon: ImageVector,
    val hint: String
)

private val librarySpecs = listOf(
    LibraryItemSpec(ElementKind.BUTTON, Icons.Rounded.SmartButton, "أمر تفاعلي"),
    LibraryItemSpec(ElementKind.IMAGE_BUTTON, Icons.Rounded.Image, "صورة + نص"),
    LibraryItemSpec(ElementKind.STATUS_CARD, Icons.Rounded.CreditCard, "عرض حالات"),
    LibraryItemSpec(ElementKind.COUNTER_BADGE, Icons.Rounded.Numbers, "رقم متغير"),
    LibraryItemSpec(ElementKind.TOGGLE_SWITCH, Icons.Rounded.ToggleOn, "تشغيل/إيقاف"),
    LibraryItemSpec(ElementKind.TEXT_LABEL, Icons.Rounded.TextFields, "عنوان 2D"),
    LibraryItemSpec(ElementKind.INPUT_BOX, Icons.Rounded.EditNote, "إدخال نص")
)

@Composable
fun ComponentLibraryPanel(
    isVerticalSidebar: Boolean,
    onAddElement: (ElementKind) -> Unit,
    onPickCustomImageButton: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomImageButton(uri)
        }
    }

    if (isVerticalSidebar) {
        Surface(
            modifier = modifier
                .width(220.dp)
                .fillMaxHeight()
                .testTag("component_library_sidebar"),
            color = ProSurfaceDark,
            border = BorderStroke(1.dp, ProBorderHairline)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "مكتبة العناصر 2D",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "اضغط لإضافة عنصر للوحة",
                    style = MaterialTheme.typography.bodySmall,
                    color = ProTextSecondary
                )
                Spacer(Modifier.height(10.dp))

                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("upload_custom_button_image")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رفع صورة لزر", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(librarySpecs, key = { it.kind.name }) { spec ->
                        Surface(
                            onClick = { onAddElement(spec.kind) },
                            shape = RoundedCornerShape(12.dp),
                            color = ProSurfaceCard,
                            border = BorderStroke(1.dp, ProBorderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_element_${spec.kind.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.kind.arabicTitle,
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = spec.kind.arabicTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = spec.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ProTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("component_library_strip"),
            color = ProSurfaceDark,
            border = BorderStroke(1.dp, ProBorderHairline)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "upload_photo") {
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("upload_custom_button_image")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("زر بصورة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                items(librarySpecs, key = { it.kind.name }) { spec ->
                    Surface(
                        onClick = { onAddElement(spec.kind) },
                        shape = RoundedCornerShape(10.dp),
                        color = ProSurfaceCard,
                        border = BorderStroke(1.dp, ProBorderHairline),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("add_element_${spec.kind.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.kind.arabicTitle,
                                tint = CyanPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = spec.kind.arabicTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
