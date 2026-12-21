package com.sennagiapp.mgaide.data.model

import com.sennagiapp.mgaide.R

data class FMSeason(
    val title: String,
    val cover: Any,
    val data: List<MusicItem>,
    val isDashboard: Boolean = false
)

object FMData {
    private val s1Raw = listOf(
        MusicItem(title="01 开播", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/bINS5mWs_1.1.mp3", artist="2015-6-7", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/RzD4FWho_FM1.1.png", duration="10分钟"),
        MusicItem(title="02 宠物", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/0zaCit7l_1.2.mp3", artist="2015-6-14", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/kStdYnE1_FM1.2.png", duration="24分钟"),
        MusicItem(title="03 游戏", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/zWrtPd1e_1.3.mp3", artist="2015-6-21", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/5PNOV0ba_FM1.3.png", duration="29分钟"),
        MusicItem(title="04 暑假", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/oq7JosKO_1.4.mp3", artist="2015-6-28", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/GkzaOw6t_FM1.4.png", duration="28分钟"),
        MusicItem(title="05 怪谈", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/3x37L0AC_1.5.mp3", artist="2015-7-5", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/nqxMonTu_FM1.5.png", duration="33分钟"),
        MusicItem(title="06 兄弟姐妹", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/2gSi33z4_1.6.mp3", artist="2015-7-11", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/zHHnDIVU_FM1.6.png", duration="27分钟"),
        MusicItem(title="07 动漫", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/l6qZI61e_1.7.mp3", artist="2015-7-19", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/WNKt8NyN_FM1.7.png", duration="33分钟"),
        MusicItem(title="08 声优", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/hFbDSRVt_1.8.mp3", artist="2015-7-26", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/nvakuwN6_FM1.8.png", duration="37分钟"),
        MusicItem(title="09 美食", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/8mRikkKY_1.9.mp3", artist="2015-8-1", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/4cOy4NCm_FM1.9.png", duration="34分钟"),
        MusicItem(title="10 海外经历", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/1ryViUJ0_1.10.mp3", artist="2015-8-9", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/5yWH80MF_FM1.10.png", duration="30分钟"),
        MusicItem(title="11 军训", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/RhwxGqAg_1.11.mp3", artist="2015-8-15", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/GGLRwFz5_FM1.11.png", duration="32分钟"),
        MusicItem(title="12 谎言", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/6Yizs1zJ_1.12.mp3", artist="2015-8-30", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/yNCeKuye_FM1.12.png", duration="29分钟"),
        MusicItem(title="13 宿舍", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/IMoyhqiZ_1.13.mp3", artist="2015-9-5", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/Kx1EXK5k_FM1.13.png", duration="31分钟"),
        MusicItem(title="14 梦", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/yA8omkJG_1.14.mp3", artist="2015-9-12", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/xlF271xv_FM1.14.png", duration="29分钟"),
        MusicItem(title="15 老师", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/VeLbASol_1.15.mp3", artist="2015-9-19", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/wsRFycXe_FM1.15.png", duration="28分钟"),
        MusicItem(title="16 初职经历", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/IJYrRe63_1.16.mp3", artist="2015-10-3", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/FFloF6qh_FM1.16.png", duration="31分钟"),
        MusicItem(title="17 醉酒经历", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/ZjABt3Ke_1.17.mp3", artist="2015-10-11", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/30zvRFid_FM1.17.png", duration="34分钟"),
        MusicItem(title="18 国内游", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/GkeuTy17_1.18.mp3", artist="2015-10-17", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/CgVnDJoE_FM1.18.png", duration="32分钟"),
        MusicItem(title="19 下厨", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/8gXeLHV8_1.19.mp3", artist="2015-10-25", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/rmwCuggM_FM1.19.png", duration="31分钟"),
        MusicItem(title="20 作弊", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/gGhTdQpa_1.20.mp3", artist="2015-11-1", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/sQcP8crr_FM1.20.png", duration="30分钟"),
        MusicItem(title="21 礼物", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/yhoKGJAu_1.21.mp3", artist="2015-11-8", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/QTLw2DFi_FM1.21.png", duration="33分钟"),
        MusicItem(title="22 电影", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/n6IDsGv3_1.22..mp3", artist="2015-11-15", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/trcwWaM4_FM1.22.jpg", duration="32分钟")
    )

    val s1 = s1Raw.mapIndexed { i, it -> it.copy(index = 1000 + i + 1) }

