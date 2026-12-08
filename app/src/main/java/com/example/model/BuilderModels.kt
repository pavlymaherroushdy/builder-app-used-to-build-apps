package com.example.model

enum class ElementKind(val arabicTitle: String, val englishTag: String) {
    BUTTON("زر تفاعلي", "Button"),
    IMAGE_BUTTON("زر بصورة", "Image Button"),
    STATUS_CARD("بطاقة حالة", "Status Card"),
    COUNTER_BADGE("عداد رقمي", "Counter"),
    TOGGLE_SWITCH("مفتاح تبديل", "Toggle"),
    TEXT_LABEL("نص / عنوان", "Label"),
    INPUT_BOX("حقل إدخال", "Input")
}

data class ElementRuleSpec(
    val purpose: String = "",
    val actionTarget: String = "",
    val connectedIds: String = "",
    val mustDo: String = "",
    val mustNotDo: String = ""
)

enum class ActionType {
    INCREMENT_STATE,
    DECREMENT_STATE,
    SET_STATE,
    TOGGLE_STATE,
    RESET_STATE,
    SHOW_ALERT
}

data class GeneratedActionStep(
    val actionType: ActionType,
    val targetKey: String,
    val value: String = "",
    val guardCondition: String = "",
    val humanSummary: String = ""
)

data class CanvasElement(
    val id: String,
    val name: String,
    val kind: ElementKind,
    val label: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val backgroundColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFF,
    val borderColorHex: Long = 0xFF334155,
    val borderWidthDp: Float = 1f,
    val cornerRadiusDp: Float = 14f,
    val customImageUri: String? = null,
    val audioUri: String? = null,
    val audioName: String? = null,
    val audioVolume: Float = 0.85f,
    val audioMuted: Boolean = false,
    val ruleSpec: ElementRuleSpec = ElementRuleSpec(),
    val generatedLogic: List<GeneratedActionStep> = emptyList(),
    val generatedLogicCode: String = "",
    val logicVerified: Boolean = false
)

data class AppStateVar(
    val key: String,
    val initialValue: String,
    val description: String = ""
)

data class AppProject(
    val id: String,
    val title: String,
    val description: String = "",
    val canvasBgHex: Long = 0xFF0F172A,
    val elements: List<CanvasElement> = emptyList(),
    val stateVars: List<AppStateVar> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class IssueSeverity(val arabicLabel: String) {
    ERROR("خطأ حرج"),
    WARNING("تحذير"),
    TIP("اقتراح ذكي")
}

data class DetectedIssue(
    val id: String,
    val severity: IssueSeverity,
    val elementId: String?,
    val title: String,
    val description: String,
    val suggestedFix: String,
    val fixType: String = "UPDATE_RULE",
    val fixPayloadJson: String = ""
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val appliedChangesSummary: String? = null
)

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val taskLabel: String) : AiTaskState
    data class Streaming(val taskLabel: String, val partialText: String) : AiTaskState
    data class Success(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}
