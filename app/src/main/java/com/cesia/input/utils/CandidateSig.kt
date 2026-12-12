package com.cesia.input.utils

/**
 * 候选栏刷新签名判定（2026-12-12 回归网第五批，从 CesiaInputMethod.updateCandidateBar 抽出）。
 *
 * 历史 bug（commit 247b7ec/5a04127/408a8b9 同源）：sig 短路"输入态未变则跳过重建"，
 * 但部分码进联想时输入态已被 earlyAssoc 清空 → 退出联想时 sig 与上次相同 → 候选栏残留上一词（卡死）。
 * 修复手段是"强制清栏 + 作废 sig（lastCandSig=-1）"。
 *
 * 本对象把签名计算与"是否强制重建"的判定收敛为纯函数，供单测锁定这些不变式，
 * 避免同类 bug 第 6 次复发。语义与原实现逐字一致。
 */
object CandidateSig {

    /** 计算签名。语义与原 updateCandidateBar 逐字一致（含各 hashCode 组合与 xor）。 */
    fun compute(
        composing: Boolean,
        pinyin: CharSequence,
        allCands: List<String>,
        t9SpellPrefix: CharSequence,
        isTraditional: Boolean,
        isPanelExpanded: Boolean,
        isAssociationMode: Boolean,
        associationCandidates: List<String>
    ): Int {
        return ((composing.hashCode() * 31 + pinyin.hashCode()) * 31 + allCands.hashCode()) xor
            ((t9SpellPrefix.hashCode() * 31 + isTraditional.hashCode() * 31
                + isPanelExpanded.hashCode() * 31 + isAssociationMode.hashCode() * 31
                + associationCandidates.hashCode()))
    }

    /**
     * 是否跳过重建（return=true 表示可安全 return）。
     * @param stuckInNews 调用方检测的"有输入却停在新闻首条态"残留信号。
     *   当 sig 未变且无残留时跳过；sig 未变但有残留时必须重建（清掉 newsMode）。
     */
    fun shouldSkip(sig: Int, lastSig: Int, stuckInNews: Boolean): Boolean {
        if (sig != lastSig) return false          // sig 变了 → 需要重建
        return !stuckInNews                        // sig 没变 → 只有"卡在新闻态"才强制重建
    }

    /** 作废签名的哨兵值（强制下次重建用）。原实现 lastCandSig=-1。 */
    const val INVALIDATE = -1
}
