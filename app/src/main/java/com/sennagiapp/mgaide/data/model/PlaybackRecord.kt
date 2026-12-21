package com.sennagiapp.mgaide.data.model


data class PlaybackRecord(
    val item: MusicItem,
    val timestamp: Long,
    /**
     * 这条播放的真实收听时长（毫秒）。0 = 老数据没带（对端按天账本均分估算兜底）。
     *
     * 2026-10-29 修"同一份云端文件两端统计仍对不上"：原先同步的明细只有
     * 歌曲+时间戳，**不带时长**，对端拉下来只能用「当天总时长 ÷ 条数」估，
     * 估出来的值两端各算一遍、再加上各自本地独有的历史，次数与排名必然不同。
     * 带上真实时长后，两端并集得到的事件完全等价。
     */
    val msListened: Long = 0L,
    /**
     * 源设备上这条事件的 songKey（2026-10-29）：事件 id = sha1(ts|songKey)，
     * 拉取端若用自己反查/兜底出来的 item 重新算 songKey，同一次播放会得到不同 id ——
     * 实测手机 5093 条明细在平板只剩 5049 条候选（44 条同秒同歌被并掉），
     * 两端事件数永远差 20。带上源端指纹后两端 id 完全同口径。
     */
    val songKey: String? = null,
    /**
     * [msListened] 是否**精确值**（2026-11-01）：从载荷带 ms 的条目还原时为 true
     * （0 也是精确 0）；老载荷 / 没带时长时为 false，导入端按当天账本均分兜底。
     */
    val msKnown: Boolean = true,
    /**
     * 这条播放**采集时**所在设备的 id（2026-11-11）。
     *
     * 必须在明细里一起传：事件表里的 deviceId 只在本机有效，而同步是多设备并集，
     * 不带这个字段的话，A 的历史到了 B 就成了"未知设备"，设备榜没法算。
     * 规则是采集时写一次、之后永不改写（导入端只补空，不覆盖）。
     */
    val deviceId: String? = null
)
