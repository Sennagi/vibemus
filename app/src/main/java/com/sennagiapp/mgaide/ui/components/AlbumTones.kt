package com.sennagiapp.mgaide.ui.components

import android.graphics.Bitmap
import android.util.LruCache

/**
 * 专辑封面 → 流光/渐变配色（**同一张专辑图必须得到同一组颜色**）。
 *
 * 为什么要多这一层：
 * 同一张专辑图在库里可能挂着多个链接（云端原图 / 下载缓存里的 cover.img / 不同尺寸变体），
 * 解码出来的位图尺寸、重采样后的像素分布都不一样。Palette 的种子是"取一个 swatch"这类
 * 阈值判定（vibrant 达不到 HSL 窗口就退回 dominant），输入像素略有差异就会在两个色系之间
 * 整块翻转 —— 表现就是同专辑的歌一半是暖肤色、一半是暗背景的冷色。
 *
 * 这里做两件事把结果钉死：
 * 1. **归一化**：先用固定尺寸（[CANONICAL_SIZE]）重采样再交给 Palette，抹掉"原图 512 /
 *    缩略图 300"这类尺寸差异导致的量化差异；
 * 2. **按图缓存**：用 8×8 灰度感知哈希（dHash）当 key 记住结果，同一张图（哪怕换了链接、
 *    换了分辨率、换了压缩）只算一次，后面的歌直接复用 —— 一致性是硬保证，而不是"希望两次
 *    取色碰巧一样"。
 *
 * 取色口径本身没动：仍是单种子 + 同色相邻近色（见 [neighborTones]）。
 */
internal object AlbumTones {

    /** 交给 Palette 之前的归一化边长（Palette 内部还会再缩到 ~112²，这里只为抹平差异） */
    private const val CANONICAL_SIZE = 128

    /** dHash 采样网格：宽 = 列数、高 = 行数（每行比较相邻像素 → 8×8 = 64 bit） */
    private const val D_HASH_W = 9
    private const val D_HASH_H = 8

    private const val CACHE_MAX = 48

    /** key = 感知哈希 / 归一化链接 + 主题明暗；value = 4 档邻近色（ARGB） */
    private val cache = LruCache<String, IntArray>(CACHE_MAX)

    /**
     * 取一张封面对应的 4 档邻近色。
     *
     * 调用方可在任意线程调用（重算走 CPU，缓存的读取是同步的）。
     *
     * @param sourceKey 封面来源链接（可选）。同一张专辑图在库里可能挂着多个尺寸变体的链接，
     *   去掉 query/协议后的"同一文件"链接也一并作为缓存 key，像素差异较大时仍能复用同一结果。
     * @return 顺序 [最亮, 次亮, 次暗, 最暗]
     */
    fun tonesFor(bitmap: Bitmap, isDark: Boolean, sourceKey: String? = null): IntArray {
        val canonical = canonicalize(bitmap)
        val suffix = if (isDark) "D" else "L"
        val keys = ArrayList<String>(2)
        signatureOf(canonical)?.let { keys.add("h:$it|$suffix") }
        normalizeSourceKey(sourceKey)?.let { keys.add("u:$it|$suffix") }
        if (keys.isEmpty()) return compute(canonical, isDark)
        for (key in keys) cache.get(key)?.let { return it }
        val tones = compute(canonical, isDark)
        for (key in keys) cache.put(key, tones)
        return tones
    }

    /**
     * 链接归一：去掉 query / fragment / 协议，让 `x.jpg?param=300y300` 与 `x.jpg` 落到同一个 key。
     * 本地缓存路径（`file:///…/<sha>/cover.img`）逐曲不同，归一后仍然互不干扰 —— 靠 dHash 兜。
     */
    private fun normalizeSourceKey(sourceKey: String?): String? {
        val trimmed = sourceKey?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return trimmed
            .substringBefore('?')
            .substringBefore('#')
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("file://")
            .removePrefix("content://")
            .removePrefix("//")
            .takeIf { it.isNotEmpty() }
    }

    /** 归一化：任何尺寸的封面都先重采样到固定边长，再交给 Palette */
    private fun canonicalize(source: Bitmap): Bitmap {
        if (source.width == CANONICAL_SIZE && source.height == CANONICAL_SIZE) return source
        return runCatching {
            Bitmap.createScaledBitmap(source, CANONICAL_SIZE, CANONICAL_SIZE, true)
        }.getOrDefault(source)
    }

