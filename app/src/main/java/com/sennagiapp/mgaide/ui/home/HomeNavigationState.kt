package com.sennagiapp.mgaide.ui.home

import androidx.compose.runtime.Immutable
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.i18n.tr

enum class CategoryDetailSource {
    HOME,
    MINE,
    TOOLS
}

/**
 * 详情页标题的展示文案。
 *
 * `CategoryDetailState.title` 同时承担两个职责：一是内部识别键（`categorySharedBoundsKey`、
 * 收藏列表特判等多处用 `== "音乐收藏"` 匹配），二是顶部栏标题。内部键不能跟着界面语言变，
 * 否则换语言后所有 `==` 判断全部失配；所以只在这里把已知标题映射成展示文案，
 * 其余标题（歌单名等用户数据）原样返回。
 */
fun categoryDetailDisplayTitle(title: String): String = when (title) {
    "音乐收藏" -> tr("音乐收藏", ja = "お気に入り", en = "Favorites", hk = "音樂收藏")
    else -> title
}

fun categorySharedBoundsKey(source: CategoryDetailSource, title: String): String? {
    return when (source) {
        CategoryDetailSource.HOME -> {
            if (title == "音乐收藏") "favorites_card_container" else null
        }
        CategoryDetailSource.MINE -> {
            when (title) {
                "音乐收藏" -> "mine_favorites_card_container"
                else -> null
            }
        }
        CategoryDetailSource.TOOLS -> null
    }
}

// Category Detail State
@Immutable
data class CategoryDetailState(
    val title: String,
    val list: List<MusicItem>,
    val isPlaylistDetail: Boolean = false,
    val source: CategoryDetailSource = CategoryDetailSource.HOME
)

sealed class HomeNavigationState {
    data object Main : HomeNavigationState()
    data class CategoryDetail(val data: CategoryDetailState) : HomeNavigationState()
}
