package com.example.data

import com.example.model.ActionType
import com.example.model.AppProject
import com.example.model.AppStateVar
import com.example.model.CanvasElement
import com.example.model.ElementKind
import com.example.model.ElementRuleSpec
import com.example.model.GeneratedActionStep
import org.json.JSONArray
import org.json.JSONObject

object ProjectSerialization {

    fun projectToJson(project: AppProject, pretty: Boolean = false): String {
        val root = JSONObject().apply {
            put("id", project.id)
            put("title", project.title)
            put("description", project.description)
            put("canvasBgHex", project.canvasBgHex)
            put("createdAtMillis", project.createdAtMillis)
            put("updatedAtMillis", project.updatedAtMillis)
            put("stateVars", JSONArray().apply {
                project.stateVars.forEach { stateVar ->
                    put(JSONObject().apply {
                        put("key", stateVar.key)
                        put("initialValue", stateVar.initialValue)
                        put("description", stateVar.description)
                    })
                }
            })
            put("elements", JSONArray().apply {
                project.elements.forEach { element ->
                    put(elementToJson(element))
                }
            })
        }
        return if (pretty) root.toString(2) else root.toString()
    }

    fun projectFromJson(raw: String): AppProject? {
        return try {
            val root = JSONObject(raw)
            val stateVarsArray = root.optJSONArray("stateVars") ?: JSONArray()
            val stateVars = (0 until stateVarsArray.length()).map { i ->
                val obj = stateVarsArray.getJSONObject(i)
                AppStateVar(
                    key = obj.optString("key"),
                    initialValue = obj.optString("initialValue"),
                    description = obj.optString("description")
                )
            }
            val elementsArray = root.optJSONArray("elements") ?: JSONArray()
            val elements = (0 until elementsArray.length()).map { i ->
                elementFromJson(elementsArray.getJSONObject(i))
            }
            AppProject(
                id = root.optString("id", "proj_default"),
                title = root.optString("title", "مشروع جديد"),
                description = root.optString("description", ""),
                canvasBgHex = root.optLong("canvasBgHex", 0xFF0F172A),
                elements = elements,
                stateVars = stateVars,
                createdAtMillis = root.optLong("createdAtMillis", System.currentTimeMillis()),
                updatedAtMillis = root.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun elementToJson(element: CanvasElement): JSONObject = JSONObject().apply {
        put("id", element.id)
        put("name", element.name)
        put("kind", element.kind.name)
        put("label", element.label)
        put("xDp", element.xDp.toDouble())
        put("yDp", element.yDp.toDouble())
        put("widthDp", element.widthDp.toDouble())
        put("heightDp", element.heightDp.toDouble())
        put("backgroundColorHex", element.backgroundColorHex)
        put("textColorHex", element.textColorHex)
        put("borderColorHex", element.borderColorHex)
        put("borderWidthDp", element.borderWidthDp.toDouble())
        put("cornerRadiusDp", element.cornerRadiusDp.toDouble())
        put("customImageUri", element.customImageUri ?: "")
        put("audioUri", element.audioUri ?: "")
        put("audioName", element.audioName ?: "")
        put("audioVolume", element.audioVolume.toDouble())
        put("audioMuted", element.audioMuted)
        put("ruleSpec", JSONObject().apply {
            put("purpose", element.ruleSpec.purpose)
            put("actionTarget", element.ruleSpec.actionTarget)
            put("connectedIds", element.ruleSpec.connectedIds)
            put("mustDo", element.ruleSpec.mustDo)
            put("mustNotDo", element.ruleSpec.mustNotDo)
        })
        put("generatedLogic", stepsToJsonArray(element.generatedLogic))
        put("generatedLogicCode", element.generatedLogicCode)
        put("logicVerified", element.logicVerified)
    }

    private fun elementFromJson(obj: JSONObject): CanvasElement {
        val kindName = obj.optString("kind", ElementKind.BUTTON.name)
        val kind = ElementKind.entries.firstOrNull { it.name == kindName } ?: ElementKind.BUTTON
        val ruleObj = obj.optJSONObject("ruleSpec") ?: JSONObject()
        val logicArr = obj.optJSONArray("generatedLogic") ?: JSONArray()
        return CanvasElement(
            id = obj.optString("id"),
            name = obj.optString("name", "element"),
            kind = kind,
            label = obj.optString("label", "عنصر"),
            xDp = obj.optDouble("xDp", 24.0).toFloat(),
            yDp = obj.optDouble("yDp", 24.0).toFloat(),
            widthDp = obj.optDouble("widthDp", 140.0).toFloat(),
            heightDp = obj.optDouble("heightDp", 56.0).toFloat(),
            backgroundColorHex = obj.optLong("backgroundColorHex", 0xFF0891B2),
            textColorHex = obj.optLong("textColorHex", 0xFFFFFFFF),
            borderColorHex = obj.optLong("borderColorHex", 0xFF334155),
            borderWidthDp = obj.optDouble("borderWidthDp", 1.0).toFloat(),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", 14.0).toFloat(),
            customImageUri = obj.optString("customImageUri").takeIf { it.isNotBlank() },
            audioUri = obj.optString("audioUri").takeIf { it.isNotBlank() },
            audioName = obj.optString("audioName").takeIf { it.isNotBlank() },
            audioVolume = obj.optDouble("audioVolume", 0.85).toFloat().coerceIn(0f, 1f),
            audioMuted = obj.optBoolean("audioMuted", false),
            ruleSpec = ElementRuleSpec(
                purpose = ruleObj.optString("purpose"),
                actionTarget = ruleObj.optString("actionTarget"),
                connectedIds = ruleObj.optString("connectedIds"),
                mustDo = ruleObj.optString("mustDo"),
                mustNotDo = ruleObj.optString("mustNotDo")
            ),
            generatedLogic = stepsFromJsonArray(logicArr),
            generatedLogicCode = obj.optString("generatedLogicCode"),
            logicVerified = obj.optBoolean("logicVerified", false)
        )
    }

    fun stepsToJsonArray(steps: List<GeneratedActionStep>): JSONArray = JSONArray().apply {
        steps.forEach { step ->
            put(JSONObject().apply {
                put("actionType", step.actionType.name)
                put("targetKey", step.targetKey)
                put("value", step.value)
                put("guardCondition", step.guardCondition)
                put("humanSummary", step.humanSummary)
            })
        }
    }

    fun stepsFromJsonArray(array: JSONArray): List<GeneratedActionStep> {
        return (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val typeName = obj.optString("actionType", ActionType.SET_STATE.name)
            val actionType = ActionType.entries.firstOrNull { it.name == typeName } ?: ActionType.SET_STATE
            GeneratedActionStep(
                actionType = actionType,
                targetKey = obj.optString("targetKey"),
                value = obj.optString("value"),
                guardCondition = obj.optString("guardCondition"),
                humanSummary = obj.optString("humanSummary")
            )
        }
    }
}
