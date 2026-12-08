package com.example.runtime

import com.example.model.ActionType
import com.example.model.AppProject
import com.example.model.CanvasElement
import com.example.model.GeneratedActionStep

data class RuntimeSnapshot(
    val state: Map<String, String>,
    val alertMessage: String? = null,
    val logs: List<String> = emptyList()
)

object MiniAppEngine {

    private val placeholderRegex = Regex("\\{([a-zA-Z0-9_]+)\\}")

    fun initialSnapshot(project: AppProject): RuntimeSnapshot {
        val initialMap = project.stateVars.associate { it.key to it.initialValue }
        return RuntimeSnapshot(
            state = initialMap,
            alertMessage = null,
            logs = listOf("تم تشغيل المعاينة الحية للتطبيق: ${project.title}")
        )
    }

    fun resolveLabel(rawLabel: String, state: Map<String, String>): String {
        return placeholderRegex.replace(rawLabel) { match ->
            val key = match.groupValues[1]
            state[key] ?: match.value
        }
    }

    fun executeElementTap(
        element: CanvasElement,
        project: AppProject,
        current: RuntimeSnapshot
    ): RuntimeSnapshot {
        if (element.generatedLogic.isEmpty()) {
            return current.copy(
                alertMessage = "العنصر «${element.label}» لا يملك منطق تشغيل بعد — اضغط «توليد المنطق» من لوحة الخصائص.",
                logs = (listOf("⚠ تفاعل مع ${element.name}: لا يوجد منطق مولد") + current.logs).take(25)
            )
        }

        val preTapState = current.state
        val mutableState = preTapState.toMutableMap()
        val newLogs = mutableListOf<String>()
        var alertMsg: String? = null
        var anyStepExecuted = false

        for (step in element.generatedLogic) {
            if (!evaluateGuard(step.guardCondition, preTapState)) {
                val guardMsg = if (element.ruleSpec.mustNotDo.isNotBlank()) {
                    "تنبيه القاعدة: ${element.ruleSpec.mustNotDo}"
                } else {
                    "لم يتحقق الشرط: ${step.guardCondition}"
                }
                alertMsg = guardMsg
                newLogs.add("🛡 تم المنع (${element.name}): $guardMsg")
                continue
            }

            anyStepExecuted = true
            when (step.actionType) {
                ActionType.INCREMENT_STATE -> {
                    val delta = step.value.toDoubleOrNull() ?: 1.0
                    val prev = mutableState[step.targetKey]?.toDoubleOrNull() ?: 0.0
                    val next = prev + delta
                    mutableState[step.targetKey] = formatNumber(next)
                    newLogs.add("➕ ${step.targetKey} = ${mutableState[step.targetKey]}")
                }
                ActionType.DECREMENT_STATE -> {
                    val delta = step.value.toDoubleOrNull() ?: 1.0
                    val prev = mutableState[step.targetKey]?.toDoubleOrNull() ?: 0.0
                    val next = prev - delta
                    mutableState[step.targetKey] = formatNumber(next)
                    newLogs.add("➖ ${step.targetKey} = ${mutableState[step.targetKey]}")
                }
                ActionType.SET_STATE -> {
                    val resolved = resolveLabel(step.value, mutableState)
                    mutableState[step.targetKey] = resolved
                    newLogs.add("✏ ${step.targetKey} = $resolved")
                }
                ActionType.TOGGLE_STATE -> {
                    val options = step.value.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                    val onVal = options.getOrNull(0) ?: "نعم"
                    val offVal = options.getOrNull(1) ?: "لا"
                    val currVal = mutableState[step.targetKey] ?: offVal
                    val nextVal = if (currVal == onVal) offVal else onVal
                    mutableState[step.targetKey] = nextVal
                    newLogs.add("🔁 ${step.targetKey} = $nextVal")
                }
                ActionType.RESET_STATE -> {
                    val defaultVal = step.value.ifBlank {
                        project.stateVars.firstOrNull { it.key == step.targetKey }?.initialValue ?: "0"
                    }
                    mutableState[step.targetKey] = defaultVal
                    newLogs.add("↺ إعادة ضبط ${step.targetKey} إلى $defaultVal")
                }
                ActionType.SHOW_ALERT -> {
                    val msg = resolveLabel(step.value, mutableState)
                    alertMsg = msg
                    newLogs.add("🔔 تنبيه: $msg")
                }
            }
        }

        if (!anyStepExecuted && alertMsg == null) {
            newLogs.add("ℹ تم الضغط على ${element.name} دون تغيير حالة")
        }

        return current.copy(
            state = mutableState,
            alertMessage = alertMsg,
            logs = (newLogs + current.logs).take(25)
        )
    }

    fun updateInputState(
        element: CanvasElement,
        inputText: String,
        current: RuntimeSnapshot
    ): RuntimeSnapshot {
        val targetKey = element.generatedLogic.firstOrNull()?.targetKey
            ?: element.name.removePrefix("input_").ifBlank { "input_text" }
        val updated = current.state.toMutableMap()
        updated[targetKey] = inputText
        return current.copy(
            state = updated,
            logs = (listOf("⌨ تحديث $targetKey = $inputText") + current.logs).take(25)
        )
    }

    private fun evaluateGuard(guard: String, state: Map<String, String>): Boolean {
        val trimmed = guard.trim()
        if (trimmed.isEmpty()) return true

        val operators = listOf("<=", ">=", "==", "!=", "<", ">")
        val op = operators.firstOrNull { trimmed.contains(it) } ?: return true
        val parts = trimmed.split(op, limit = 2)
        if (parts.size != 2) return true

        val key = parts[0].trim()
        val rhsRaw = parts[1].trim().trim('"', '\'')
        val lhsRaw = state[key]?.trim() ?: "0"

        val lhsNum = lhsRaw.toDoubleOrNull()
        val rhsNum = rhsRaw.toDoubleOrNull()

        return if (lhsNum != null && rhsNum != null) {
            when (op) {
                "<=" -> lhsNum <= rhsNum
                ">=" -> lhsNum >= rhsNum
                "==" -> lhsNum == rhsNum
                "!=" -> lhsNum != rhsNum
                "<" -> lhsNum < rhsNum
                ">" -> lhsNum > rhsNum
                else -> true
            }
        } else {
            when (op) {
                "==" -> lhsRaw == rhsRaw
                "!=" -> lhsRaw != rhsRaw
                else -> true
            }
        }
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }
}
