package com.example.export

import com.example.data.MediaStorageHelper
import com.example.model.AppProject
import com.example.model.GeneratedActionStep

object WebBundleExporter {

    fun buildSelfContainedIndexHtml(project: AppProject): String {
        val initialStateJson = buildString {
            append('{')
            project.stateVars.forEachIndexed { idx, sv ->
                if (idx > 0) append(',')
                append(jsonString(sv.key))
                append(':')
                append(jsonString(sv.initialValue))
            }
            append('}')
        }

        val elementsJson = buildString {
            append('[')
            project.elements.forEachIndexed { idx, el ->
                if (idx > 0) append(',')
                val imgData = MediaStorageHelper.fileToBase64DataUri(el.customImageUri, "image/jpeg")
                val audioData = MediaStorageHelper.fileToBase64DataUri(el.audioUri, "audio/mpeg")
                append('{')
                append("\"id\":").append(jsonString(el.id)).append(',')
                append("\"name\":").append(jsonString(el.name)).append(',')
                append("\"kind\":").append(jsonString(el.kind.name)).append(',')
                append("\"label\":").append(jsonString(el.label)).append(',')
                append("\"x\":").append(el.xDp).append(',')
                append("\"y\":").append(el.yDp).append(',')
                append("\"w\":").append(el.widthDp).append(',')
                append("\"h\":").append(el.heightDp).append(',')
                append("\"bg\":").append(jsonString(argbToCssHex(el.backgroundColorHex))).append(',')
                append("\"fg\":").append(jsonString(argbToCssHex(el.textColorHex))).append(',')
                append("\"borderColor\":").append(jsonString(argbToCssHex(el.borderColorHex))).append(',')
                append("\"borderWidth\":").append(el.borderWidthDp).append(',')
                append("\"radius\":").append(el.cornerRadiusDp).append(',')
                append("\"imageData\":").append(jsonString(imgData ?: "")).append(',')
                append("\"audioData\":").append(jsonString(audioData ?: "")).append(',')
                append("\"audioVolume\":").append(el.audioVolume).append(',')
                append("\"audioMuted\":").append(el.audioMuted).append(',')
                append("\"mustNotDo\":").append(jsonString(el.ruleSpec.mustNotDo)).append(',')
                append("\"steps\":").append(stepsToJson(el.generatedLogic))
                append('}')
            }
            append(']')
        }

        val escapedTitle = escapeHtml(project.title)
        val canvasBgCss = argbToCssHex(project.canvasBgHex)
        val appConfigJson = buildString {
            append('{')
            append("\"title\":").append(jsonString(project.title)).append(',')
            append("\"canvasBg\":").append(jsonString(canvasBgCss)).append(',')
            append("\"initialState\":").append(initialStateJson).append(',')
            append("\"elements\":").append(elementsJson)
            append('}')
        }

        return """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <title>$escapedTitle — Builder 2D</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      font-family: system-ui, -apple-system, 'Segoe UI', Tahoma, sans-serif;
      background: #070B14;
      color: #F8FAFC;
      min-height: 100dvh;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 16px;
    }
    .app-shell {
      width: 100%;
      max-width: 420px;
      display: flex;
      flex-direction: column;
      gap: 12px;
      align-items: center;
    }
    .topbar {
      width: 100%;
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 10px 14px;
      background: #111827;
      border: 1px solid #263147;
      border-radius: 14px;
    }
    .topbar h1 { font-size: 15px; font-weight: 700; }
    .topbar button {
      background: #1E293B;
      color: #22D3EE;
      border: 1px solid #334155;
      border-radius: 8px;
      padding: 6px 10px;
      font-size: 12px;
      cursor: pointer;
    }
    .alert-bar {
      width: 100%;
      background: #78350F;
      color: #FEF3C7;
      border: 1px solid #F59E0B;
      border-radius: 12px;
      padding: 10px 12px;
      font-size: 13px;
      display: none;
    }
    .stage-wrap {
      width: 100%;
      display: flex;
      justify-content: center;
    }
    .stage {
      position: relative;
      width: 340px;
      height: 460px;
      background: $canvasBgCss;
      border: 1.5px solid #2A3447;
      border-radius: 22px;
      overflow: hidden;
      box-shadow: 0 24px 60px rgba(0,0,0,0.55);
      transform-origin: top center;
      direction: ltr;
    }
    .el {
      position: absolute;
      display: flex;
      align-items: center;
      justify-content: center;
      text-align: center;
      padding: 8px 10px;
      user-select: none;
      direction: rtl;
      overflow: hidden;
      transition: transform 0.08s ease;
    }
    .el.interactive { cursor: pointer; }
    .el.interactive:active { transform: scale(0.97); }
    .el-img-btn {
      flex-direction: column;
      gap: 6px;
      padding: 6px;
    }
    .el-img-btn img {
      width: 100%;
      flex: 1;
      min-height: 0;
      object-fit: cover;
      border-radius: 10px;
    }
    .el-bg-img {
      position: absolute;
      inset: 0;
      width: 100%;
      height: 100%;
      object-fit: cover;
      z-index: 0;
    }
    .el-bg-overlay {
      position: absolute;
      inset: 0;
      background: rgba(0,0,0,0.32);
      z-index: 1;
    }
    .el-label {
      position: relative;
      z-index: 2;
      font-weight: 600;
      font-size: 13px;
      line-height: 1.35;
      white-space: pre-wrap;
      word-break: break-word;
    }
    .el input {
      width: 100%;
      height: 100%;
      background: transparent;
      border: none;
      outline: none;
      color: inherit;
      font: inherit;
      padding: 4px 8px;
      direction: rtl;
    }
  </style>
</head>
<body>
  <div class="app-shell">
    <div class="topbar">
      <h1>$escapedTitle</h1>
      <button id="resetBtn" type="button">إعادة ضبط</button>
    </div>
    <div id="alertBar" class="alert-bar"></div>
    <div class="stage-wrap">
      <div id="stage" class="stage"></div>
    </div>
  </div>
  <script>
    const APP_CONFIG = $appConfigJson;
    let state = { ...APP_CONFIG.initialState };
    const audioCache = {};

    function resolveText(tpl) {
      return String(tpl || '').replace(/\{([a-zA-Z0-9_]+)\}/g, (_, k) => (k in state ? state[k] : '{' + k + '}'));
    }

    function evalGuard(guard, snapshot) {
      const g = String(guard || '').trim();
      if (!g) return true;
      const ops = ['<=', '>=', '==', '!=', '<', '>'];
      const op = ops.find(o => g.includes(o));
      if (!op) return true;
      const [lhsKey, rhsRaw] = g.split(op, 2).map(s => s.trim().replace(/^["']|["']$/g, ''));
      const lhsVal = snapshot[lhsKey] ?? '0';
      const lNum = Number(lhsVal), rNum = Number(rhsRaw);
      if (!Number.isNaN(lNum) && !Number.isNaN(rNum) && lhsVal !== '' && rhsRaw !== '') {
        if (op === '<=') return lNum <= rNum;
        if (op === '>=') return lNum >= rNum;
        if (op === '==') return lNum === rNum;
        if (op === '!=') return lNum !== rNum;
        if (op === '<') return lNum < rNum;
        if (op === '>') return lNum > rNum;
      }
      if (op === '==') return String(lhsVal) === rhsRaw;
      if (op === '!=') return String(lhsVal) !== rhsRaw;
      return true;
    }

    function playSound(el) {
      if (el.audioMuted || !el.audioData) return;
      try {
        if (!audioCache[el.id]) {
          audioCache[el.id] = new Audio(el.audioData);
        }
        const a = audioCache[el.id];
        a.volume = Math.max(0, Math.min(1, el.audioVolume ?? 0.85));
        a.currentTime = 0;
        a.play().catch(() => {});
      } catch (_) {}
    }

    function showAlert(msg) {
      const bar = document.getElementById('alertBar');
      if (!msg) { bar.style.display = 'none'; return; }
      bar.textContent = msg;
      bar.style.display = 'block';
    }

    function handleTap(el) {
      playSound(el);
      const preState = { ...state };
      const steps = el.steps || [];
      let blockedMsg = '';
      for (const step of steps) {
        if (!evalGuard(step.guardCondition, preState)) {
          blockedMsg = el.mustNotDo ? ('تنبيه: ' + el.mustNotDo) : ('شرط غير محقق: ' + step.guardCondition);
          continue;
        }
        const key = step.targetKey;
        const val = step.value || '';
        if (step.actionType === 'INCREMENT_STATE') {
          const next = (Number(state[key] || 0) || 0) + (Number(val) || 1);
          state[key] = Number.isInteger(next) ? String(next) : next.toFixed(2);
        } else if (step.actionType === 'DECREMENT_STATE') {
          const next = (Number(state[key] || 0) || 0) - (Number(val) || 1);
          state[key] = Number.isInteger(next) ? String(next) : next.toFixed(2);
        } else if (step.actionType === 'SET_STATE') {
          state[key] = resolveText(val);
        } else if (step.actionType === 'TOGGLE_STATE') {
          const opts = val.split('|').map(s => s.trim()).filter(Boolean);
          const onVal = opts[0] || 'نعم', offVal = opts[1] || 'لا';
          state[key] = state[key] === onVal ? offVal : onVal;
        } else if (step.actionType === 'RESET_STATE') {
          state[key] = val || APP_CONFIG.initialState[key] || '0';
        } else if (step.actionType === 'SHOW_ALERT') {
          showAlert(resolveText(val));
        }
      }
      if (blockedMsg) showAlert(blockedMsg); else if (!steps.some(s => s.actionType === 'SHOW_ALERT')) showAlert('');
      render();
    }

    function render() {
      const stage = document.getElementById('stage');
      stage.innerHTML = '';
      for (const el of APP_CONFIG.elements) {
        const node = document.createElement('div');
        const interactive = !['STATUS_CARD', 'TEXT_LABEL', 'INPUT_BOX'].includes(el.kind);
        node.className = 'el' + (interactive ? ' interactive' : '') + (el.kind === 'IMAGE_BUTTON' ? ' el-img-btn' : '');
        node.style.left = el.x + 'px';
        node.style.top = el.y + 'px';
        node.style.width = el.w + 'px';
        node.style.height = el.h + 'px';
        node.style.background = el.bg;
        node.style.color = el.fg;
        node.style.border = el.borderWidth + 'px solid ' + el.borderColor;
        node.style.borderRadius = el.radius + 'px';

        if (el.kind === 'INPUT_BOX') {
          const inp = document.createElement('input');
          const targetKey = (el.steps && el.steps[0] && el.steps[0].targetKey) || el.name;
          inp.placeholder = el.label;
          inp.value = state[targetKey] || '';
          inp.oninput = (e) => { state[targetKey] = e.target.value; };
          node.appendChild(inp);
        } else if (el.kind === 'IMAGE_BUTTON') {
          if (el.imageData) {
            const img = document.createElement('img');
            img.src = el.imageData;
            node.appendChild(img);
          }
          const span = document.createElement('span');
          span.className = 'el-label';
          span.textContent = resolveText(el.label);
          node.appendChild(span);
        } else {
          if (el.imageData) {
            const img = document.createElement('img');
            img.src = el.imageData;
            img.className = 'el-bg-img';
            node.appendChild(img);
            const ov = document.createElement('div');
            ov.className = 'el-bg-overlay';
            node.appendChild(ov);
          }
          const span = document.createElement('span');
          span.className = 'el-label';
          span.textContent = resolveText(el.label);
          node.appendChild(span);
        }

        if (interactive) node.onclick = () => handleTap(el);
        stage.appendChild(node);
      }
    }

    document.getElementById('resetBtn').onclick = () => {
      state = { ...APP_CONFIG.initialState };
      showAlert('');
      render();
    };
    render();
  </script>
</body>
</html>
        """.trimIndent()
    }

    fun buildVercelConfigJson(): String = """
        {
          "version": 2,
          "cleanUrls": true,
          "trailingSlash": false
        }
    """.trimIndent()

    private fun stepsToJson(steps: List<GeneratedActionStep>): String = buildString {
        append('[')
        steps.forEachIndexed { idx, step ->
            if (idx > 0) append(',')
            append('{')
            append("\"actionType\":").append(jsonString(step.actionType.name)).append(',')
            append("\"targetKey\":").append(jsonString(step.targetKey)).append(',')
            append("\"value\":").append(jsonString(step.value)).append(',')
            append("\"guardCondition\":").append(jsonString(step.guardCondition)).append(',')
            append("\"humanSummary\":").append(jsonString(step.humanSummary))
            append('}')
        }
        append(']')
    }

    private fun jsonString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '<' -> append("\\u003C")
                '>' -> append("\\u003E")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private fun argbToCssHex(argb: Long): String {
        val rgb = argb and 0xFFFFFFL
        return String.format("#%06X", rgb)
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