    private val s2Raw = listOf(
        MusicItem(title="01 初恋", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/VWeA1SEo_2.1.mp3", artist="2016-1-10", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/sEIoiRe7_FM2.1.jpg", duration="47分钟"),
        MusicItem(title="02 方言", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/szSxexSg_2.2.mp3", artist="2016-1-26", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/nB0U2C1y_FM2.2.png", duration="61分钟"),
        MusicItem(title="03 回顾与展望", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/D7ibtQNf_2.3.mp3", artist="2016-2-7", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/kHM5nmc8_FM2.3.png", duration="55分钟"),
        MusicItem(title="04 新年习俗", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/oMhdx2bZ_2.4.mp3", artist="2016-2-21", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/XU6110nB_FM2.4.png", duration="50分钟"),
        MusicItem(title="05 笑话", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/H6xpxSjA_2.5.mp3", artist="2016-3-6", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/57NDBdmN_FM2.5.png", duration="48分钟"),
        MusicItem(title="06 作死", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/uP4bPp1q_2.6.mp3", artist="2016-3-20", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/XC3OkxU8_FM2.6.png", duration="61分钟"),
        MusicItem(title="07 愚人节", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/lBg4OWjP_2.7.mp3", artist="2016-4-4", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/KQ4nSd0g_FM2.7.png", duration="56分钟"),
        MusicItem(title="08 生病", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/Z4e8HWkv_2.8.mp3", artist="2016-4-19", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/ncHdfgIg_FM2.8.png", duration="43分钟"),
        MusicItem(title="09 回到过去", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/pCUdsGYY_2.9.mp3", artist="2016-5-3", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/EVszVVKo_FM2.9.png", duration="47分钟"),
        MusicItem(title="10 同学", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/dKrpND07_2.10.mp3", artist="2016-5-22", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/nAvF4z16_FM2.10.png", duration="56分钟"),
        MusicItem(title="11 星座有血型", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/mDaDbTLz_2.11.mp3", artist="2016-6-5", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/9lXxRpI1_FM2.11.png", duration="52分钟"),
        MusicItem(title="12 高考", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/IFt1PY2P_2.12..mp3", artist="2016-6-20", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/M8Cvlp1v_FM2.12.png", duration="66分钟"),
        MusicItem(title="13 YH", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/QhZ5lUq5_2.13.mp3", artist="2016-7-4", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/N6hJlCNK_FM2.13.png", duration="66分钟"),
        MusicItem(title="14 怪谈II", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/CM7dGxWE_2.14.mp3", artist="2016-7-18", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/DIo5tOwI_FM2.14.png", duration="65分钟"),
        MusicItem(title="15 宇宙", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/yufuJ14X_2.15.mp3", artist="2016-8-2", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/wwBd01vt_FM2.15.png", duration="47分钟"),
        MusicItem(title="16 大学", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/SNUTxYYx_2.16.mp3", artist="2016-8-15", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/NsRgkdcW_FM2.16.png", duration="46分钟"),
        MusicItem(title="17 面基", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/snlX8qfg_2.17.mp3", artist="2016-8-29", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/g5v1BUiB_FM2.17.png", duration="52分钟"),
        MusicItem(title="18 世界末日", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/KihdSGFH_2.18.mp3", artist="2016-9-25", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/TN0JqXda_FM2.18.png", duration="49分钟"),
        MusicItem(title="19 后悔", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/1phvD6Zz_2.19.mp3", artist="2016-10-10", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/xG2Vw45E_FM2.19.png", duration="46分钟"),
        MusicItem(title="20 消费", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/z7ChBINU_2.20.mp3", artist="2016-10-31", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/NxuEfFDQ_FM2.20.png", duration="53分钟"),
        MusicItem(title="21 讨厌", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/gdi7kBRS_2.21.mp3", artist="2016-11-14", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/NxXwD6oZ_FM2.21.png", duration="45分钟"),
        MusicItem(title="22 向往", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/CROg6F1Q_2.22.mp3", artist="2016-11-26", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/RxHcYx1Q_FM2.22.png", duration="41分钟"),
        MusicItem(title="23 童话", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/ABJhQuMd_2.23.mp3", artist="2016-12-11", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/k5NkOiZt_FM2.23.png", duration="42分钟"),
        MusicItem(title="24 搭讪", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/ZSGuHd0F_2.24.mp3", artist="2016-12-31", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/VVaVRjPp_FM2.24.png", duration="39分钟"),
        MusicItem(title="25 运气", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/J8ErV8Fh_2.25.mp3", artist="2017-1-16", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/jSEOJQLt_FM2.25.png", duration="37分钟")
    )

    val s2 = s2Raw.mapIndexed { i, it -> it.copy(index = 2000 + i + 1) }
    
