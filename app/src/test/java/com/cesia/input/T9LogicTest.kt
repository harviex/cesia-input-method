package com.cesia.input

import com.cesia.input.utils.T9Logic
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * T9Logic 回归测试（2026-12-12 第二批）。
 * golden 值来自历史实测：786586 = sunjun 的 T9 码（commit eb02ba4 修复组词召回时的关键码）。
 */
class T9LogicTest {

    @Test
    fun `digitsOnly 去分隔符`() {
        assertEquals("542624", T9Logic.digitsOnly("542'624"))
        assertEquals("", T9Logic.digitsOnly(""))
        assertEquals("", T9Logic.digitsOnly("'''"))
        assertEquals("97", T9Logic.digitsOnly("97"))
    }

    @Test
    fun `pinyinToDigits 历史 golden 码`() {
        assertEquals("786586", T9Logic.pinyinToDigits("sunjun"))
        assertEquals("64426", T9Logic.pinyinToDigits("nihao"))
    }

    @Test
    fun `pinyinToDigits 大小写与跳过字符`() {
        assertEquals("786", T9Logic.pinyinToDigits("SUN"))
        assertEquals("76", T9Logic.pinyinToDigits("s n"))
        assertEquals("76", T9Logic.pinyinToDigits("s'n"))
        assertEquals("76", T9Logic.pinyinToDigits("s·n"))
    }

    @Test
    fun `pinyinToDigits 不可映射整串返空`() {
        assertEquals("", T9Logic.pinyinToDigits("a1"))
        assertEquals("", T9Logic.pinyinToDigits("lü"))
        assertEquals("58", T9Logic.pinyinToDigits("lv"))
    }

    @Test
    fun `composedDigitLength`() {
        assertEquals(0, T9Logic.composedDigitLength(""))
        assertEquals(6, T9Logic.composedDigitLength("sunjun"))
        assertEquals(0, T9Logic.composedDigitLength("a1"))
    }

    @Test
    fun `spellCursor 钳制`() {
        assertEquals(0, T9Logic.spellCursor(0, 0, 10))
        assertEquals(5, T9Logic.spellCursor(3, 2, 10))
        assertEquals(10, T9Logic.spellCursor(9, 5, 10))
        assertEquals(0, T9Logic.spellCursor(0, 0, 0))
    }
}
