package com.sennagiapp.mgaide.ui.theme

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Alarm
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.Annotation
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.BankCards
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.DrawerListHandle
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.FlipRight
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.GlobalVpn
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.LikeSelected
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Location
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.MindMap
import top.yukonga.miuix.kmp.icon.symbol.MoreCircle
import top.yukonga.miuix.kmp.icon.symbol.MultiSelect
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.Phone
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.RecordingTape
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.Store
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Unlock
import top.yukonga.miuix.kmp.icon.symbol.Unpin
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * 项目内 miuix 图标的统一入口（2026-12-19 用户「miuix 推出了最新版…升级吧」）。
 *
 * 背景：miuix 0.9.5-rc03 起上游把 `miuix-icons-android` / `miuix-glass-icons-android` 下架，
 * 合并为 `miuix-icons-symbol-android`，图标从 ImageVector 改成 [top.yukonga.miuix.kmp.symbol.VariableSymbol]
 *（类 SF Symbols 的可变符号，带字重轴）。项目原有 68 个图标 import 分散在 88 个文件里，
 * 且调用处都是 `Icon(imageVector = MiuixIcons.XXX.XXX)` 这种 ImageVector 用法。
 *
 * 这里用 [toImageVector] 把每个 symbol **预转换一次**并缓存（`by lazy`，首次访问时构建），
 * 对外仍是普通 [ImageVector]，这样 88 个调用文件只需改 import，不必逐处改成 Symbol 组件。
 *
 * 字重统一取 [SymbolWeights.Regular]（与 symbol 默认值一致；旧 ImageVector 图标是固定字形，
 * 没有字重概念，Regular 是最接近旧观感的档位）。
 *
 * 命名与旧包对齐（同名图标直接沿用），10 个上游改名的按下表映射：
 *  - basic.ArrowRight          → ChevronForward（列表右箭头，语义一致）
 *  - basic.Check               → Ok
 *  - basic.Close / glass.Close → Close1
 *  - glass.FavoriteFill        → FavoritesFill
 *  - glass.FavoriteOutline     → Favorites
 *  - extended.Home             → HomeScreen（底栏「首页」）
 *  - glass.LockOutline         → Lock（outline 变体已移除）
 *  - glass.UnlockOutline       → Unlock
 *  - extended.Music            → Music1
 *  - glass.SettingsOutline     → Settings
 */
object MgaideIcons {

