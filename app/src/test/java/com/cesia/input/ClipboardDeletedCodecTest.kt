package com.cesia.input

import com.cesia.input.utils.ClipboardDeletedCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ClipboardDeletedCodec 回归测试（2026-12-12 第二批）。
 * 存储格式为 NUL 连接、空串表示空集，与生产 SharedPreferences 存量数据兼容。
 */
class ClipboardDeletedCodecTest {

    @Test
    fun `往返一致`() {
        val original = mutableSetOf("第一条剪贴板", "second", "12345")
        assertEquals(original, ClipboardDeletedCodec.parse(ClipboardDeletedCodec.serialize(original)))
    }

    @Test
    fun `空集序列化为空串`() {
        assertEquals("", ClipboardDeletedCodec.serialize(emptySet()))
        assertTrue(ClipboardDeletedCodec.parse("").isEmpty())
    }

    @Test
    fun `单条与分隔解析`() {
        assertEquals("only", ClipboardDeletedCodec.serialize(setOf("only")))
        assertEquals(setOf("a", "b"), ClipboardDeletedCodec.parse("a\u0000b"))
    }

    @Test
    fun `含空格文本不被误拆`() {
        val original = mutableSetOf("hello world", "a b  c")
        assertEquals(original, ClipboardDeletedCodec.parse(ClipboardDeletedCodec.serialize(original)))
    }
}
