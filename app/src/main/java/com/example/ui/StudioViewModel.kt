package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.StudioAiRepository
import com.example.data.MediaStorageHelper
import com.example.data.ProjectFactory
import com.example.data.ProjectRepository
import com.example.data.ProjectSerialization
import com.example.export.WebBundleExporter
import com.example.model.AiTaskState
import com.example.model.AppProject
import com.example.model.AppStateVar
import com.example.model.CanvasElement
import com.example.model.ChatMessage
import com.example.model.DetectedIssue
import com.example.model.ElementKind
import com.example.model.ElementRuleSpec
import com.example.runtime.MiniAppEngine
import com.example.runtime.RuntimeSnapshot
import com.example.runtime.SoundEffectPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

private const val TAG = "StudioViewModel"

enum class AppRoute {
    HOME,
    EDITOR
}

data class ExportBundleState(
    val isOpen: Boolean = false,
    val isGenerating: Boolean = false,
    val projectTitle: String = "",
    val indexHtml: String = "",
    val projectJson: String = "",
    val vercelJson: String = ""
)

data class StudioUiState(
    val route: AppRoute = AppRoute.HOME,
    val savedProjects: List<AppProject> = emptyList(),
    val project: AppProject = ProjectFactory.createBlankProject(),
    val selectedElementId: String? = null,
    val isInspectorOpen: Boolean = false,
    val isLibraryExpanded: Boolean = true,
    val isPreviewOpen: Boolean = false,
    val runtimeSnapshot: RuntimeSnapshot = RuntimeSnapshot(emptyMap()),
    val isPreviewMuted: Boolean = false,
    val isIssueAdvisorOpen: Boolean = false,
    val detectedIssues: List<DetectedIssue> = emptyList(),
    val isChatExpanded: Boolean = false,
    val chatMessages: List<ChatMessage> = emptyList(),
    val exportState: ExportBundleState = ExportBundleState(),
    val aiLogicState: AiTaskState = AiTaskState.Idle,
    val aiIssuesState: AiTaskState = AiTaskState.Idle,
    val aiChatState: AiTaskState = AiTaskState.Idle,
    val statusBanner: String? = null
) {
    val selectedElement: CanvasElement?
        get() = project.elements.firstOrNull { it.id == selectedElementId }
}

