package com.sennagiapp.mgaide.data.netease

/**
 * 网易云评论表情映射：`"[大笑]" -> "https://s1.music.126.net/style/web2/emt/emoji_86.png"`。
 *
 * 网易云评论正文里的表情是纯文本 `[名称]` 码（接口不回任何图片信息，与 B 站
 * `content.emote` 不同）。名称 → 图片的对应关系来自网易云网页端表情面板
 * （Binaryify/NeteaseCloudMusicApi issue #1261 爬取的 web 端数据，2026-12-06 取用），
 * 资源路径 `s1.music.126.net/style/web2/emt/emoji_{N}.png`，http 统一升 https。
 *
 * 未收录的码保持原文显示（[splitByEmotes] 查不到就当普通文本，不会出现破图）。
 */
val NeteaseEmotes: Map<String, String> = mapOf(
    "大笑" to "emoji_86",
    "可爱" to "emoji_85",
    "憨笑" to "emoji_359",
    "色" to "emoji_95",
    "亲亲" to "emoji_363",
    "惊恐" to "emoji_96",
    "流泪" to "emoji_356",
    "亲" to "emoji_362",
    "呆" to "emoji_352",
    "哀伤" to "emoji_342",
    "呲牙" to "emoji_343",
    "吐舌" to "emoji_348",
    "撇嘴" to "emoji_353",
    "怒" to "emoji_361",
    "奸笑" to "emoji_341",
    "汗" to "emoji_97",
    "痛苦" to "emoji_346",
    "惶恐" to "emoji_354",
    "生病" to "emoji_350",
    "口罩" to "emoji_351",
    "大哭" to "emoji_357",
    "晕" to "emoji_355",
    "发怒" to "emoji_115",
    "开心" to "emoji_360",
    "鬼脸" to "emoji_94",
    "皱眉" to "emoji_87",
    "流感" to "emoji_358",
    "爱心" to "emoji_33",
    "心碎" to "emoji_34",
    "钟情" to "emoji_303",
    "星星" to "emoji_309",
    "生气" to "emoji_314",
    "便便" to "emoji_89",
    "强" to "emoji_13",
    "弱" to "emoji_372",
    "拜" to "emoji_14",
    "牵手" to "emoji_379",
    "跳舞" to "emoji_380",
    "禁止" to "emoji_374",
    "这边" to "emoji_262",
    "爱意" to "emoji_106",
    "示爱" to "emoji_376",
    "嘴唇" to "emoji_367",
    "狗" to "emoji_81",
    "猫" to "emoji_78",
    "猪" to "emoji_100",
    "兔子" to "emoji_459",
    "小鸡" to "emoji_450",
    "公鸡" to "emoji_461",
    "幽灵" to "emoji_116",
    "圣诞" to "emoji_411",
    "外星" to "emoji_101",
    "钻石" to "emoji_52",
    "礼物" to "emoji_107",
    "男孩" to "emoji_0",
    "女孩" to "emoji_1",
    "蛋糕" to "emoji_337",
    "18" to "emoji_186",
    "圈" to "emoji_312",
    "叉" to "emoji_313",
).let { raw ->
    // 带上中括号作 key，与评论正文的 `[名称]` 码直接对应
    raw.entries.associate { (name, seq) ->
        "[$name]" to "https://s1.music.126.net/style/web2/emt/$seq.png"
    }
}