    // ── 原 basic 包 ──────────────────────────────────────────────
    val ArrowRight: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val Check: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector() }
    val Search: ImageVector by lazy { MiuixIcons.Symbol.Search.toImageVector() }
    val Sidebar: ImageVector by lazy { MiuixIcons.Symbol.Sidebar.toImageVector() }

    // ── 原 extended 包 ──────────────────────────────────────────
    val Add: ImageVector by lazy { MiuixIcons.Symbol.Add.toImageVector() }
    val AddCircle: ImageVector by lazy { MiuixIcons.Symbol.AddCircle.toImageVector() }
    val Alarm: ImageVector by lazy { MiuixIcons.Symbol.Alarm.toImageVector() }
    val All: ImageVector by lazy { MiuixIcons.Symbol.All.toImageVector() }
    val Back: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector() }
    val BankCards: ImageVector by lazy { MiuixIcons.Symbol.BankCards.toImageVector() }
    val ChevronForward: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val Close: ImageVector by lazy { MiuixIcons.Symbol.Close1.toImageVector() }
    val Contacts: ImageVector by lazy { MiuixIcons.Symbol.Contacts.toImageVector() }
    val ContactsCircle: ImageVector by lazy { MiuixIcons.Symbol.ContactsCircle.toImageVector() }
    val Copy: ImageVector by lazy { MiuixIcons.Symbol.Copy.toImageVector() }
    val Cut: ImageVector by lazy { MiuixIcons.Symbol.Cut.toImageVector() }
    val Delete: ImageVector by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val Download: ImageVector by lazy { MiuixIcons.Symbol.Download.toImageVector() }
    /** 列表拖动手柄（miuix `DrawerListHandle`）：板块排序弹窗的拖动热区图标。 */
    val DragHandle: ImageVector by lazy { MiuixIcons.Symbol.DrawerListHandle.toImageVector() }
    val Edit: ImageVector by lazy { MiuixIcons.Symbol.Edit.toImageVector() }
    val Email: ImageVector by lazy { MiuixIcons.Symbol.Email.toImageVector() }
    val Favorites: ImageVector by lazy { MiuixIcons.Symbol.Favorites.toImageVector() }
    val FavoritesFill: ImageVector by lazy { MiuixIcons.Symbol.FavoritesFill.toImageVector() }
    val File: ImageVector by lazy { MiuixIcons.Symbol.File.toImageVector() }
    val Forward: ImageVector by lazy { MiuixIcons.Symbol.Forward.toImageVector() }
    val GridView: ImageVector by lazy { MiuixIcons.Symbol.GridView.toImageVector() }
    val Hide: ImageVector by lazy { MiuixIcons.Symbol.Hide.toImageVector() }
    val Home: ImageVector by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector() }
    val Image: ImageVector by lazy { MiuixIcons.Symbol.Image.toImageVector() }
    val Info: ImageVector by lazy { MiuixIcons.Symbol.Info.toImageVector() }
    val Link: ImageVector by lazy { MiuixIcons.Symbol.Link.toImageVector() }
    val Location: ImageVector by lazy { MiuixIcons.Symbol.Location.toImageVector() }
    val Mic: ImageVector by lazy { MiuixIcons.Symbol.Mic.toImageVector() }
    val MindMap: ImageVector by lazy { MiuixIcons.Symbol.MindMap.toImageVector() }
    val MoreCircle: ImageVector by lazy { MiuixIcons.Symbol.MoreCircle.toImageVector() }
    val Music: ImageVector by lazy { MiuixIcons.Symbol.Music1.toImageVector() }
    val Notes: ImageVector by lazy { MiuixIcons.Symbol.Notes.toImageVector() }
    val NotesFill: ImageVector by lazy { MiuixIcons.Symbol.NotesFill.toImageVector() }
    val Ok: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector() }
    val Phone: ImageVector by lazy { MiuixIcons.Symbol.Phone.toImageVector() }
    val Photos: ImageVector by lazy { MiuixIcons.Symbol.Photos.toImageVector() }
    val Pin: ImageVector by lazy { MiuixIcons.Symbol.Pin.toImageVector() }
    val Play: ImageVector by lazy { MiuixIcons.Symbol.Play.toImageVector() }
    val RecordingTape: ImageVector by lazy { MiuixIcons.Symbol.RecordingTape.toImageVector() }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val Scan: ImageVector by lazy { MiuixIcons.Symbol.Scan.toImageVector() }
    val SelectAll: ImageVector by lazy { MiuixIcons.Symbol.SelectAll.toImageVector() }
    val Send: ImageVector by lazy { MiuixIcons.Symbol.Send.toImageVector() }
    val Settings: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
    val Share: ImageVector by lazy { MiuixIcons.Symbol.Share.toImageVector() }
    val Show: ImageVector by lazy { MiuixIcons.Symbol.Show.toImageVector() }
    val Store: ImageVector by lazy { MiuixIcons.Symbol.Store.toImageVector() }
    val Timer: ImageVector by lazy { MiuixIcons.Symbol.Timer.toImageVector() }
    val Tune: ImageVector by lazy { MiuixIcons.Symbol.Tune.toImageVector() }
    val Unpin: ImageVector by lazy { MiuixIcons.Symbol.Unpin.toImageVector() }
    val VolumeUp: ImageVector by lazy { MiuixIcons.Symbol.VolumeUp.toImageVector() }

    // ── 原 glass 包（上游已合并进 symbol，不再单独区分） ────────
    val Annotation: ImageVector by lazy { MiuixIcons.Symbol.Annotation.toImageVector() }
    val ChevronBackward: ImageVector by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector() }
    val FavoriteFill: ImageVector by lazy { MiuixIcons.Symbol.FavoritesFill.toImageVector() }
    val FavoriteOutline: ImageVector by lazy { MiuixIcons.Symbol.Favorites.toImageVector() }
    val FlipRight: ImageVector by lazy { MiuixIcons.Symbol.FlipRight.toImageVector() }
    val GlobalVpn: ImageVector by lazy { MiuixIcons.Symbol.GlobalVpn.toImageVector() }
    val LikeSelected: ImageVector by lazy { MiuixIcons.Symbol.LikeSelected.toImageVector() }
    val LockOutline: ImageVector by lazy { MiuixIcons.Symbol.Lock.toImageVector() }
    val MultiSelect: ImageVector by lazy { MiuixIcons.Symbol.MultiSelect.toImageVector() }
    val OpenWithOtherApp: ImageVector by lazy { MiuixIcons.Symbol.OpenWithOtherApp.toImageVector() }
    val SettingsOutline: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
    val UnlockOutline: ImageVector by lazy { MiuixIcons.Symbol.Unlock.toImageVector() }
}