    /**
     * 8×8 灰度 dHash：只描述"哪边更亮"的相对结构，
     * 对分辨率、JPEG 重压缩、轻微裁切都不敏感 —— 同一张专辑图的不同变体会落到同一个 key。
     * 采样失败（OOM 等）返回 null，这种情况不做缓存，只保证不崩。
     */
    private fun signatureOf(bitmap: Bitmap): String? {
        val small = runCatching {
            Bitmap.createScaledBitmap(bitmap, D_HASH_W, D_HASH_H, true)
        }.getOrNull() ?: return null
        val pixels = IntArray(D_HASH_W * D_HASH_H)
        runCatching { small.getPixels(pixels, 0, D_HASH_W, 0, 0, D_HASH_W, D_HASH_H) }
            .onFailure { return null }
        var hash = 0L
        for (y in 0 until D_HASH_H) {
            val row = y * D_HASH_W
            for (x in 0 until D_HASH_W - 1) {
                val left = luminance(pixels[row + x])
                val right = luminance(pixels[row + x + 1])
                hash = (hash shl 1) or if (left > right) 1L else 0L
            }
        }
        return java.lang.Long.toHexString(hash)
    }

    private fun luminance(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        // 整数近似（Rec.601），不必精确，只用于比较相邻亮度
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    private fun compute(bitmap: Bitmap, isDark: Boolean): IntArray {
        val palette = androidx.palette.graphics.Palette.from(bitmap).generate()
        val dominant = palette.getDominantColor(android.graphics.Color.GRAY)
        // 种子优先 vibrant（最能代表封面的饱和色），没有就退回 dominant
        val seed = palette.getVibrantColor(dominant)
        return neighborTones(seed, isDark)
    }

    /**
     * 由**单个**种子色派生 4 个邻近色（2026-10-26 用户口径：只取封面的一种颜色，
     * 其余取它的邻近色，深浅为主、不跨色相）。
     *
     * - 色相**原样保留**：绝不为了"配色丰富"把红推向橙、紫推向蓝；
     * - 只动明度（主）+ 小幅度饱和度（辅），四档由亮到暗，正好兼作纵向渐变的上下端；
     * - **亮端不白、暗端不黑**（2026-10-26 用户口径：浅色模式要有一档"更浅但不白"，
     *   深色模式要有一档"更深但不黑"）：最亮档浅色锁在 [0.90,0.95]（不是 0.99 一片白），
     *   最暗档深色锁在 [0.26,0.38]（不是 0.22 糊成黑）；
     * - 明度不再"先算再夹死"：偏移量直接收在带内，避免撞上限被压成同一个亮度；
     * - 灰阶封面（S≈0）保持低饱和，不硬拉成彩色。
     *
     * @return 顺序 [最亮, 次亮, 次暗, 最暗]；调用方用 [0]/[3] 作渐变上/下端
     */
    private fun neighborTones(seed: Int, isDark: Boolean): IntArray {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seed, hsv)
        val hue = hsv[0]
        // 饱和度跟着封面走、不设下限（灰封面就该是灰调）。
        // 浅色模式整体降饱和（×0.75）：底色渐变是不透明的，色太浓会显"艳"而不是"淡"
        //（2026-10-26 用户口径：浅色模式的流光再淡一点）；深色维持原口径。
        val baseS = (hsv[1] * if (isDark) 1.1f else 0.75f).coerceIn(0f, 1f)
        // 明度基准带：深色 [0.36,0.48]、浅色 [0.84,0.89]。四档偏移叠在带内，结果是：
        //   浅色 [0.90~0.95, 0.84~0.89, 0.77~0.82, 0.71~0.76] —— 亮端浅而不白
        //   深色 [0.45~0.57, 0.39~0.51, 0.32~0.44, 0.26~0.38] —— 暗端深而不黑
        val baseV = if (isDark) {
            0.36f + 0.12f * hsv[2]
        } else {
            0.84f + 0.05f * hsv[2]
        }
        // 同色相下的四档明暗；暗部略微提饱和，避免深色发灰发脏
        val dV = if (isDark) {
            floatArrayOf(0.09f, 0.03f, -0.04f, -0.10f)
        } else {
            floatArrayOf(0.06f, 0f, -0.07f, -0.13f)
        }
        val dS = floatArrayOf(-0.04f, 0.02f, 0.06f, 0.10f)
        // 兜底边界（正常不会撞到，只防极端种子明度把色阶压平）
        val vMin = if (isDark) 0.25f else 0.70f
        val vMax = if (isDark) 0.57f else 0.96f
        return IntArray(4) { i ->
            val tone = floatArrayOf(
                hue,
                (baseS + dS[i]).coerceIn(0f, 1f),
                (baseV + dV[i]).coerceIn(vMin, vMax),
            )
            android.graphics.Color.HSVToColor(tone)
        }
    }
}
