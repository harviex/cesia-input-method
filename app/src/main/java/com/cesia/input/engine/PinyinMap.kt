package com.cesia.input.engine

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * 汉字 → 拼音映射表（真实读音）。
 *
 * 背景：原先 CesiaInputMethod.getPinyinFirstLetter() 是按 Unicode 区间每 256 码位硬分一个
 * 字母的**假映射**（孙 0x5B59 → "o"、珺 0x73FA → "p"），与真实读音完全无关；
 * getPinyinFull() 更是直接 return getPinyinFirstLetter()。
 * 导致 addUserPhrase() 登记的全拼码/简拼码全是错的 —— 组词「孙珺」后用 786586(sunjun)
 * 或 sj 都召不回。
 *
 * 本类改用 assets/pinyin_dict.json（格式 {"sun":"孙损笋…", "jun":"军君珺…"}，覆盖 16472 字）
 * 反建 字→拼音 索引，提供真实全拼与首字母。
 *
 * 加载策略：后台线程一次性加载（约 55KB JSON），未就绪时返回空串而非错误值 —— 宁可暂时
 * 匹配不到，也不能登记错误的码污染用户词库。
 */
object PinyinMap {

    private const val TAG = "PinyinMap"

    /** 汉字 → 全拼（如 孙→sun）。多音字取 json 中首次出现的读音。 */
    @Volatile
    private var charToPinyin: Map<Char, String> = emptyMap()

    @Volatile
    private var loaded = false

    @Volatile
    private var loading = false

    /** 全部合法拼音集合（无声调，ü 归一为 v），用于 T9 数字段「合法拼音」静态查表。
     *  避免每键枚举候选时反复开 Rime 会话验证，根除长数字串卡顿。 */
    @Volatile
    private var allPinyins: Set<String> = emptySet()

    fun allPinyins(): Set<String> = allPinyins

    val isReady: Boolean get() = loaded

    /** 读取词典 JSON：优先 AssetManager（生产），失败回退 classpath（JVM 单测环境，与 OpenCCConverter 同策略）。 */
    private fun readDictJson(context: Context): String {
        return try {
            context.assets.open("pinyin_dict.json").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            PinyinMap::class.java.classLoader?.getResourceAsStream("pinyin_dict.json")
                ?.bufferedReader()?.use { it.readText() }
                ?: throw e
        }
    }

    /**
     * 同步加载（解析+安装一步到位）。供单元测试与需要确定就绪的调用方使用；
     * 生产路径仍走 preload 的后台线程，两者共用同一份解析逻辑（parseAndInstall），
     * 避免测试替身与生产行为漂移（2026-12-12 回归网第一批）。
     */
    fun loadBlocking(context: Context): Boolean {
        if (loaded) return true
        synchronized(this) {
            if (loaded) return true
            loading = true
        }
        return try {
            val t0 = System.currentTimeMillis()
            val json = readDictJson(context)
            parseAndInstall(json, t0)
            loaded
        } catch (e: Throwable) {
            Log.e(TAG, "拼音表同步加载失败: ${e.message}")
            false
        } finally {
            loading = false
        }
    }