    private val s3Raw = listOf(
        MusicItem(title="01 车上机上", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/fedKNrGL_3.1.mp3", artist="2017-2-19", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/Xpf6LKbd_FM3.1.png", duration="55分钟"),
        MusicItem(title="02 网购", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/vdqNhSOD_3.2.mp3", artist="2017-3-5", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/Idf0NtXc_FM3.2.png", duration="46分钟"),
        MusicItem(title="03 难吃的", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/ExPiiKJs_3.3.mp3", artist="2017-3-19", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/qdQggs6H_FM3.3.png", duration="50分钟"),
        MusicItem(title="04 上当受骗", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/PRESlAmN_3.4.mp3", artist="2017-4-2", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/0FhsYsEo_FM3.4.png", duration="47分钟"),
        MusicItem(title="05 秘密", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/06xYBTVe_3.5.mp3", artist="2017-4-23", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/OqqYfunv_FM3.5.png", duration="44分钟"),
        MusicItem(title="06 性转一天", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/EV3uukRo_3.6.mp3", artist="2017-5-8", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/RSaVwlKw_FM3.6.png", duration="41分钟"),
        MusicItem(title="07 同桌", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/egAOJ6AD_3.7.mp3", artist="2017-5-21", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/UtuPJonS_FM3.7.png", duration="53分钟"),
        MusicItem(title="08 YH的FM", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/6ArcMkyA_3.8.mp3", artist="2017-6-8", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/9F9XpCCw_FM3.8.png", duration="58分钟"),
        MusicItem(title="09 吵架", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/CIUdKNWx_3.9.mp3", artist="2017-6-25", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/Tej48UqU_FM3.9.png", duration="54分钟"),
        MusicItem(title="10 同学聚会", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/SBjPENc0_3.10.mp3", artist="2017-7-9", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/1RBmfbel_FM3.10.png", duration="47分钟"),
        MusicItem(title="11 怪谈III", url="https://cdn.lightxi.com/cloudreve/uploads/2023/03/02/aKNYUq9f_3.11.mp3", artist="2017-7-23", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/Mn8e7NYs_FM3.11.png", duration="75分钟"),
        MusicItem(title="12 分手", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/HJNUudZk_3.12.mp3", artist="2017-11-12", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/YnBd6nxd_FM3.12.png", duration="56分钟"),
        MusicItem(title="13 密室逃脱", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/J1Uzcm3H_3.13.mp3", artist="2017-11-26", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/MuANkkhB_FM3.13.png", duration="47分钟"),
        MusicItem(title="14 失眠", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/gM3QSYMO_3.14.mp3", artist="2017-12-13", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/zTuU5vvM_FM3.14.png", duration="43分钟"),
        MusicItem(title="15 圣诞节", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/tHvogNDo_3.15.mp3", artist="2017-12-27", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/UerErxC1_FM3.15.png", duration="41分钟"),
        MusicItem(title="16 小偷", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/NCXZSK4Y_3.16.mp3", artist="2018-1-7", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/epM487aF_FM3.16.png", duration="45分钟"),
        MusicItem(title="17 惩罚", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/pFFPTzcy_3.17.mp3", artist="2018-1-29", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/fdn2oEh2_FM3.17.png", duration="52分钟"),
        MusicItem(title="18 YH的FM", url="https://cdn.lightxi.com/cloudreve/uploads/2024/11/30/b64nC25t_3.18.mp3", artist="2018-2-14", cover="https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/pYl4zcSd_FM3.18.png", duration="70分钟")
    )

    val s3 = s3Raw.mapIndexed { i, it -> it.copy(index = 3000 + i + 1) }

    val seasons = listOf(
        FMSeason("FM收藏", "https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/trcwWaM4_FM1.22.jpg", emptyList(), isDashboard = true),
        FMSeason("YH的深夜FMS1", "https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/trcwWaM4_FM1.22.jpg", s1),
        FMSeason("YH的深夜FMS2", "https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/jSEOJQLt_FM2.25.png", s2),
        FMSeason("YH的深夜FMS3", "https://cdn.lightxi.com/cloudreve/uploads/2025/12/14/pYl4zcSd_FM3.18.png", s3)
    )

    // Keep for backward compatibility if needed, though we should transition to seasons
    val allFM = listOf(
        Pair("YH的深夜FMS1", s1),
        Pair("YH的深夜FMS2", s2),
        Pair("YH的深夜FMS3", s3)
    )

    // Optimized lookup map for fast searching
    // Key: "Title-Artist" (or just Title if Artist is date/irrelevant, but we match both in ViewModel)
    // We'll use the same logic as ViewModel: match both.
    val lookupMap by lazy {
        val map = mutableMapOf<String, MusicItem>()
        // Iterate all seasons
        seasons.forEach { season ->
            season.data.forEach { item ->
                val key = "${item.title}-${item.artist}"
                map[key] = item
            }
        }
        map
    }
}
