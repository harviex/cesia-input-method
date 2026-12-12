package com.cesia.input

import com.cesia.input.engine.PinyinMap
import com.cesia.input.utils.ClipboardMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider

/**
 * ClipboardMatcher 回归测试（2026-12-12 回归网第一批）。
 * 覆盖：中文直配、英文大小写、拼音首字母、全拼、空过滤、生僻字宽松跳过。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClipboardMatcherTest {

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        PinyinMap.preload(ctx)
        val deadline = System.currentTimeMillis() + 30_000
        while (!PinyinMap.isReady) {
            if (System.currentTimeMillis() > deadline) fail("PinyinMap preload 超时未就绪")
            Thread.sleep(50)
        }
    }

    @Test
    fun `中文直接匹配`() {
        assertTrue(ClipboardMatcher.matches("你好世界", "你好"))
        assertTrue(ClipboardMatcher.matches("你好世界", "世界"))
    }

    @Test
    fun `英文忽略大小写`() {
        assertTrue(ClipboardMatcher.matches("Hello123", "hello"))
    }

    @Test
    fun `拼音首字母匹配`() {
        assertTrue(ClipboardMatcher.matches("你好世界", "nh"))
        assertTrue(ClipboardMatcher.matches("你好世界", "nhsj"))
    }

    @Test
    fun `全拼匹配`() {
        assertTrue(ClipboardMatcher.matches("你好世界", "nihao"))
        assertTrue(ClipboardMatcher.matches("孙珺", "sunjun"))
    }

    @Test
    fun `空过滤恒真`() {
        assertTrue(ClipboardMatcher.matches("任意文本", ""))
        assertTrue(ClipboardMatcher.matches("任意文本", "  "))
    }

    @Test
    fun `生僻字宽松跳过`() {
        // 鿿(U+9FFF) 不在词典内：孙->s, 好->h, 跳过中间字仍可命中 "sh"
        assertTrue(ClipboardMatcher.matches("孙\u9FFF好", "sh"))
    }

    @Test
    fun `不匹配`() {
        assertFalse(ClipboardMatcher.matches("abc123", "xyz"))
        assertFalse(ClipboardMatcher.matches("你好", "zz"))
    }
}
