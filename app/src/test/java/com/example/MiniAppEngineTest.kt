package com.example

import com.example.data.ProjectFactory
import com.example.export.WebBundleExporter
import com.example.model.ActionType
import com.example.model.AppStateVar
import com.example.model.CanvasElement
import com.example.model.ElementKind
import com.example.model.ElementRuleSpec
import com.example.model.GeneratedActionStep
import com.example.runtime.MiniAppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniAppEngineTest {

    @Test
    fun `blank project starts completely empty`() {
        val blank = ProjectFactory.createBlankProject("تطبيق جديد")
        assertEquals("تطبيق جديد", blank.title)
        assertTrue(blank.elements.isEmpty())
        assertTrue(blank.stateVars.isEmpty())
    }

    @Test
    fun `runtime engine executes steps, guards, and toggle deterministically`() {
        val addBtn = CanvasElement(
            id = "el_add",
            name = "btn_add",
            kind = ElementKind.BUTTON,
            label = "إضافة",
            xDp = 16f,
            yDp = 16f,
            widthDp = 140f,
            heightDp = 56f,
            backgroundColorHex = 0xFF0891B2,
            ruleSpec = ElementRuleSpec(mustNotDo = "لا يتجاوز 2"),
            generatedLogic = listOf(
                GeneratedActionStep(
                    actionType = ActionType.INCREMENT_STATE,
                    targetKey = "score",
                    value = "1",
                    guardCondition = "score < 2"
                )
            )
        )
        val resetBtn = CanvasElement(
            id = "el_reset",
            name = "btn_reset",
            kind = ElementKind.BUTTON,
            label = "تصفير",
            xDp = 16f,
            yDp = 90f,
            widthDp = 140f,
            heightDp = 56f,
            backgroundColorHex = 0xFF475569,
            ruleSpec = ElementRuleSpec(mustNotDo = "لا يصفر إذا كان 0"),
            generatedLogic = listOf(
                GeneratedActionStep(
                    actionType = ActionType.RESET_STATE,
                    targetKey = "score",
                    value = "0",
                    guardCondition = "score > 0"
                ),
                GeneratedActionStep(
                    actionType = ActionType.SET_STATE,
                    targetKey = "status",
                    value = "تم التصفير",
                    guardCondition = "score > 0"
                )
            )
        )

        val project = ProjectFactory.createBlankProject("اختبار").copy(
            stateVars = listOf(AppStateVar("score", "0"), AppStateVar("status", "جاهز")),
            elements = listOf(addBtn, resetBtn)
        )

        var snapshot = MiniAppEngine.initialSnapshot(project)
        snapshot = MiniAppEngine.executeElementTap(resetBtn, project, snapshot)
        assertTrue(!snapshot.alertMessage.isNullOrBlank())

        snapshot = MiniAppEngine.executeElementTap(addBtn, project, snapshot)
        assertEquals("1", snapshot.state["score"])
        assertNull(snapshot.alertMessage)

        snapshot = MiniAppEngine.executeElementTap(resetBtn, project, snapshot)
        assertEquals("0", snapshot.state["score"])
        assertEquals("تم التصفير", snapshot.state["status"])
    }

    @Test
    fun `web exporter builds self contained html and vercel config`() {
        val project = ProjectFactory.createBlankProject("تطبيق الويب")
        val html = WebBundleExporter.buildSelfContainedIndexHtml(project)
        val vercel = WebBundleExporter.buildVercelConfigJson()

        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("تطبيق الويب"))
        assertTrue(vercel.contains("\"cleanUrls\""))
    }
}
