package com.cesia.input.utils

/**
 * 剪贴板已删条目的持久化编解码（2026-12-12 回归网第二批，从 CesiaInputMethod 抽出）。
 *
 * 存储格式与原实现一致：以 NUL(\u0000) 连接、空串表示空集。
 * 已删条目是剪贴板文本本身，故分隔符必须选文本不可能包含的字符（NUL）。
 */
object ClipboardDeletedCodec {

    private const val SEP = "\u0000"

    fun serialize(deleted: Set<String>): String = deleted.joinToString(SEP)

    fun parse(raw: String): MutableSet<String> =
        if (raw.isNotEmpty()) raw.split(SEP).toMutableSet() else mutableSetOf()
}
