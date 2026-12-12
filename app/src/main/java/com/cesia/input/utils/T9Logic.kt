package com.cesia.input.utils

/**
 * T9 纯逻辑（2026-12-12 回归网第二批，从 CesiaInputMethod 抽出，语义与原实现逐字一致）。
 *
 * - digitsOnly：数字队列的纯数字视图（去掉 ' 分隔符）
 * - pinyinToDigits：拼音字母 → T9 数字码；空格/'/· 跳过，其余不可映射字符整串返回空
 *   （半截错码宁可不要，与 PinyinMap.toFull 同原则）
 * - spellCursor：候选音区游标 = 已组词数字位数 + 已选字母数，钳制在 [0, 纯数字长度] 内
 */
object T9Logic {

    private val LETTER_TO_DIGIT: Map<Char, Char> = buildMap {
        val table = mapOf(
            2 to "abc", 3 to "def", 4 to "ghi", 5 to "jkl",
            6 to "mno", 7 to "pqrs", 8 to "tuv", 9 to "wxyz"
        )
        for ((digit, letters) in table) {
            for (ch in letters) put(ch, '0' + digit)
        }
    }

    /** 取数字队列的纯数字视图（去掉 ' 分隔符），供选音/数字映射使用 */
    fun digitsOnly(queue: CharSequence): String = queue.filter { it != '\'' }.toString()

    /** 拼音 → T9 数字码；含不可映射字符时整串返回空串。 */
    fun pinyinToDigits(py: String): String {
        val sb = StringBuilder()
        for (ch in py.lowercase()) {
            if (ch == ' ' || ch == '\'' || ch == '·') continue
            val digit = LETTER_TO_DIGIT[ch] ?: return ""
            sb.append(digit)
        }
        return sb.toString()
    }

    /** 已组词文本的真实读音对应的数字码长度（读音为空/不可映射时为 0）。 */
    fun composedDigitLength(composedPinyin: String): Int {
        if (composedPinyin.isEmpty()) return 0
        return pinyinToDigits(composedPinyin).length
    }

    /** 选音游标：已组词数字位数 + 当前音节已选字母数，钳制到 [0, digitsOnlyLen]。 */
    fun spellCursor(composedDigitLen: Int, spellPrefixLen: Int, digitsOnlyLen: Int): Int =
        (composedDigitLen + spellPrefixLen).coerceIn(0, digitsOnlyLen)
}
