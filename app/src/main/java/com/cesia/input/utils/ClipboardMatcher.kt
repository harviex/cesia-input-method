package com.cesia.input.utils

import com.cesia.input.engine.PinyinMap

/**
 * 剪贴板搜索匹配（2026-12-12 从 CesiaInputMethod 抽出以便单测，逻辑与原实现逐字一致）。
 *
 * 支持中文直接匹配、拼音首字母匹配、全拼匹配；拼音走宽松模式（生僻字跳过不影响整体匹配）。
 */
object ClipboardMatcher {

    fun matches(text: String, filter: String): Boolean {
        val f = filter.trim().lowercase()
        if (f.isEmpty()) return true
        // 1. 直接包含匹配（中文、英文、数字）
        if (text.contains(f, ignoreCase = true)) return true
        // 2. 拼音匹配：将文本转为拼音首字母和全拼进行匹配（宽松模式）
        val pinyinFirst = PinyinMap.toFirstLettersLoose(text)
        val pinyinFull = PinyinMap.toFullLoose(text)
        return pinyinFirst.contains(f, ignoreCase = true) || pinyinFull.contains(f, ignoreCase = true)
    }
}
