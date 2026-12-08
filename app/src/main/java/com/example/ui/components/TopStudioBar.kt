package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AiCoralAccent
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ProBgObsidian
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceDark
import com.example.ui.theme.ProTextPrimary
import com.example.ui.theme.ProTextSecondary

@Composable
fun TopStudioBar(
    projectTitle: String,
    elementCount: Int,
    issueCount: Int,
    onBackHome: () -> Unit,
    onRunPreview: () -> Unit,
    onOpenIssueAdvisor: () -> Unit,
    onOpenExport: () -> Unit,
    onToggleLibrary: () -> Unit,
    showLibraryToggle: Boolean
) {
    Surface(
        color = ProSurfaceDark,
        contentColor = ProTextPrimary,
        border = BorderStroke(1.dp, ProBorderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBackHome,
                    modifier = Modifier.testTag("back_home_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "العودة للرئيسية",
                        tint = ProTextPrimary
                    )
                }

                if (showLibraryToggle) {
                    IconButton(
                        onClick = onToggleLibrary,
                        modifier = Modifier.testTag("toggle_library_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = "مكتبة العناصر",
                            tint = CyanPrimary
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = projectTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ProTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Builder • $elementCount عناصر",
                        style = MaterialTheme.typography.bodySmall,
                        color = ProTextSecondary,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onOpenIssueAdvisor,
                    modifier = Modifier.testTag("issue_detector_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (issueCount > 0) {
                                Badge(containerColor = AiCoralAccent, contentColor = ProBgObsidian) {
                                    Text(issueCount.toString(), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = "فحص الأخطاء",
                            tint = AmberWarn
                        )
                    }
                }

                IconButton(
                    onClick = onOpenExport,
                    modifier = Modifier.testTag("export_bundle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = "تصدير حزمة الويب لـ GitHub و Vercel",
                        tint = ProTextPrimary
                    )
                }

                Button(
                    onClick = onRunPreview,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = ProBgObsidian
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("run_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "تشغيل",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
