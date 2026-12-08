package com.example.ai

import android.util.Log
import com.example.data.ProjectSerialization
import com.example.model.ActionType
import com.example.model.AppProject
import com.example.model.AppStateVar
import com.example.model.CanvasElement
import com.example.model.ChatMessage
import com.example.model.DetectedIssue
import com.example.model.ElementKind
import com.example.model.ElementRuleSpec
import com.example.model.GeneratedActionStep
import com.example.model.IssueSeverity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "StudioAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedLogicResult(
    val summary: String,
    val pseudoCode: String,
    val steps: List<GeneratedActionStep>,
    val newStateVars: List<AppStateVar>
)

data class BuilderChatResult(
    val reply: String,
    val changesSummary: String,
    val projectTitle: String?,
    val replaceAllElements: Boolean,
    val upsertStateVars: List<AppStateVar>,
    val upsertElements: List<CanvasElement>
)

class StudioAiRepository {

    // --- 1. Schemas ---

    private val actionStepSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = ActionType.entries.map { it.name },
                description = "Operation type executed when the element is tapped or triggered"
            ),
            "targetKey" to Schema.string(description = "Target state variable key (e.g., orders_count, status_text)"),
            "value" to Schema.string(description = "Value, numeric delta, or pipe-separated toggle pair like نعم|لا"),
            "guardCondition" to Schema.string(description = "Optional boolean condition like orders_count < 10 or orders_count > 0"),
            "humanSummary" to Schema.string(description = "Short Arabic summary of this action step")
        ),
        optionalProperties = listOf("value", "guardCondition", "humanSummary")
    )

    private val stateVarSchema = Schema.obj(
        properties = mapOf(
            "key" to Schema.string(description = "Snake_case ASCII state key"),
            "initialValue" to Schema.string(description = "Initial string or numeric value"),
            "description" to Schema.string(description = "Short Arabic description")
        )
    )

    private val logicResultSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Clear Arabic explanation of the generated behavior"),
            "pseudoCode" to Schema.string(description = "Clean readable pseudo-logic block without syntax clutter"),
            "steps" to Schema.array(items = actionStepSchema, description = "Ordered executable 2D runtime steps"),
            "newStateVars" to Schema.array(items = stateVarSchema, description = "Any newly introduced state variables needed by the steps")
        )
    )

    private val issuesSchema = Schema.obj(
        properties = mapOf(
            "issues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "severity" to Schema.enumeration(values = listOf("ERROR", "WARNING", "TIP")),
                        "elementId" to Schema.string(description = "Element id or empty string if project-wide", nullable = true),
                        "title" to Schema.string(description = "Concise Arabic issue title"),
                        "description" to Schema.string(description = "Clear Arabic explanation of the broken, conflicting, or incomplete behavior"),
                        "suggestedFix" to Schema.string(description = "Concrete Arabic fix suggestion"),
                        "fixType" to Schema.enumeration(values = listOf("UPDATE_RULE", "GENERATE_LOGIC", "MOVE_ELEMENT", "ADD_STATE_VAR")),
                        "fixField" to Schema.string(description = "Target field like mustNotDo, mustDo, label, xDp, or stateVarKey"),
                        "fixValue" to Schema.string(description = "Concrete replacement value to apply automatically")
                    ),
                    optionalProperties = listOf("elementId", "fixField", "fixValue")
                )
            )
        )
    )

    private val chatElementSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(description = "Existing element id to update, or new unique id like el_tip_btn"),
            "name" to Schema.string(description = "Short ASCII identifier like btn_discount"),
            "kind" to Schema.enumeration(values = ElementKind.entries.map { it.name }),
            "label" to Schema.string(description = "Arabic display label; can interpolate state like {total_egp}"),
            "xDp" to Schema.double(description = "X coordinate from 12 to 220"),
            "yDp" to Schema.double(description = "Y coordinate from 12 to 420"),
            "widthDp" to Schema.double(description = "Width from 96 to 308"),
            "heightDp" to Schema.double(description = "Height from 48 to 140"),
            "backgroundColorHexStr" to Schema.string(description = "Hex ARGB string like #FF0891B2"),
            "textColorHexStr" to Schema.string(description = "Hex ARGB string like #FFFFFFFF"),
            "purpose" to Schema.string(),
            "actionTarget" to Schema.string(),
            "connectedIds" to Schema.string(),
            "mustDo" to Schema.string(),
            "mustNotDo" to Schema.string(),
            "steps" to Schema.array(items = actionStepSchema),
            "pseudoCode" to Schema.string()
        )
    )

    private val chatResultSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Friendly Egyptian/modern Arabic reply to the user"),
            "changesSummary" to Schema.string(description = "Short Arabic badge describing changes applied, or empty if none"),
            "projectTitle" to Schema.string(description = "Updated project title if creating/renaming app, else empty"),
            "replaceAllElements" to Schema.boolean(description = "True only if user asked to replace/build a brand new 2D app from scratch"),
            "upsertStateVars" to Schema.array(items = stateVarSchema),
            "upsertElements" to Schema.array(items = chatElementSchema)
        )
    )

    // --- 2. Lazy Models (Primary + Automatic Failover) ---

    private fun buildConfig(schema: Schema, maxTokens: Int, level: ThinkingLevel): GenerationConfig =
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }

    private val logicPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(logicResultSchema, 4096, ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are the smart logic engine for 'Builder', a professional 2D visual no-code app builder. " +
                        "Convert the element's Arabic/English natural language rules (purpose, actionTarget, connectedIds, mustDo, mustNotDo) " +
                        "into clean, deterministic 2D runtime steps and readable pseudo-code. " +
                        "Enforce 'mustNotDo' using guardCondition expressions (e.g. 'count > 0', 'count < 10'). " +
                        "Write all Arabic descriptions cleanly and concisely."
                )
            }
        )
    }

    private val logicFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(logicResultSchema, 4096, ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are the smart logic engine for 'Builder', a 2D visual no-code app builder. " +
                        "Convert natural language rules into deterministic 2D runtime steps and readable pseudo-code. " +
                        "Enforce 'mustNotDo' via guardCondition."
                )
            }
        )
    }

    private val issuesPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(issuesSchema, 6144, ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are an expert QA and UX advisor inside 'Builder'. " +
                        "Inspect all 2D elements, positions (overlaps inside 340dp x 460dp stage), empty or conflicting rules (mustDo vs mustNotDo), " +
                        "missing generated logic, and unreferenced state placeholders {var}. " +
                        "Return actionable issues in clear Arabic with concrete auto-fix values."
                )
            }
        )
    }

    private val issuesFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(issuesSchema, 6144, ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are an expert QA advisor inside 'Builder'. " +
                        "Inspect elements, overlaps, conflicting/incomplete rules, and missing logic. Return actionable Arabic issues with auto-fix values."
                )
            }
        )
    }

    private val chatPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(chatResultSchema, 8192, ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are the AI co-builder inside 'Builder', a professional 2D visual app & tool builder. " +
                        "Canvas stage is 340dp wide by 460dp tall with dark slate background (#0F172A). " +
                        "Keep elements neatly arranged inside xDp 12..328, yDp 12..440, widthDp 96..308, with zero overlaps! " +
                        "When the user describes an app idea from a blank canvas or asks for modifications, respond clearly in Arabic " +
                        "and return structured upsertElements and upsertStateVars with complete Arabic rules, vibrant pro dark-UI colors, and working steps. " +
                        "Never build 3D engines — stay strictly 2D UI & interactive tools."
                )
            }
        )
    }

    private val chatFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(chatResultSchema, 8192, ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are the AI co-builder inside 'Builder'. Canvas is 340dp x 460dp (#0F172A). " +
                        "Respond in Arabic and return structured upsertElements and upsertStateVars with complete rules and working steps."
                )
            }
        )
    }

    // --- 3. Failover Helper ---

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
    }

    // --- 4. Public AI Operations ---

    suspend fun generateElementLogic(
        element: CanvasElement,
        project: AppProject
    ): GeneratedLogicResult {
        val stateSummary = project.stateVars.joinToString("\n") { "- ${it.key} (init=${it.initialValue}): ${it.description}" }
        val otherElements = project.elements.filter { it.id != element.id }
            .joinToString("\n") { "- id=${it.id}, name=${it.name}, kind=${it.kind.name}, label=${it.label}" }

        val prompt = """
            Generate executable 2D logic for this selected element:
            Element id: ${element.id}
            Element name: ${element.name}
            Kind: ${element.kind.name}
            Label: ${element.label}

            Natural Language Specification:
            1. Why it exists (purpose): ${element.ruleSpec.purpose}
            2. What it does/opens (actionTarget): ${element.ruleSpec.actionTarget}
            3. Connected elements/states: ${element.ruleSpec.connectedIds}
            4. MUST do: ${element.ruleSpec.mustDo}
            5. MUST NOT do: ${element.ruleSpec.mustNotDo}

            Existing App State Variables:
            $stateSummary

            Other Elements on Canvas:
            $otherElements
        """.trimIndent()

        val rawJson = streamJson(logicPrimary, logicFallback, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("أعاد النموذج استجابة فارغة.")

        val obj = JSONObject(rawJson)
        val steps = ProjectSerialization.stepsFromJsonArray(obj.optJSONArray("steps") ?: JSONArray())
        val newVarsArr = obj.optJSONArray("newStateVars") ?: JSONArray()
        val newVars = (0 until newVarsArr.length()).mapNotNull { i ->
            val v = newVarsArr.optJSONObject(i) ?: return@mapNotNull null
            val key = v.optString("key").trim()
            if (key.isBlank()) null else AppStateVar(
                key = key,
                initialValue = v.optString("initialValue", "0"),
                description = v.optString("description")
            )
        }
        return GeneratedLogicResult(
            summary = obj.optString("summary", "تم توليد المنطق بنجاح"),
            pseudoCode = obj.optString("pseudoCode", ""),
            steps = steps,
            newStateVars = newVars
        )
    }

    suspend fun detectProjectIssues(project: AppProject): List<DetectedIssue> {
        val projectJson = ProjectSerialization.projectToJson(project)
        val prompt = """
            Analyze this 2D App Project JSON for:
            - Elements with missing or empty ruleSpec fields (especially mustDo / mustNotDo / purpose)
            - Buttons or toggles that have no generatedLogic yet (logicVerified == false or empty steps)
            - Overlapping elements on the 340dp-wide 2D canvas or elements placed out of bounds
            - Broken {state_var} placeholders in labels or steps referencing non-existent state variables
            - Conflicting rules between mustDo and mustNotDo

            Project JSON:
            $projectJson
        """.trimIndent()

        val rawJson = streamJson(issuesPrimary, issuesFallback, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("أعاد النموذج استجابة فارغة.")

        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("issues") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val sevStr = item.optString("severity", "WARNING")
            val severity = IssueSeverity.entries.firstOrNull { it.name == sevStr } ?: IssueSeverity.WARNING
            val fixType = item.optString("fixType", "UPDATE_RULE")
            val fixField = item.optString("fixField", "")
            val fixValue = item.optString("fixValue", "")
            val payloadJson = JSONObject().apply {
                put("fixField", fixField)
                put("fixValue", fixValue)
            }.toString()

            DetectedIssue(
                id = UUID.randomUUID().toString(),
                severity = severity,
                elementId = item.optString("elementId").takeIf { it.isNotBlank() && it != "null" },
                title = item.optString("title", "ملاحظة فحص"),
                description = item.optString("description", ""),
                suggestedFix = item.optString("suggestedFix", ""),
                fixType = fixType,
                fixPayloadJson = payloadJson
            )
        }
    }

    suspend fun sendBuilderChat(
        userMessage: String,
        project: AppProject,
        history: List<ChatMessage>
    ): BuilderChatResult {
        val recentHistory = history.takeLast(6).joinToString("\n") {
            val role = if (it.isUser) "المستخدم" else "المساعد"
            "$role: ${it.text}"
        }
        val projectJson = ProjectSerialization.projectToJson(project)

        val prompt = """
            Current 2D Project State:
            $projectJson

            Recent Conversation:
            $recentHistory

            New User Request:
            $userMessage
        """.trimIndent()

        val rawJson = streamJson(chatPrimary, chatFallback, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("أعاد النموذج استجابة فارغة.")

        val obj = JSONObject(rawJson)
        val varsArr = obj.optJSONArray("upsertStateVars") ?: JSONArray()
        val upsertVars = (0 until varsArr.length()).mapNotNull { i ->
            val v = varsArr.optJSONObject(i) ?: return@mapNotNull null
            val key = v.optString("key").trim()
            if (key.isBlank()) null else AppStateVar(
                key = key,
                initialValue = v.optString("initialValue", "0"),
                description = v.optString("description")
            )
        }

        val elemArr = obj.optJSONArray("upsertElements") ?: JSONArray()
        val upsertElements = (0 until elemArr.length()).mapNotNull { i ->
            val e = elemArr.optJSONObject(i) ?: return@mapNotNull null
            val kind = ElementKind.entries.firstOrNull { it.name == e.optString("kind") } ?: ElementKind.BUTTON
            val steps = ProjectSerialization.stepsFromJsonArray(e.optJSONArray("steps") ?: JSONArray())
            val bgHex = parseHexColor(e.optString("backgroundColorHexStr"), 0xFF0891B2)
            val textHex = parseHexColor(e.optString("textColorHexStr"), 0xFFFFFFFF)
            val id = e.optString("id").ifBlank { "el_${UUID.randomUUID().toString().take(6)}" }
            CanvasElement(
                id = id,
                name = e.optString("name", "element_$i"),
                kind = kind,
                label = e.optString("label", "عنصر جديد"),
                xDp = e.optDouble("xDp", 16.0).toFloat().coerceIn(8f, 220f),
                yDp = e.optDouble("yDp", 24.0).toFloat().coerceIn(8f, 440f),
                widthDp = e.optDouble("widthDp", 146.0).toFloat().coerceIn(88f, 308f),
                heightDp = e.optDouble("heightDp", 58.0).toFloat().coerceIn(48f, 160f),
                backgroundColorHex = bgHex,
                textColorHex = textHex,
                cornerRadiusDp = 14f,
                ruleSpec = ElementRuleSpec(
                    purpose = e.optString("purpose"),
                    actionTarget = e.optString("actionTarget"),
                    connectedIds = e.optString("connectedIds"),
                    mustDo = e.optString("mustDo"),
                    mustNotDo = e.optString("mustNotDo")
                ),
                generatedLogic = steps,
                generatedLogicCode = e.optString("pseudoCode"),
                logicVerified = steps.isNotEmpty()
            )
        }

        return BuilderChatResult(
            reply = obj.optString("reply", "تم تحديث التطبيق."),
            changesSummary = obj.optString("changesSummary", ""),
            projectTitle = obj.optString("projectTitle").takeIf { it.isNotBlank() },
            replaceAllElements = obj.optBoolean("replaceAllElements", false),
            upsertStateVars = upsertVars,
            upsertElements = upsertElements
        )
    }

    private fun parseHexColor(hexStr: String, fallback: Long): Long {
        val clean = hexStr.trim().removePrefix("#")
        return try {
            when (clean.length) {
                6 -> ("FF$clean").toLong(16)
                8 -> clean.toLong(16)
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }
}
