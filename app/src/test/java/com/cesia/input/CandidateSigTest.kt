package com.cesia.input

import com.cesia.input.utils.CandidateSig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CandidateSig 回归测试（2026-12-12 第五批）。
 * 锁定历史残留卡死 bug（247b7ec/5a04127/408a8b9）的不变式：
 * 输入态变化 → 签名变化；联想态进出 → 签名不同；sig 未变但卡在新闻态 → 必须重建。
 */
class CandidateSigTest {

    private fun sig(
        composing: Boolean = false,
        pinyin: String = "",
        cands: List<String> = emptyList(),
        spellPrefix: String = "",
        traditional: Boolean = false,
        panel: Boolean = false,
        assoc: Boolean = false,
        assocCands: List<String> = emptyList()
    ) = CandidateSig.compute(composing, pinyin, cands, spellPrefix, traditional, panel, assoc, assocCands)

    @Test
    fun `签名确定性-相同输入相同签名`() {
        assertEquals(sig(composing = true, pinyin = "ni", cands = listOf("你", "尼")),
            sig(composing = true, pinyin = "ni", cands = listOf("你", "尼")))
    }

    @Test
    fun `各输入态变化都改变签名`() {
        val base = sig()
        assertNotEquals(base, sig(composing = true))
        assertNotEquals(base, sig(pinyin = "ni"))
        assertNotEquals(base, sig(cands = listOf("你")))
        assertNotEquals(base, sig(spellPrefix = "ws"))
        assertNotEquals(base, sig(traditional = true))
        assertNotEquals(base, sig(panel = true))
        assertNotEquals(base, sig(assoc = true))
        assertNotEquals(base, sig(assocCands = listOf("你好")))
    }

    @Test
    fun `联想进出改变签名-残留卡死根因回归`() {
        // 部分码进联想时输入态被清空：普通态(pinyin空) 与 联想态(isAssociationMode=true) 必须不同签名，
        // 否则退出联想时 sig 相同短路 → 候选栏残留（247b7ec 根因）
        val normal = sig(pinyin = "", assoc = false)
        val assoc = sig(pinyin = "", assoc = true)
        assertNotEquals("联想态与普通态签名必须不同", normal, assoc)
    }

    @Test
    fun `shouldSkip-sig变化必须重建`() {
        assertFalse(CandidateSig.shouldSkip(sig = 100, lastSig = 99, stuckInNews = false))
        assertFalse(CandidateSig.shouldSkip(sig = 100, lastSig = 99, stuckInNews = true))
    }

    @Test
    fun `shouldSkip-sig未变且无残留可跳过`() {
        assertTrue(CandidateSig.shouldSkip(sig = 100, lastSig = 100, stuckInNews = false))
    }

    @Test
    fun `shouldSkip-sig未变但卡新闻态必须重建`() {
        // 408a8b9：新闻态残留干扰选词——即使 sig 相同也必须重建清掉 newsMode
        assertFalse(CandidateSig.shouldSkip(sig = 100, lastSig = 100, stuckInNews = true))
    }

    @Test
    fun `作废哨兵`() {
        assertEquals(-1, CandidateSig.INVALIDATE)
        // 作废后任何真实签名都不等于哨兵概率极低（int 空间），下次必重建
        assertNotEquals(CandidateSig.INVALIDATE, sig())
    }
}
