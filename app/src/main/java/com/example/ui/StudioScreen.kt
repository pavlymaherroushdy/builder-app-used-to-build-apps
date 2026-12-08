package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CanvasStage2D
import com.example.ui.components.CompactAiChatBox
import com.example.ui.components.ComponentLibraryPanel
import com.example.ui.components.ExportBundleDialog
import com.example.ui.components.IssueAdvisorSheet
import com.example.ui.components.LiveMiniPreviewDialog
import com.example.ui.components.RightInspectorDrawer
import com.example.ui.components.TopStudioBar
import com.example.ui.theme.ProBgObsidian

@Composable
fun StudioScreen(
    viewModel: StudioViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    Scaffold(
        containerColor = ProBgObsidian,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState.route) {
                AppRoute.HOME -> {
                    HomeScreen(
                        projects = uiState.savedProjects,
                        onCreateProject = viewModel::createAndOpenBlankProject,
                        onOpenProject = viewModel::openProject,
                        onRenameProject = viewModel::renameProject,
                        onDeleteProject = viewModel::deleteProject,
                        onExportProject = viewModel::openExportBundle
                    )
                }

                AppRoute.EDITOR -> {
                    BackHandler(enabled = !uiState.isInspectorOpen && !uiState.isPreviewOpen && !uiState.isIssueAdvisorOpen) {
                        viewModel.backToHome()
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isExpandedLayout = maxWidth >= 820.dp
                        val selectedElement = uiState.selectedElement

                        Column(modifier = Modifier.fillMaxSize()) {
                            TopStudioBar(
                                projectTitle = uiState.project.title,
                                elementCount = uiState.project.elements.size,
                                issueCount = uiState.detectedIssues.size,
                                onBackHome = viewModel::backToHome,
                                onRunPreview = viewModel::openPreview,
                                onOpenIssueAdvisor = viewModel::openIssueAdvisorAndScan,
                                onOpenExport = { viewModel.openExportBundle(uiState.project) },
                                onToggleLibrary = viewModel::toggleLibrary,
                                showLibraryToggle = !isExpandedLayout
                            )

                            if (isExpandedLayout) {
                                // Desktop / Tablet Pro Studio: Library Left | Canvas + AI Chat Center | Inspector Right
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            ComponentLibraryPanel(
                                                isVerticalSidebar = true,
                                                onAddElement = { kind -> viewModel.addElement(kind) },
                                                onPickCustomImageButton = { uri ->
                                                    viewModel.attachPickedImageToElement(context, uri, elementId = null)
                                                }
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                CanvasStage2D(
                                                    project = uiState.project,
                                                    selectedElementId = uiState.selectedElementId,
                                                    showMobileInspectAction = false,
                                                    onSelectElement = viewModel::selectElement,
                                                    onMoveElement = viewModel::moveElement,
                                                    onDragEndSave = viewModel::commitProjectSave,
                                                    onOpenInspector = viewModel::openInspectorForSelected,
                                                    onDeleteSelected = viewModel::deleteSelectedElement,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                CompactAiChatBox(
                                                    isExpanded = uiState.isChatExpanded,
                                                    messages = uiState.chatMessages,
                                                    aiChatState = uiState.aiChatState,
                                                    onToggleExpand = viewModel::toggleChat,
                                                    onSendMessage = viewModel::sendChatPrompt
                                                )
                                            }
                                        }

                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = uiState.isInspectorOpen && selectedElement != null
                                        ) {
                                            if (selectedElement != null) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                    RightInspectorDrawer(
                                                        element = selectedElement,
                                                        aiLogicState = uiState.aiLogicState,
                                                        onUpdateElement = { transform ->
                                                            viewModel.updateElement(selectedElement.id, transform = transform)
                                                        },
                                                        onPickCustomImage = { uri ->
                                                            viewModel.attachPickedImageToElement(context, uri, selectedElement.id)
                                                        },
                                                        onPickCustomAudio = { uri ->
                                                            viewModel.attachPickedAudioToElement(context, uri, selectedElement.id)
                                                        },
                                                        onTestAudio = { viewModel.testElementSound(selectedElement) },
                                                        onGenerateLogic = viewModel::generateLogicForSelectedElement,
                                                        onDeleteElement = viewModel::deleteSelectedElement,
                                                        onClose = viewModel::closeInspector,
                                                        modifier = Modifier.width(355.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Mobile Touch-First Uncluttered Workspace
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        androidx.compose.animation.AnimatedVisibility(visible = uiState.isLibraryExpanded) {
                                            ComponentLibraryPanel(
                                                isVerticalSidebar = false,
                                                onAddElement = { kind -> viewModel.addElement(kind) },
                                                onPickCustomImageButton = { uri ->
                                                    viewModel.attachPickedImageToElement(context, uri, elementId = null)
                                                }
                                            )
                                        }

                                        CanvasStage2D(
                                            project = uiState.project,
                                            selectedElementId = uiState.selectedElementId,
                                            showMobileInspectAction = true,
                                            onSelectElement = viewModel::selectElement,
                                            onMoveElement = viewModel::moveElement,
                                            onDragEndSave = viewModel::commitProjectSave,
                                            onOpenInspector = viewModel::openInspectorForSelected,
                                            onDeleteSelected = viewModel::deleteSelectedElement,
                                            modifier = Modifier.weight(1f)
                                        )

                                        CompactAiChatBox(
                                            isExpanded = uiState.isChatExpanded,
                                            messages = uiState.chatMessages,
                                            aiChatState = uiState.aiChatState,
                                            onToggleExpand = viewModel::toggleChat,
                                            onSendMessage = viewModel::sendChatPrompt
                                        )
                                    }

                                    if (uiState.isInspectorOpen && selectedElement != null) {
                                        BackHandler { viewModel.closeInspector() }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.48f))
                                                .clickable { viewModel.closeInspector() }
                                        )
                                    }

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = uiState.isInspectorOpen && selectedElement != null,
                                        enter = androidx.compose.animation.slideInHorizontally(initialOffsetX = { it }),
                                        exit = androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it }),
                                        modifier = Modifier.align(AbsoluteAlignment.CenterRight)
                                    ) {
                                        if (selectedElement != null) {
                                            RightInspectorDrawer(
                                                element = selectedElement,
                                                aiLogicState = uiState.aiLogicState,
                                                onUpdateElement = { transform ->
                                                    viewModel.updateElement(selectedElement.id, transform = transform)
                                                },
                                                onPickCustomImage = { uri ->
                                                    viewModel.attachPickedImageToElement(context, uri, selectedElement.id)
                                                },
                                                onPickCustomAudio = { uri ->
                                                    viewModel.attachPickedAudioToElement(context, uri, selectedElement.id)
                                                },
                                                onTestAudio = { viewModel.testElementSound(selectedElement) },
                                                onGenerateLogic = viewModel::generateLogicForSelectedElement,
                                                onDeleteElement = viewModel::deleteSelectedElement,
                                                onClose = viewModel::closeInspector,
                                                modifier = Modifier
                                                    .fillMaxWidth(0.90f)
                                                    .widthIn(max = 365.dp)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Mini Preview Modal
            if (uiState.isPreviewOpen) {
                BackHandler { viewModel.closePreview() }
                LiveMiniPreviewDialog(
                    project = uiState.project,
                    snapshot = uiState.runtimeSnapshot,
                    isMuted = uiState.isPreviewMuted,
                    onToggleMute = viewModel::togglePreviewGlobalMute,
                    onTapElement = viewModel::tapPreviewElement,
                    onInputChanged = viewModel::updatePreviewInput,
                    onResetRuntime = viewModel::resetPreviewState,
                    onDismissAlert = viewModel::dismissPreviewAlert,
                    onClose = viewModel::closePreview
                )
            }

            // AI Issue Detector & Fix Advisor
            if (uiState.isIssueAdvisorOpen) {
                BackHandler { viewModel.closeIssueAdvisor() }
                IssueAdvisorSheet(
                    issues = uiState.detectedIssues,
                    aiIssuesState = uiState.aiIssuesState,
                    onRescan = viewModel::runIssueScan,
                    onApplyFix = viewModel::applyIssueFix,
                    onSelectElement = { id -> viewModel.selectElement(id) },
                    onDismiss = viewModel::closeIssueAdvisor
                )
            }

            // GitHub & Vercel Self-Contained Web Bundle Export
            if (uiState.exportState.isOpen) {
                BackHandler { viewModel.closeExportBundle() }
                ExportBundleDialog(
                    state = uiState.exportState,
                    onNotify = viewModel::notifyBanner,
                    onClose = viewModel::closeExportBundle
                )
            }
        }
    }
}