    /** 解析词典 JSON 并安装到内存（首次读音优先 + 合法拼音集 v 归一）。 */
    private fun parseAndInstall(json: String, t0: Long) {
        val obj = JSONObject(json)
        // 预估容量，避免反复扩容
        val map = HashMap<Char, String>(20000)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val py = keys.next()
            val chars = obj.optString(py)
            for (c in chars) {
                // 首次出现的读音优先（json 中常用读音在前）
                if (!map.containsKey(c)) map[c] = py
            }
        }
        charToPinyin = map
        loaded = true
        // 构建全拼音集合（无声调，ü→v 归一），供 T9 段「合法拼音」静态查表。
        // json 中 ü 存储形式可能是 v 或 u，统一归一为 v 后入库，避免查表漏匹配。
        val pySet = HashSet<String>(400)
        for (py in map.values) {
            val norm = py.lowercase().replace('ü', 'v').replace("u:", "v")
            pySet.add(norm)
            // 同时容纳两种写法：若原拼含 v（ü），也登记其 u 写法，容错
            if ('v' in norm) pySet.add(norm.replace('v', 'u'))
        }
        allPinyins = pySet
        Log.i(TAG, "拼音表加载完成: ${map.size} 字, 合法拼音 ${pySet.size} 个, 耗时 ${System.currentTimeMillis() - t0}ms")
    }

    /** 后台加载（幂等）。应用/IME 启动时调用一次。 */
    fun preload(context: Context) {
        synchronized(this) {
            if (loaded || loading) return
            loading = true
        }
        Thread {
            try {
                val t0 = System.currentTimeMillis()
                val json = readDictJson(context)
                parseAndInstall(json, t0)
            } catch (e: Throwable) {
                Log.e(TAG, "拼音表加载失败: ${e.message}")
            } finally {
                loading = false
            }
        }.apply {
            priority = Thread.MIN_PRIORITY
            isDaemon = true
        }.start()
    }

    /** 单字全拼；未知字返回空串 */
    fun full(c: Char): String = charToPinyin[c] ?: ""

    /** 单字拼音首字母；未知字返回空串 */
    fun firstLetter(c: Char): String = charToPinyin[c]?.take(1) ?: ""

    /**
     * 整串转全拼（孙珺 → sunjun）。
     * 字母/数字原样保留（小写）；汉字查表；**任一汉字查不到即返回空串**
     * —— 半截拼音反推出的数字码是错码，宁可不登记。
     */
    fun toFull(text: String): String {
        if (!loaded) return ""
        val sb = StringBuilder(text.length * 3)
        for (c in text) {
            when {
                c in 'a'..'z' || c in '0'..'9' -> sb.append(c)
                c in 'A'..'Z' -> sb.append(c.lowercaseChar())
                c.code in 0x4E00..0x9FFF -> {
                    val py = charToPinyin[c] ?: return ""
                    sb.append(py)
                }
                // 其它字符（标点等）跳过
            }
        }
        return sb.toString()
    }

    /**
     * 整串转拼音首字母（孙珺 → sj）。
     * 规则同 toFull：任一汉字查不到即返回空串。
     */
    fun toFirstLetters(text: String): String {
        if (!loaded) return ""
        val sb = StringBuilder(text.length)
        for (c in text) {
            when {
                c in 'a'..'z' || c in '0'..'9' -> sb.append(c)
                c in 'A'..'Z' -> sb.append(c.lowercaseChar())
                c.code in 0x4E00..0x9FFF -> {
                    val py = charToPinyin[c] ?: return ""
                    sb.append(py[0])
                }
            }
        }
        return sb.toString()
    }

    /**
     * 宽松版首字母（用于剪贴板搜索等模糊匹配场景）：
     * 查不到的字跳过而不是整串失败。
     */
    fun toFirstLettersLoose(text: String): String {
        if (!loaded) return ""
        val sb = StringBuilder(text.length)
        for (c in text) {
            when {
                c in 'a'..'z' || c in '0'..'9' -> sb.append(c)
                c in 'A'..'Z' -> sb.append(c.lowercaseChar())
                else -> charToPinyin[c]?.let { sb.append(it[0]) }
            }
        }
        return sb.toString()
    }

    /** 宽松版全拼（用于剪贴板搜索） */
    fun toFullLoose(text: String): String {
        if (!loaded) return ""
        val sb = StringBuilder(text.length * 3)
        for (c in text) {
            when {
                c in 'a'..'z' || c in '0'..'9' -> sb.append(c)
                c in 'A'..'Z' -> sb.append(c.lowercaseChar())
                else -> charToPinyin[c]?.let { sb.append(it) }
            }
        }
        return sb.toString()
    }
}
