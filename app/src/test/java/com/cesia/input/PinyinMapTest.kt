package com.cesia.input

import com.cesia.input.engine.PinyinMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider

/**
 * PinyinMap 回归测试（2026-12-12 回归网第一批）。
 *
 * 考古背景：原实现按 Unicode 区间硬分字母（孙→"o"、珺→"p" 的假映射），
 * 导致用户造词登记的码全错、组词召不回（commit eb02ba4 的根因）。
 * 断言全部用 pinyin_dict.json 实测真值（孙=sun、珺=jun、绿=lv、多音字取首次读音）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PinyinMapTest {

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
    fun `假映射回归-孙珺真实读音`() {
        assertEquals("sun", PinyinMap.full('孙'))
        assertEquals("jun", PinyinMap.full('珺'))
        assertEquals("s", PinyinMap.firstLetter('孙'))
    }

    @Test
    fun `整串全拼与首字母`() {
        assertEquals("sunjun", PinyinMap.toFull("孙珺"))
        assertEquals("sj", PinyinMap.toFirstLetters("孙珺"))
        assertEquals("nihao", PinyinMap.toFull("你好"))
    }

    @Test
    fun `字母数字原样保留并小写化`() {
        assertEquals("suna1", PinyinMap.toFull("孙A1"))
        assertEquals("sa1", PinyinMap.toFirstLetters("孙A1"))
    }

    @Test
    fun `严格模式-任一汉字查不到整串返回空`() {
        // 鿿(U+9FFF) 不在词典内（已核对 pinyin_dict.json）
        assertEquals("", PinyinMap.toFull("孙\u9FFF"))
        assertEquals("", PinyinMap.toFirstLetters("孙\u9FFF"))
    }

    @Test
    fun `宽松模式-生僻字跳过不整串失败`() {
        assertEquals("sun", PinyinMap.toFullLoose("孙\u9FFF"))
        assertEquals("sh", PinyinMap.toFirstLettersLoose("孙\u9FFF好"))
    }

    @Test
    fun `多音字取首次读音-绿为lv`() {
        assertEquals("lv", PinyinMap.full('绿'))
    }

    @Test
    fun `合法拼音集合包含常用拼音与v归一写法`() {
        val all = PinyinMap.allPinyins()
        assertTrue("sun" in all)
        assertTrue("lv" in all)
        // 含 v 的拼音同时登记 u 写法容错（如 lv 同时登记 lu）
        assertTrue("lu" in all)
    }
}
