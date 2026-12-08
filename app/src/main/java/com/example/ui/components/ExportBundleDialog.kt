package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.ExportBundleState
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ProBgObsidian
import com.example.ui.theme.ProBorderHairline
import com.example.ui.theme.ProSurfaceCard
import com.example.ui.theme.ProSurfaceDark
import com.example.ui.theme.ProTextPrimary
import com.example.ui.theme.ProTextSecondary

@Composable
fun ExportBundleDialog(
    state: ExportBundleState,
    onNotify: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(state.indexHtml.toByteArray(Charsets.UTF_8))
                }
                onNotify("تم حفظ ملف index.html الجاهز للنشر على Vercel")
            } catch (_: Exception) {
                onNotify("تعذر حفظ الملف")
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val payload = if (selectedTab == 1) state.vercelJson else state.projectJson
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                onNotify("تم حفظ ملف JSON بنجاح")
            } catch (_: Exception) {
                onNotify("تعذر حفظ الملف")
            }
        }
    }

    val activeContent = when (selectedTab) {
        0 -> state.indexHtml
        1 -> state.vercelJson
        else -> state.projectJson
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .padding(vertical = 16.dp)
                .testTag("export_bundle_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = ProSurfaceDark,
            border = BorderStroke(1.dp, ProBorderHairline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = CyanPrimary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "تصدير حزمة الويب (GitHub & Vercel)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.projectTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = ProTextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("export_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                if (state.isGenerating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("جاري تجهيز حزمة الويب والوسائط...")
                    }
                } else {
                    TabRow(selectedTabIndex = selectedTab, containerColor = ProSurfaceCard) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("index.html") },
                            modifier = Modifier.testTag("export_tab_html")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("vercel.json") },
                            modifier = Modifier.testTag("export_tab_vercel")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("project.json") },
                            modifier = Modifier.testTag("export_tab_json")
                        )
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = ProSurfaceCard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ProBorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "للنشر على Vercel: احفظ index.html (يتضمن الصور والأصوات والمنطق في ملف واحد) مع vercel.json، وارفعهما إلى GitHub ثم استورده في Vercel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ProTextSecondary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Surface(
                            color = ProBgObsidian,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ProBorderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 260.dp)
                        ) {
                            Text(
                                text = activeContent.take(6000) + if (activeContent.length > 6000) "\n... (${activeContent.length} chars total)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = ProTextPrimary,
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (selectedTab == 0) {
                                        saveHtmlLauncher.launch("index.html")
                                    } else {
                                        val fileName = if (selectedTab == 1) "vercel.json" else "project.json"
                                        saveJsonLauncher.launch(fileName)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanPrimary,
                                    contentColor = ProBgObsidian
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("export_save_file_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "حفظ index.html"
                                        1 -> "حفظ vercel.json"
                                        else -> "حفظ project.json"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeContent))
                                    onNotify("تم نسخ المحتوى إلى الحافظة")
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("export_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp))
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "${state.projectTitle} - Builder Web Export")
                                        putExtra(Intent.EXTRA_TEXT, activeContent)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة الحزمة"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("export_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
