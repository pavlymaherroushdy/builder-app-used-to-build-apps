package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AiTaskState
import com.example.model.DetectedIssue
import com.example.model.IssueSeverity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ProBgObsidian
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceCard
import com.example.ui.theme.ProSurfaceDark
import com.example.ui.theme.ProTextSecondary
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueAdvisorSheet(
    issues: List<DetectedIssue>,
    aiIssuesState: AiTaskState,
    onRescan: () -> Unit,
    onApplyFix: (DetectedIssue) -> Unit,
    onSelectElement: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ProSurfaceDark,
        modifier = Modifier.testTag("issue_advisor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مستشار الأخطاء الذكي",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "يفحص العناصر والترابطات والقواعد ويقترح إصلاحات فورية",
                        style = MaterialTheme.typography.bodySmall,
                        color = ProTextSecondary
                    )
                }
                Row {
                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier.testTag("rescan_issues_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "إعادة الفحص")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (aiIssuesState) {
                is AiTaskState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(aiIssuesState.taskLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is AiTaskState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = aiIssuesState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onRescan) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }

                else -> {
                    if (issues.isEmpty()) {
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldOk)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "المشروع منظم وسليم! لا توجد أخطاء أو تعارضات حالياً.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            items(issues, key = { it.id }) { issue ->
                                IssueCard(
                                    issue = issue,
                                    onApplyFix = { onApplyFix(issue) },
                                    onSelectElement = {
                                        if (!issue.elementId.isNullOrBlank()) {
                                            onSelectElement(issue.elementId)
                                            onDismiss()
                                        }
                                    }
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
private fun IssueCard(
    issue: DetectedIssue,
    onApplyFix: () -> Unit,
    onSelectElement: () -> Unit
) {
    val (bg, tint, icon) = when (issue.severity) {
        IssueSeverity.ERROR -> Triple(RoseContainer, RoseError, Icons.Rounded.ErrorOutline)
        IssueSeverity.WARNING -> Triple(AmberContainer, AmberWarn, Icons.Rounded.WarningAmber)
        IssueSeverity.TIP -> Triple(CyanContainer, CyanPrimary, Icons.Rounded.Lightbulb)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ProSurfaceCard,
        border = BorderStroke(1.dp, ProBorderHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = issue.severity.arabicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = issue.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = issue.description,
                style = MaterialTheme.typography.bodySmall,
                color = ProTextSecondary
            )

            Surface(
                color = ProBgObsidian,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProBorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "الحل المقترح: ${issue.suggestedFix}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApplyFix,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = ProBgObsidian
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("apply_fix_${issue.id}")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تطبيق الإصلاح", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                if (!issue.elementId.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSelectElement,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("تحديد العنصر", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