class StudioViewModel(
    private val projectRepository: ProjectRepository,
    private val aiRepository: StudioAiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val soundPlayer = SoundEffectPlayer()

    init {
        viewModelScope.launch {
            projectRepository.observeProjects().collect { list ->
                _uiState.update { it.copy(savedProjects = list) }
            }
        }
    }

    override fun onCleared() {
        soundPlayer.release()
        super.onCleared()
    }

    // --- Navigation & Home Screen Project CRUD ---

    fun createAndOpenBlankProject(title: String) {
        viewModelScope.launch {
            val blank = projectRepository.createBlankProject(title)
            _uiState.update {
                it.copy(
                    route = AppRoute.EDITOR,
                    project = blank,
                    selectedElementId = null,
                    isInspectorOpen = false,
                    isPreviewOpen = false,
                    isIssueAdvisorOpen = false,
                    detectedIssues = emptyList(),
                    isChatExpanded = false,
                    chatMessages = listOf(
                        ChatMessage(
                            id = "welcome_${blank.id}",
                            isUser = false,
                            text = "مشروع «${blank.title}» جاهز على لوحة فارغة. صف فكرة التطبيق هنا أو أضف عناصر 2D من المكتبة."
                        )
                    ),
                    runtimeSnapshot = MiniAppEngine.initialSnapshot(blank),
                    aiLogicState = AiTaskState.Idle,
                    aiIssuesState = AiTaskState.Idle,
                    aiChatState = AiTaskState.Idle
                )
            }
        }
    }

    fun openProject(project: AppProject) {
        _uiState.update {
            it.copy(
                route = AppRoute.EDITOR,
                project = project,
                selectedElementId = null,
                isInspectorOpen = false,
                isPreviewOpen = false,
                isIssueAdvisorOpen = false,
                detectedIssues = emptyList(),
                isChatExpanded = false,
                chatMessages = listOf(
                    ChatMessage(
                        id = "open_${project.id}",
                        isUser = false,
                        text = "تم فتح مشروع «${project.title}» (${project.elements.size} عنصر). يمكنك تعديله أو طلب إضافات من المساعد الذكي."
                    )
                ),
                runtimeSnapshot = MiniAppEngine.initialSnapshot(project),
                aiLogicState = AiTaskState.Idle,
                aiIssuesState = AiTaskState.Idle,
                aiChatState = AiTaskState.Idle
            )
        }
    }

    fun backToHome() {
        soundPlayer.stop()
        _uiState.update {
            it.copy(
                route = AppRoute.HOME,
                selectedElementId = null,
                isInspectorOpen = false,
                isPreviewOpen = false,
                isIssueAdvisorOpen = false
            )
        }
    }

    fun renameProject(project: AppProject, newTitle: String) {
        viewModelScope.launch {
            val renamed = projectRepository.renameProject(project, newTitle)
            _uiState.update { state ->
                if (state.project.id == renamed.id) {
                    state.copy(project = renamed, statusBanner = "تم تغيير اسم المشروع إلى «${renamed.title}»")
                } else {
                    state.copy(statusBanner = "تم تغيير اسم المشروع إلى «${renamed.title}»")
                }
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            _uiState.update { it.copy(statusBanner = "تم حذف المشروع") }
        }
    }

    // --- Export Bundle (index.html + JSON + vercel.json) ---

    fun openExportBundle(targetProject: AppProject = _uiState.value.project) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    exportState = ExportBundleState(
                        isOpen = true,
                        isGenerating = true,
                        projectTitle = targetProject.title
                    )
                )
            }
            val bundle = withContext(Dispatchers.Default) {
                Triple(
                    WebBundleExporter.buildSelfContainedIndexHtml(targetProject),
                    ProjectSerialization.projectToJson(targetProject, pretty = true),
                    WebBundleExporter.buildVercelConfigJson()
                )
            }
            _uiState.update {
                it.copy(
                    exportState = ExportBundleState(
                        isOpen = true,
                        isGenerating = false,
                        projectTitle = targetProject.title,
                        indexHtml = bundle.first,
                        projectJson = bundle.second,
                        vercelJson = bundle.third
                    )
                )
            }
        }
    }

    fun closeExportBundle() {
        _uiState.update { it.copy(exportState = ExportBundleState()) }
    }

    fun notifyBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    // --- Canvas Elements & Selection ---

    fun selectElement(elementId: String?) {
        _uiState.update {
            it.copy(
                selectedElementId = elementId,
                isInspectorOpen = elementId != null,
                aiLogicState = AiTaskState.Idle
            )
        }
    }

    fun closeInspector() {
        _uiState.update { it.copy(isInspectorOpen = false) }
    }

    fun openInspectorForSelected() {
        _uiState.update { state ->
            if (state.selectedElementId != null) state.copy(isInspectorOpen = true) else state
        }
    }

    fun toggleLibrary() {
        _uiState.update { it.copy(isLibraryExpanded = !it.isLibraryExpanded) }
    }

    fun addElement(kind: ElementKind, customImageUri: String? = null) {
        val current = _uiState.value.project
        val count = current.elements.size + 1
        val offsetIndex = (current.elements.size % 5)
        val defaultX = (18f + offsetIndex * 18f).coerceIn(12f, 180f)
        val defaultY = (24f + offsetIndex * 34f).coerceIn(12f, 350f)

        val (defaultW, defaultH, defaultBg, defaultText, defaultLabel) = when (kind) {
            ElementKind.BUTTON -> Quint(148f, 56f, 0xFF0891B2, 0xFFFFFFFF, "زر $count")
            ElementKind.IMAGE_BUTTON -> Quint(146f, 116f, 0xFF1E293B, 0xFFFFFFFF, "زر بصورة $count")
            ElementKind.STATUS_CARD -> Quint(300f, 84f, 0xFF1E293B, 0xFFF8FAFC, "بطاقة حالة $count")
            ElementKind.COUNTER_BADGE -> Quint(144f, 64f, 0xFF0F766E, 0xFFFFFFFF, "العداد $count")
            ElementKind.TOGGLE_SWITCH -> Quint(288f, 56f, 0xFF1E293B, 0xFFF8FAFC, "مفتاح تبديل $count")
            ElementKind.TEXT_LABEL -> Quint(220f, 48f, 0xFF161F33, 0xFFF8FAFC, "عنوان 2D")
            ElementKind.INPUT_BOX -> Quint(288f, 60f, 0xFF1E293B, 0xFFF8FAFC, "أدخل قيمة...")
        }

        val newId = "el_${UUID.randomUUID().toString().take(6)}"
        val newElement = CanvasElement(
            id = newId,
            name = "${kind.englishTag.lowercase().replace(" ", "_")}_$count",
            kind = kind,
            label = defaultLabel,
            xDp = defaultX,
            yDp = defaultY,
            widthDp = defaultW,
            heightDp = defaultH,
            backgroundColorHex = defaultBg,
            textColorHex = defaultText,
            borderColorHex = 0xFF334155,
            borderWidthDp = 1f,
            cornerRadiusDp = 14f,
            customImageUri = customImageUri,
            ruleSpec = ElementRuleSpec()
        )

        val updatedProject = current.copy(elements = current.elements + newElement)
        persistProject(updatedProject)
        _uiState.update {
            it.copy(
                project = updatedProject,
                selectedElementId = newId,
                isInspectorOpen = true,
                statusBanner = "تمت إضافة «${kind.arabicTitle}»"
            )
        }
    }

    fun attachPickedImageToElement(context: Context, uri: Uri, elementId: String? = null) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                MediaStorageHelper.copyPickedImageToInternalStorage(context, uri)
            }
            if (savedPath == null) {
                _uiState.update { it.copy(statusBanner = "تعذر تحميل الصورة المختارة") }
                return@launch
            }
            val targetId = elementId ?: _uiState.value.selectedElementId
            if (targetId != null) {
                updateElement(targetId) { el -> el.copy(customImageUri = savedPath) }
                _uiState.update { it.copy(statusBanner = "تم تعيين الصورة للعنصر") }
            } else {
                addElement(ElementKind.IMAGE_BUTTON, customImageUri = savedPath)
            }
        }
    }

    fun attachPickedAudioToElement(context: Context, uri: Uri, elementId: String) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                MediaStorageHelper.copyPickedAudioToInternalStorage(context, uri)
            }
            if (saved == null) {
                _uiState.update { it.copy(statusBanner = "تعذر تحميل ملف الصوت") }
                return@launch
            }
            updateElement(elementId) { el ->
                el.copy(
                    audioUri = saved.filePath,
                    audioName = saved.displayName,
                    audioMuted = false
                )
            }
            _uiState.update { it.copy(statusBanner = "تم ربط صوت النقر: ${saved.displayName}") }
        }
    }

    fun testElementSound(element: CanvasElement) {
        soundPlayer.play(
            filePath = element.audioUri,
            volume = element.audioVolume,
            isMuted = element.audioMuted
        )
    }

    fun moveElement(elementId: String, deltaXDp: Float, deltaYDp: Float) {
        updateElement(elementId, saveImmediately = false) { el ->
            val maxX = (340f - el.widthDp).coerceAtLeast(4f)
            val maxY = (460f - el.heightDp).coerceAtLeast(4f)
            el.copy(
                xDp = (el.xDp + deltaXDp).coerceIn(4f, maxX),
                yDp = (el.yDp + deltaYDp).coerceIn(4f, maxY)
            )
        }
    }

    fun commitProjectSave() {
        persistProject(_uiState.value.project)
    }

    fun updateElement(
        elementId: String,
        saveImmediately: Boolean = true,
        transform: (CanvasElement) -> CanvasElement
    ) {
        val current = _uiState.value.project
        val updatedElements = current.elements.map { el ->
            if (el.id == elementId) transform(el) else el
        }
        val updatedProject = current.copy(elements = updatedElements)
        _uiState.update { it.copy(project = updatedProject) }
        if (saveImmediately) {
            persistProject(updatedProject)
        }
    }

    fun deleteSelectedElement() {
        val selectedId = _uiState.value.selectedElementId ?: return
        val current = _uiState.value.project
        val updatedProject = current.copy(
            elements = current.elements.filterNot { it.id == selectedId }
        )
        persistProject(updatedProject)
        _uiState.update {
            it.copy(
                project = updatedProject,
                selectedElementId = null,
                isInspectorOpen = false,
                statusBanner = "تم حذف العنصر"
            )
        }
    }

    // --- Live Mini Preview & Audio Playback ---

    fun openPreview() {
        val project = _uiState.value.project
        _uiState.update {
            it.copy(
                isPreviewOpen = true,
                runtimeSnapshot = MiniAppEngine.initialSnapshot(project)
            )
        }
    }

    fun closePreview() {
        soundPlayer.stop()
        _uiState.update { it.copy(isPreviewOpen = false) }
    }

    fun togglePreviewGlobalMute() {
        _uiState.update { state ->
            val nextMute = !state.isPreviewMuted
            if (nextMute) soundPlayer.stop()
            state.copy(isPreviewMuted = nextMute)
        }
    }

    fun resetPreviewState() {
        soundPlayer.stop()
        val project = _uiState.value.project
        _uiState.update {
            it.copy(runtimeSnapshot = MiniAppEngine.initialSnapshot(project))
        }
    }

    fun tapPreviewElement(element: CanvasElement) {
        val globalMuted = _uiState.value.isPreviewMuted
        soundPlayer.play(
            filePath = element.audioUri,
            volume = element.audioVolume,
            isMuted = globalMuted || element.audioMuted
        )
        val project = _uiState.value.project
        val next = MiniAppEngine.executeElementTap(element, project, _uiState.value.runtimeSnapshot)
        _uiState.update { it.copy(runtimeSnapshot = next) }
    }

    fun updatePreviewInput(element: CanvasElement, inputText: String) {
        val next = MiniAppEngine.updateInputState(element, inputText, _uiState.value.runtimeSnapshot)
        _uiState.update { it.copy(runtimeSnapshot = next) }
    }

    fun dismissPreviewAlert() {
        _uiState.update {
            it.copy(runtimeSnapshot = it.runtimeSnapshot.copy(alertMessage = null))
        }
    }

    // --- AI Smart Logic Generation ---

    fun generateLogicForSelectedElement() {
        val selected = _uiState.value.selectedElement ?: return
        val project = _uiState.value.project

        viewModelScope.launch {
            _uiState.update { it.copy(aiLogicState = AiTaskState.Loading("جاري تحليل القواعد وتوليد المنطق...")) }
            try {
                val result = aiRepository.generateElementLogic(selected, project)
                val existingKeys = project.stateVars.map { it.key }.toSet()
                val mergedVars = project.stateVars + result.newStateVars.filter { it.key !in existingKeys }

                val updatedElements = project.elements.map { el ->
                    if (el.id == selected.id) {
                        el.copy(
                            generatedLogic = result.steps,
                            generatedLogicCode = result.pseudoCode,
                            logicVerified = result.steps.isNotEmpty()
                        )
                    } else el
                }
                val updatedProject = project.copy(elements = updatedElements, stateVars = mergedVars)
                persistProject(updatedProject)

                _uiState.update {
                    it.copy(
                        project = updatedProject,
                        aiLogicState = AiTaskState.Success(result.summary),
                        statusBanner = "تم توليد المنطق للعنصر «${selected.label}»"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Logic generation timed out", e)
                _uiState.update {
                    it.copy(aiLogicState = AiTaskState.Error("انتهت مهلة الاتصال بالذكاء الاصطناعي. حاول مرة أخرى."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Logic generation failed", e)
                _uiState.update {
                    it.copy(aiLogicState = AiTaskState.Error(e.localizedMessage ?: "تعذر توليد المنطق حالياً."))
                }
            }
        }
    }

    // --- AI Issue Detector & Fix Advisor ---

    fun openIssueAdvisorAndScan() {
        _uiState.update { it.copy(isIssueAdvisorOpen = true) }
        runIssueScan()
    }

    fun closeIssueAdvisor() {
        _uiState.update { it.copy(isIssueAdvisorOpen = false) }
    }

    fun runIssueScan() {
        val project = _uiState.value.project
        viewModelScope.launch {
            _uiState.update { it.copy(aiIssuesState = AiTaskState.Loading("جاري فحص العناصر والروابط والقواعد...")) }
            try {
                val issues = aiRepository.detectProjectIssues(project)
                _uiState.update {
                    it.copy(
                        detectedIssues = issues,
                        aiIssuesState = AiTaskState.Success(
                            if (issues.isEmpty()) "ممتاز! لم يتم العثور على أي أخطاء أو تعارضات."
                            else "تم اكتشاف ${issues.size} ملاحظات."
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Issue scan timed out", e)
                _uiState.update {
                    it.copy(aiIssuesState = AiTaskState.Error("انتهت مهلة الفحص. حاول مجدداً."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Issue scan failed", e)
                _uiState.update {
                    it.copy(aiIssuesState = AiTaskState.Error(e.localizedMessage ?: "فشل فحص الأخطاء."))
                }
            }
        }
    }

    fun applyIssueFix(issue: DetectedIssue) {
        val payload = try {
            JSONObject(issue.fixPayloadJson)
        } catch (_: Exception) {
            JSONObject()
        }
        val fixField = payload.optString("fixField", "")
        val fixValue = payload.optString("fixValue", "")
        val targetId = issue.elementId

        when (issue.fixType) {
            "GENERATE_LOGIC" -> {
                if (targetId != null) {
                    selectElement(targetId)
                    _uiState.update {
                        it.copy(
                            isIssueAdvisorOpen = false,
                            detectedIssues = it.detectedIssues.filterNot { item -> item.id == issue.id }
                        )
                    }
                    generateLogicForSelectedElement()
                    return
                }
            }
            "ADD_STATE_VAR" -> {
                val varKey = fixField.ifBlank { fixValue.ifBlank { "custom_state" } }
                val current = _uiState.value.project
                if (current.stateVars.none { it.key == varKey }) {
                    val updated = current.copy(
                        stateVars = current.stateVars + AppStateVar(
                            key = varKey,
                            initialValue = fixValue.ifBlank { "0" },
                            description = issue.title
                        )
                    )
                    persistProject(updated)
                    _uiState.update { it.copy(project = updated) }
                }
            }
            "MOVE_ELEMENT" -> {
                if (targetId != null) {
                    updateElement(targetId) { el ->
                        val newY = fixValue.toFloatOrNull() ?: (el.yDp + 64f).coerceAtMost(380f)
                        el.copy(yDp = newY)
                    }
                }
            }
            else -> {
                if (targetId != null) {
                    val fallbackText = fixValue.ifBlank { issue.suggestedFix }
                    updateElement(targetId) { el ->
                        val updatedSpec = when (fixField) {
                            "purpose" -> el.ruleSpec.copy(purpose = fallbackText)
                            "actionTarget" -> el.ruleSpec.copy(actionTarget = fallbackText)
                            "connectedIds" -> el.ruleSpec.copy(connectedIds = fallbackText)
                            "mustDo" -> el.ruleSpec.copy(mustDo = fallbackText)
                            "mustNotDo" -> el.ruleSpec.copy(mustNotDo = fallbackText)
                            else -> el.ruleSpec.copy(
                                mustNotDo = el.ruleSpec.mustNotDo.ifBlank { fallbackText }
                            )
                        }
                        el.copy(ruleSpec = updatedSpec, logicVerified = true)
                    }
                }
            }
        }

        _uiState.update {
            it.copy(
                detectedIssues = it.detectedIssues.filterNot { item -> item.id == issue.id },
                statusBanner = "تم تطبيق الإصلاح: ${issue.title}"
            )
        }
    }

    // --- Compact AI Builder Chat ---

    fun toggleChat() {
        _uiState.update { it.copy(isChatExpanded = !it.isChatExpanded) }
    }

    fun sendChatPrompt(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        val historyBefore = _uiState.value.chatMessages
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                aiChatState = AiTaskState.Loading("جاري بناء وتعديل العناصر...")
            )
        }

        val currentProject = _uiState.value.project
        viewModelScope.launch {
            try {
                val result = aiRepository.sendBuilderChat(trimmed, currentProject, historyBefore)

                val mergedVars = if (result.replaceAllElements && result.upsertStateVars.isNotEmpty()) {
                    result.upsertStateVars
                } else {
                    val map = currentProject.stateVars.associateBy { it.key }.toMutableMap()
                    result.upsertStateVars.forEach { map[it.key] = it }
                    map.values.toList()
                }

                val mergedElements = if (result.replaceAllElements && result.upsertElements.isNotEmpty()) {
                    result.upsertElements
                } else {
                    val existingById = currentProject.elements.associateBy { it.id }
                    val updatedList = currentProject.elements.map { existing ->
                        val replacement = result.upsertElements.firstOrNull { it.id == existing.id }
                        if (replacement != null) {
                            // Preserve user-uploaded media/audio if AI updates text/logic
                            replacement.copy(
                                customImageUri = existing.customImageUri,
                                audioUri = existing.audioUri,
                                audioName = existing.audioName,
                                audioVolume = existing.audioVolume,
                                audioMuted = existing.audioMuted
                            )
                        } else existing
                    }.toMutableList()

                    result.upsertElements.forEach { newEl ->
                        if (!existingById.containsKey(newEl.id)) {
                            updatedList.add(newEl)
                        }
                    }
                    updatedList
                }

                val updatedProject = currentProject.copy(
                    title = result.projectTitle ?: currentProject.title,
                    stateVars = mergedVars,
                    elements = mergedElements
                )
                persistProject(updatedProject)

                val aiReplyMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = result.reply,
                    appliedChangesSummary = result.changesSummary.takeIf { it.isNotBlank() }
                )

                _uiState.update {
                    it.copy(
                        project = updatedProject,
                        runtimeSnapshot = MiniAppEngine.initialSnapshot(updatedProject),
                        chatMessages = it.chatMessages + aiReplyMsg,
                        aiChatState = AiTaskState.Idle,
                        statusBanner = result.changesSummary.takeIf { s -> s.isNotBlank() }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _uiState.update {
                    it.copy(aiChatState = AiTaskState.Error("انتهت مهلة الرد. حاول مرة أخرى."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat request failed", e)
                _uiState.update {
                    it.copy(aiChatState = AiTaskState.Error(e.localizedMessage ?: "تعذر التواصل مع المساعد الذكي."))
                }
            }
        }
    }

    private fun persistProject(project: AppProject) {
        viewModelScope.launch {
            projectRepository.saveProject(project)
        }
    }

    private data class Quint(
        val w: Float,
        val h: Float,
        val bg: Long,
        val text: Long,
        val label: String
    )

    class Factory(
        private val projectRepository: ProjectRepository,
        private val aiRepository: StudioAiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioViewModel(projectRepository, aiRepository) as T
        }
    }
}
